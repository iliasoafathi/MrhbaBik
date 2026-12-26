"""Reconnaissance de monuments par CLIP en zero-shot (aucun entraînement)."""

from collections.abc import Sequence
from dataclasses import dataclass
from threading import Lock

import torch
from PIL import Image

from app.schemas import Candidat, Leurre


def prompt_monument(candidat: Candidat | Leurre) -> str:
    return f"a photo of {candidat.nom} in {candidat.ville}, Morocco"


@dataclass(frozen=True)
class Decision:
    code_monument: str | None
    score_confiance: float
    monument_proche: str | None = None  # nom du leurre gagnant


def decider(probabilites: Sequence[float], codes: Sequence[str], seuil: float,
            leurres: Sequence[str] = ()) -> Decision:
    """Règle de décision, séparée du modèle pour être testée.

    probabilites : softmax sur [candidats, leurres, classes négatives], dans cet ordre.
    Le score renvoyé est toujours celui du meilleur monument (utile pour calibrer le seuil) ;
    le code est null si un leurre ou une classe négative l'emporte (ou fait jeu égal) ou si ce score est sous le
    seuil. monument_proche est rempli seulement si un leurre l'emporte sur tout le reste.
    """
    if not codes or len(probabilites) <= len(codes) + len(leurres):
        raise ValueError("une probabilité par candidat, puis au moins une classe négative")
    monuments, negatives = probabilites[:len(codes)], probabilites[len(codes):]
    meilleur = max(range(len(monuments)), key=monuments.__getitem__)
    score = float(monuments[meilleur])
    gagnante = max(range(len(negatives)), key=negatives.__getitem__)
    if negatives[gagnante] >= score:
        return Decision(None, score, leurres[gagnante] if gagnante < len(leurres) else None)
    if score < seuil:
        return Decision(None, score)
    return Decision(codes[meilleur], score)


def bonus_proximite(distances: Sequence[int | None], poids: float, portee_m: float) -> list[float]:
    """Correction des logits des monuments selon la distance (voir config.POIDS_PROXIMITE).

    Toujours négative ou nulle, et nulle pour le plus proche : elle ne fait que pénaliser les monuments plus éloignés
    que le plus proche. Sans distance pour l'un des candidats (recherche par ville), aucune correction.
    """
    if poids <= 0 or not distances or any(d is None for d in distances):
        return [0.0] * len(distances)
    proximites = [1 - min(d / portee_m, 1.0) for d in distances]
    meilleure = max(proximites)
    return [poids * (p - meilleure) for p in proximites]


def _vecteur(sortie) -> torch.Tensor:
    """transformers 5 renvoie un objet de sortie (pooler_output projeté) ; les versions antérieures un tenseur."""
    return sortie if isinstance(sortie, torch.Tensor) else sortie.pooler_output


class ReconnaisseurMonuments:
    """CLIP chargé une seule fois ; les vecteurs texte des prompts sont mis en cache en mémoire."""

    def __init__(self, modele, processeur, seuil: float, classes_negatives: Sequence[str],
                 leurres: Sequence[Leurre] = (), marge_leurres: float = 0.0,
                 poids_proximite: float = 0.0, portee_proximite_m: float = 1000.0):
        if not classes_negatives:
            raise ValueError("au moins une classe négative est nécessaire")
        self.modele = modele
        self.processeur = processeur
        self.seuil = seuil
        self.poids_proximite = poids_proximite
        self.portee_proximite_m = portee_proximite_m
        self.classes_negatives = list(classes_negatives)
        self.leurres = list(leurres)
        self.marge_leurres = marge_leurres
        self._cache_textes: dict[str, torch.Tensor] = {}
        # Les requêtes arrivent de plusieurs threads ; les tokenizers rapides ne supportent pas les appels simultanés.
        self._verrou = Lock()

    @classmethod
    def charger(cls, nom_modele: str, seuil: float, classes_negatives: Sequence[str],
                **options) -> "ReconnaisseurMonuments":
        from transformers import CLIPModel, CLIPProcessor

        modele = CLIPModel.from_pretrained(nom_modele)
        modele.eval()
        return cls(modele, CLIPProcessor.from_pretrained(nom_modele), seuil, classes_negatives, **options)

    @torch.no_grad()
    def vecteurs_texte(self, prompts: Sequence[str]) -> torch.Tensor:
        """Vecteurs normalisés des prompts ; seuls les prompts jamais vus sont encodés."""
        manquants = [p for p in dict.fromkeys(prompts) if p not in self._cache_textes]
        if manquants:
            entrees = self.processeur(text=manquants, return_tensors="pt", padding=True)
            vecteurs = _vecteur(self.modele.get_text_features(**entrees))
            vecteurs = vecteurs / vecteurs.norm(dim=-1, keepdim=True)
            for prompt, vecteur in zip(manquants, vecteurs):
                self._cache_textes[prompt] = vecteur
        return torch.stack([self._cache_textes[p] for p in prompts])

    @torch.no_grad()
    def reconnaitre(self, image: Image.Image, candidats: Sequence[Candidat], seuil: float | None = None) -> Decision:
        # Un leurre ajouté depuis à la base redevient un candidat comme les autres.
        prompts_candidats = [prompt_monument(c) for c in candidats]
        leurres = [l for l in self.leurres if prompt_monument(l) not in prompts_candidats]
        prompts = prompts_candidats + [prompt_monument(l) for l in leurres] + self.classes_negatives
        with self._verrou:
            textes = self.vecteurs_texte(prompts)
            entrees = self.processeur(images=image, return_tensors="pt")
            vecteur_image = _vecteur(self.modele.get_image_features(**entrees))
        vecteur_image = vecteur_image / vecteur_image.norm(dim=-1, keepdim=True)
        logits = self.modele.logit_scale.exp() * vecteur_image @ textes.T
        bonus = bonus_proximite([c.distanceMetres for c in candidats], self.poids_proximite, self.portee_proximite_m)
        n = len(candidats)
        logits[0, :n] += torch.tensor(bonus, dtype=logits.dtype)
        logits[0, n:n + len(leurres)] -= self.marge_leurres
        probabilites = logits.softmax(dim=-1)[0].tolist()
        return decider(probabilites, [c.code for c in candidats], self.seuil if seuil is None else seuil,
                       [l.nom for l in leurres])
