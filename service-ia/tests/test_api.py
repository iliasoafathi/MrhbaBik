"""Contrat HTTP : réponses JSON et refus des entrées invalides."""

import json

import pytest
from PIL import Image

from app import config
from tests.conftest import image_octets

CANDIDATS = [
    {"code": "KOUTOUBIA", "nom": "Mosquée Koutoubia", "ville": "Marrakech"},
    {"code": "PALAIS_BAHIA", "nom": "Palais de la Bahia", "ville": "Marrakech"},
]


def envoyer(client, image=None, candidats=None, url="/recognize"):
    contenu = image_octets() if image is None else image
    brut = json.dumps(CANDIDATS) if candidats is None else candidats
    return client.post(url, files={"image": ("photo.jpg", contenu, "image/jpeg")}, data={"candidats": brut})


def test_health(client):
    reponse = client.get("/health")
    assert reponse.status_code == 200
    assert reponse.json() == {"status": "ok"}


def test_recognize_renvoie_le_monument(client, vision):
    reponse = envoyer(client)
    assert reponse.status_code == 200
    assert reponse.json() == {"codeMonument": "KOUTOUBIA", "scoreConfiance": 0.9}
    assert vision.candidats[0].nom == "Mosquée Koutoubia"
    assert vision.image.mode == "RGB"


def test_recognize_sans_monument_renvoie_null(client, vision):
    vision.probabilites = [0.2, 0.1, 0.7]
    assert envoyer(client).json() == {"codeMonument": None, "scoreConfiance": 0.2}


def test_recognize_donne_le_nom_du_leurre_gagnant(client, vision):
    vision.leurres, vision.probabilites = ["Bab Agnaou Gate"], [0.2, 0.1, 0.6, 0.1]
    assert envoyer(client).json() == {"codeMonument": None, "scoreConfiance": 0.2, "monumentProche": "Bab Agnaou Gate"}


def test_recognize_seuil_d_evaluation(client, vision):
    vision.probabilites = [0.5, 0.2, 0.3]
    assert envoyer(client).json()["codeMonument"] is None
    assert envoyer(client, url="/recognize?seuil=0").json()["codeMonument"] == "KOUTOUBIA"
    assert envoyer(client, url="/recognize?seuil=2").status_code == 422


@pytest.mark.parametrize("format_image", ["PNG", "WEBP"])
def test_recognize_accepte_les_autres_formats(client, format_image):
    assert envoyer(client, image=image_octets(format_image)).status_code == 200


def test_recognize_redresse_les_photos_de_telephone(client, vision):
    exif = Image.Exif()
    exif[0x0112] = 6  # à tourner de 90°
    assert envoyer(client, image=image_octets(taille=(64, 48), exif=exif)).status_code == 200
    assert vision.image.size == (48, 64)


@pytest.mark.parametrize("contenu", [b"", b"ceci n'est pas une image", image_octets("PNG")[:40]])
def test_recognize_refuse_une_image_illisible(client, vision, contenu):
    assert envoyer(client, image=contenu).status_code == 400
    assert vision.image is None


def test_recognize_refuse_une_image_de_plus_de_5_mo(client, vision):
    trop_grande = image_octets() + b"0" * config.TAILLE_MAX_IMAGE
    reponse = envoyer(client, image=trop_grande)
    assert reponse.status_code == 400
    assert "5 Mo" in reponse.json()["detail"]
    assert vision.image is None


def test_recognize_refuse_une_image_trop_grande_une_fois_decodee(client, vision, monkeypatch):
    monkeypatch.setattr(config, "PIXELS_MAX_IMAGE", 64 * 48 - 1)
    reponse = envoyer(client)
    assert reponse.status_code == 400
    assert "mégapixels" in reponse.json()["detail"]
    assert vision.image is None


@pytest.mark.parametrize("candidats", ["pas du json", "[]", "{}", '[{"code": "KOUTOUBIA"}]',
                                       json.dumps(CANDIDATS * 26)])
def test_recognize_refuse_des_candidats_invalides(client, candidats):
    assert envoyer(client, candidats=candidats).status_code == 400


def test_recognize_exige_image_et_candidats(client):
    assert client.post("/recognize", data={"candidats": json.dumps(CANDIDATS)}).status_code == 422
    assert client.post("/recognize", files={"image": ("p.jpg", image_octets(), "image/jpeg")}).status_code == 422


def test_sentiment(client, sentiment):
    reponse = client.post("/sentiment", json={"texte": "  Visite magnifique !  "})
    assert reponse.status_code == 200
    assert reponse.json() == {"sentiment": "POSITIF", "score": 0.9877}
    assert sentiment.texte == "Visite magnifique !"


@pytest.mark.parametrize(("corps", "statut"), [({"texte": "   "}, 400), ({"texte": ""}, 422), ({}, 422),
                                                ({"texte": "a" * 5001}, 422)])
def test_sentiment_refuse_un_texte_invalide(client, sentiment, corps, statut):
    assert client.post("/sentiment", json=corps).status_code == statut
    assert sentiment.texte is None
