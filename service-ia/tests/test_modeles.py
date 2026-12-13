"""Vrais modèles, à la demande : pytest -m modeles (télécharge environ 1,7 Go la première fois)."""

import io
import json
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from app.main import creer_app
from evaluation.evaluer_reconnaissance import candidat
from tests.conftest import image_octets
from tests.test_api import CANDIDATS

pytestmark = pytest.mark.modeles


@pytest.fixture(scope="module")
def client_reel():
    with TestClient(creer_app()) as c:
        yield c


def sentiment(client, texte):
    reponse = client.post("/sentiment", json={"texte": texte})
    assert reponse.status_code == 200
    return reponse.json()["sentiment"]


@pytest.mark.parametrize(("texte", "attendu"), [
    ("Magnifique monument, une visite inoubliable !", "POSITIF"),
    ("Très déçu : sale, bruyant et beaucoup trop cher.", "NEGATIF"),
    ("Le musée ouvre à 9 heures.", "NEUTRE"),
    ("Amazing place, I loved every minute of it!", "POSITIF"),
    ("مكان رائع وجميل جدا", "POSITIF"),
])
def test_sentiments_multilingues(client_reel, texte, attendu):
    assert sentiment(client_reel, texte) == attendu


def reconnaitre(client, image=None, candidats=CANDIDATS):
    contenu = image_octets(taille=(1024, 768)) if image is None else en_jpeg(image)
    return client.post("/recognize", files={"image": ("photo.jpg", contenu, "image/jpeg")},
                       data={"candidats": json.dumps(candidats)})


def en_jpeg(image) -> bytes:
    tampon = io.BytesIO()
    image.convert("RGB").save(tampon, "JPEG")
    return tampon.getvalue()


HORS_SUJET = {
    "gris": Image.new("RGB", (1024, 768), (120, 120, 120)),
    "blanc": Image.new("RGB", (1024, 768), (255, 255, 255)),
    "noir": Image.new("RGB", (1024, 768)),
    "bruit": Image.effect_noise((1024, 768), 80),
}
MARRAKECH = [candidat(m) for m in json.loads((Path(__file__).parents[1] / "evaluation" / "monuments.json")
                                   .read_text(encoding="utf-8")) if m["ville"] == "Marrakech"]


@pytest.mark.parametrize("candidats", [CANDIDATS, MARRAKECH], ids=["2 candidats", "4 candidats"])
@pytest.mark.parametrize("nom", HORS_SUJET)
def test_une_image_hors_sujet_n_est_pas_un_monument(client_reel, nom, candidats):
    reponse = reconnaitre(client_reel, HORS_SUJET[nom], candidats)
    assert reponse.status_code == 200
    assert reponse.json()["codeMonument"] is None


def test_appels_simultanes(client_reel):
    textes = ["Magnifique visite !", "Très déçu, trop cher et sale."] * 12
    with ThreadPoolExecutor(8) as threads:
        resultats = list(threads.map(lambda t: sentiment(client_reel, t), textes))
        photos = list(threads.map(lambda _: reconnaitre(client_reel).status_code, range(8)))
    assert resultats == ["POSITIF", "NEGATIF"] * 12
    assert photos == [200] * 8


def test_temps_de_reponse(client_reel):
    """ENF-03 : reconnaissance < 2 s ; ENF-04 : sentiment < 1 s (après un premier appel de chauffe)."""
    for nom, appel, limite in [("recognize", lambda: reconnaitre(client_reel), 2),
                               ("sentiment", lambda: sentiment(client_reel, "Belle visite, guide passionnant."), 1)]:
        appel()
        debut = time.perf_counter()
        appel()
        duree = time.perf_counter() - debut
        print(f"{nom} : {duree * 1000:.0f} ms")
        assert duree < limite
