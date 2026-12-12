"""Règle de décision et cache des vecteurs texte, sans le vrai modèle CLIP."""

import pytest
import torch
from PIL import Image

from app.schemas import Candidat
from app.vision import PROMPT_ORDINAIRE, ReconnaisseurMonuments, decider, prompt_monument

KOUTOUBIA = Candidat(code="KOUTOUBIA", nom="Mosquée Koutoubia", ville="Marrakech")
BAHIA = Candidat(code="PALAIS_BAHIA", nom="Palais de la Bahia", ville="Marrakech")


@pytest.mark.parametrize(("probabilites", "seuil", "code", "score"), [
    ([0.8, 0.1, 0.1], 0.6, "A", 0.8),
    ([0.1, 0.6, 0.3], 0.6, "B", 0.6),      # score égal au seuil : accepté
    ([0.5, 0.3, 0.2], 0.6, None, 0.5),     # sous le seuil
    ([0.2, 0.1, 0.7], 0.0, None, 0.2),     # la classe ordinaire gagne, même sans seuil
])
def test_decider(probabilites, seuil, code, score):
    decision = decider(probabilites, ["A", "B"], seuil)
    assert decision.code_monument == code
    assert decision.score_confiance == score


def test_decider_exige_la_classe_ordinaire():
    with pytest.raises(ValueError):
        decider([0.5, 0.5], ["A", "B"], 0.6)


def test_prompts_en_anglais():
    assert prompt_monument(KOUTOUBIA) == "a photo of Mosquée Koutoubia in Marrakech, Morocco"
    assert PROMPT_ORDINAIRE == "a photo of an ordinary street or building"


class FauxClip:
    """Chaque prompt reçoit un vecteur propre ; l'image ressemble à la Koutoubia."""

    VECTEURS = {prompt_monument(KOUTOUBIA): [2.0, 0, 0], prompt_monument(BAHIA): [0, 3.0, 0],
                PROMPT_ORDINAIRE: [0, 0, 1.0]}
    logit_scale = torch.tensor(4.6)

    def __init__(self):
        self.prompts_encodes = []

    def processeur(self, text=None, images=None, **_):
        return {"textes": text} if text is not None else {"image": images}

    def get_text_features(self, textes):
        self.prompts_encodes += textes
        return torch.tensor([self.VECTEURS[t] for t in textes])

    def get_image_features(self, image):
        return torch.tensor([[5.0, 1.0, 0.5]])


def test_reconnaitre_et_cache_des_prompts():
    clip = FauxClip()
    vision = ReconnaisseurMonuments(clip, clip.processeur, seuil=0.6)
    photo = Image.new("RGB", (8, 8))

    assert vision.reconnaitre(photo, [BAHIA, KOUTOUBIA]).code_monument == "KOUTOUBIA"
    vision.reconnaitre(photo, [KOUTOUBIA])
    vision.reconnaitre(photo, [KOUTOUBIA, BAHIA])

    assert len(clip.prompts_encodes) == 3  # chaque prompt encodé une seule fois
