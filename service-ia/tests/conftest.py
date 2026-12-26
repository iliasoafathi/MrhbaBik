"""Faux modèles injectés dans l'application : aucun téléchargement pour les tests rapides."""

import io

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from app.main import creer_app
from app.sentiment import ResultatSentiment
from app.vision import decider


class FausseVision:
    """Applique la vraie règle de décision à des probabilités choisies par le test."""

    seuil = 0.6

    def __init__(self):
        self.probabilites = [0.9, 0.05, 0.05]
        self.leurres = []
        self.image = None
        self.candidats = None

    def reconnaitre(self, image, candidats, seuil=None):
        self.image, self.candidats = image, candidats
        return decider(self.probabilites, [c.code for c in candidats], self.seuil if seuil is None else seuil,
                       self.leurres)


class FauxSentiment:
    def __init__(self):
        self.texte = None

    def analyser(self, texte):
        self.texte = texte
        return ResultatSentiment("POSITIF", 0.98765)


@pytest.fixture
def vision():
    return FausseVision()


@pytest.fixture
def sentiment():
    return FauxSentiment()


@pytest.fixture
def client(vision, sentiment):
    with TestClient(creer_app(vision, sentiment)) as c:
        yield c


def image_octets(format_image="JPEG", taille=(64, 48), exif=None) -> bytes:
    tampon = io.BytesIO()
    options = {"exif": exif} if exif else {}
    Image.new("RGB", taille, (120, 120, 120)).save(tampon, format_image, **options)
    return tampon.getvalue()
