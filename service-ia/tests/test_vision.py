"""Règle de décision et cache des vecteurs texte, sans le vrai modèle CLIP."""

import json
from pathlib import Path

import pytest
import torch
from PIL import Image

from app import config
from app.schemas import Candidat, Leurre
from app.vision import ReconnaisseurMonuments, bonus_proximite, decider, prompt_monument

KOUTOUBIA = Candidat(code="KOUTOUBIA", nom="Mosquée Koutoubia", ville="Marrakech")
BAHIA = Candidat(code="PALAIS_BAHIA", nom="Palais de la Bahia", ville="Marrakech")


@pytest.mark.parametrize(("probabilites", "seuil", "code", "score"), [
    ([0.8, 0.1, 0.1], 0.6, "A", 0.8),
    ([0.1, 0.6, 0.3], 0.6, "B", 0.6),      # score égal au seuil : accepté
    ([0.5, 0.3, 0.2], 0.6, None, 0.5),     # sous le seuil
    ([0.2, 0.1, 0.7], 0.0, None, 0.2),     # une classe négative gagne, même sans seuil
    ([0.4, 0.2, 0.4], 0.0, None, 0.4),     # égalité avec une classe négative : on ne reconnaît pas
    ([0.1, 0.2, 0.1, 0.5, 0.1], 0.0, None, 0.2),           # n'importe quelle classe négative peut gagner
    ([0.1, 0.2, 0.1, 0.1, 0.5], 0.0, None, 0.2),
    ([0.4, 0.0, 0.2, 0.2, 0.2], 0.3, "A", 0.4),            # les classes négatives ne s'additionnent pas
    ([0.7, 0.05, 0.1, 0.1, 0.05], 0.6, "A", 0.7),
])
def test_decider(probabilites, seuil, code, score):
    decision = decider(probabilites, ["A", "B"], seuil)
    assert decision.code_monument == code
    assert decision.score_confiance == score


@pytest.mark.parametrize(("probabilites", "codes"), [([0.5, 0.5], ["A", "B"]), ([1.0], ["A", "B"]), ([1.0], [])])
def test_decider_exige_candidats_et_classe_negative(probabilites, codes):
    with pytest.raises(ValueError):
        decider(probabilites, codes, 0.6)


@pytest.mark.parametrize(("probabilites", "code", "proche"), [
    ([0.2, 0.1, 0.6, 0.05, 0.05], None, "Agnaou"),   # un leurre gagne : son nom est renvoyé
    ([0.2, 0.1, 0.05, 0.6, 0.05], None, "Badi"),
    ([0.1, 0.1, 0.3, 0.1, 0.4], None, None),         # une classe négative bat le leurre
    ([0.7, 0.1, 0.1, 0.05, 0.05], "A", None),
    ([0.4, 0.1, 0.3, 0.1, 0.1], None, None),         # monument en tête, mais sous le seuil
])
def test_decider_avec_leurres(probabilites, code, proche):
    decision = decider(probabilites, ["A", "B"], 0.6, ["Agnaou", "Badi"])
    assert (decision.code_monument, decision.monument_proche) == (code, proche)


def test_les_leurres_ne_remplacent_pas_les_classes_negatives():
    with pytest.raises(ValueError):
        decider([0.5, 0.3, 0.2], ["A", "B"], 0.6, ["Agnaou"])


def test_les_leurres_configures_sont_absents_de_la_base():
    base = json.loads((Path(__file__).parents[1] / "evaluation" / "monuments.json").read_text(encoding="utf-8"))
    leurres = [Leurre(**l) for l in config.MONUMENTS_LEURRES]
    assert leurres and not {l.nom for l in leurres} & {m["nomAnglais"] for m in base}


def test_prompts_en_anglais():
    assert prompt_monument(KOUTOUBIA) == "a photo of Mosquée Koutoubia in Marrakech, Morocco"


def test_classes_negatives_etroites():
    """Pas de classe générique qui rejetterait un selfie ou l'intérieur d'un palais."""
    assert "a photo of an ordinary street or building" in config.CLASSES_NEGATIVES
    assert all("no building visible" in c for c in config.CLASSES_NEGATIVES if "person" in c)
    assert all("modern" in c for c in config.CLASSES_NEGATIVES if "room" in c or "indoor" in c or "interior" in c)


def test_au_moins_une_classe_negative():
    with pytest.raises(ValueError):
        ReconnaisseurMonuments(None, None, 0.6, [])


RUE, REPAS = "a street", "a photo of food"


class FauxClip:
    """Chaque prompt et chaque image ont un vecteur propre."""

    VECTEURS = {prompt_monument(KOUTOUBIA): [2.0, 0, 0], prompt_monument(BAHIA): [0, 3.0, 0],
                RUE: [0, 0, 1.0], REPAS: [0, 1.0, 1.0]}
    logit_scale = torch.tensor(4.6)

    def __init__(self, image=(5.0, 1.0, 0.5)):
        self.image = image
        self.prompts_encodes = []

    def processeur(self, text=None, images=None, **_):
        return {"textes": text} if text is not None else {"image": images}

    def get_text_features(self, textes):
        self.prompts_encodes += textes
        return torch.tensor([self.VECTEURS[t] for t in textes])

    def get_image_features(self, image):
        return torch.tensor([self.image])


def test_reconnaitre_et_cache_des_prompts():
    clip = FauxClip()
    vision = ReconnaisseurMonuments(clip, clip.processeur, 0.6, [RUE, REPAS])
    photo = Image.new("RGB", (8, 8))

    assert vision.reconnaitre(photo, [BAHIA, KOUTOUBIA]).code_monument == "KOUTOUBIA"
    vision.reconnaitre(photo, [KOUTOUBIA])
    vision.reconnaitre(photo, [KOUTOUBIA, BAHIA])

    assert len(clip.prompts_encodes) == 4  # chaque prompt encodé une seule fois


def test_un_leurre_ecarte_la_photo_sauf_s_il_est_candidat():
    clip, photo = FauxClip(image=(0.0, 5.0, 0.0)), Image.new("RGB", (8, 8))  # une photo de BAHIA
    vision = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE], leurres=[Leurre(nom=BAHIA.nom, ville=BAHIA.ville)])

    decision = vision.reconnaitre(photo, [KOUTOUBIA])
    assert (decision.code_monument, decision.monument_proche) == (None, BAHIA.nom)
    # le même monument, ajouté depuis à la base : il est reconnu
    assert vision.reconnaitre(photo, [KOUTOUBIA, BAHIA]).code_monument == "PALAIS_BAHIA"


def test_un_leurre_doit_gagner_avec_une_marge():
    clip, photo = FauxClip(image=(0.99, 1.0, 0.0)), Image.new("RGB", (8, 8))  # à peine plus proche du leurre BAHIA
    leurres = [Leurre(nom=BAHIA.nom, ville=BAHIA.ville)]
    sans = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE], leurres=leurres)
    avec = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE], leurres=leurres, marge_leurres=3.0)
    assert sans.reconnaitre(photo, [KOUTOUBIA]).monument_proche == BAHIA.nom
    assert avec.reconnaitre(photo, [KOUTOUBIA]).code_monument == "KOUTOUBIA"


def test_une_classe_negative_ajoutee_ecarte_la_photo():
    photo, clip = Image.new("RGB", (8, 8)), FauxClip(image=(0.0, 1.0, 0.8))  # un repas, plus proche de BAHIA que d'une rue

    assert ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE]).reconnaitre(photo, [BAHIA]).code_monument
    avec_repas = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE, REPAS]).reconnaitre(photo, [BAHIA])
    assert avec_repas.code_monument is None
    assert avec_repas.score_confiance > 0


@pytest.mark.parametrize(("distances", "poids", "attendu"), [
    ([100, 600], 2.0, [0.0, -1.0]),         # le plus proche ne gagne rien, l'autre perd poids × écart de proximité
    ([600, 100, 1500], 2.0, [-1.0, 0.0, -1.8]),  # au-delà de la portée, proximité nulle
    ([100, 600], 0.0, [0.0, 0.0]),          # désactivée
    ([100, None], 2.0, [0.0, 0.0]),         # recherche par ville : pas de distance
    ([1200, 3000], 2.0, [0.0, 0.0]),        # tous hors de portée : rien ne les départage
])
def test_bonus_proximite(distances, poids, attendu):
    assert bonus_proximite(distances, poids, 1000) == pytest.approx(attendu)


def test_la_distance_departage_deux_monuments():
    clip = FauxClip(image=(1.0, 0.98, 0.0))  # un peu plus proche de KOUTOUBIA que de BAHIA
    photo = Image.new("RGB", (8, 8))
    loin, pres = KOUTOUBIA.model_copy(update={"distanceMetres": 900}), BAHIA.model_copy(update={"distanceMetres": 50})
    sans = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE]).reconnaitre(photo, [loin, pres])
    avec = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE], poids_proximite=3.0).reconnaitre(photo, [loin, pres])
    assert sans.code_monument == "KOUTOUBIA" and avec.code_monument == "PALAIS_BAHIA"
