"""Règle de décision et cache des vecteurs texte, sans le vrai modèle CLIP."""

import pytest
import torch
from PIL import Image

from app import config
from app.schemas import Candidat
from app.vision import ReconnaisseurMonuments, decider, prompt_monument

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


def test_une_classe_negative_ajoutee_ecarte_la_photo():
    photo, clip = Image.new("RGB", (8, 8)), FauxClip(image=(0.0, 1.0, 0.8))  # un repas, plus proche de BAHIA que d'une rue

    assert ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE]).reconnaitre(photo, [BAHIA]).code_monument
    avec_repas = ReconnaisseurMonuments(clip, clip.processeur, 0.0, [RUE, REPAS]).reconnaitre(photo, [BAHIA])
    assert avec_repas.code_monument is None
    assert avec_repas.score_confiance > 0
