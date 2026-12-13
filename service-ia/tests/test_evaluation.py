"""Script d'évaluation : classement des résultats, choix des candidats et CSV (service simulé)."""

import json
import re
from pathlib import Path

import httpx
import pytest
from PIL import Image

from evaluation.evaluer_reconnaissance import (DOSSIER, Mesure, candidat, ecrire_csv, evaluer, lister_photos, resume,
                                               taux, voisins)

MONUMENTS = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))


def mesure(attendu, code_brut, score):
    return Mesure("p.jpg", "aucun" if attendu == "AUCUN" else "monument", attendu, "Marrakech", "A,B", code_brut, score, 100)


def test_resultat_selon_le_seuil():
    assert mesure("KOUTOUBIA", "KOUTOUBIA", 0.7).resultat(0.6) == "correct"
    assert mesure("KOUTOUBIA", "KOUTOUBIA", 0.7).resultat(0.8) == "non reconnu"
    assert mesure("KOUTOUBIA", "PALAIS_BAHIA", 0.7).resultat(0.6) == "mauvais monument"
    assert mesure("AUCUN", "PALAIS_BAHIA", 0.7).resultat(0.6) == "faux positif"
    assert mesure("AUCUN", "", 0.1).resultat(0.0) == "correct"
    assert taux([], 0.6, "correct") is None


def test_evaluation_complete(tmp_path, capsys):
    for dossier in ["KOUTOUBIA", "SELFIE_KOUTOUBIA", "SELFIE_AUCUN", "AUCUN", "INCONNU"]:
        (tmp_path / dossier).mkdir()
        Image.new("RGB", (2000, 1000)).save(tmp_path / dossier / "a.JPG", "JPEG")
    appels = []

    def service(requete):
        appels.append(requete)
        return httpx.Response(200, json={"codeMonument": "KOUTOUBIA", "scoreConfiance": 0.8})

    photos = lister_photos(tmp_path, {m["code"] for m in MONUMENTS})
    with httpx.Client(base_url="http://ia", transport=httpx.MockTransport(service)) as client:
        mesures = evaluer(client, photos, MONUMENTS)

    villes = {m["ville"] for m in MONUMENTS}
    erreurs = capsys.readouterr().err
    assert "INCONNU" in erreurs and "SELFIE_AUCUN" in erreurs
    assert len([m for m in mesures if m.attendu == "AUCUN"]) == len(villes)
    assert [(m.type, m.ville) for m in mesures if m.attendu == "KOUTOUBIA"] == [
        ("monument", "Marrakech"), ("selfie", "Marrakech")]
    assert all(a.url.params["seuil"] == "0" for a in appels)

    ecrire_csv(mesures, 0.6, tmp_path / "r" / "r.csv")
    lignes = (tmp_path / "r" / "r.csv").read_text(encoding="utf-8-sig").splitlines()
    assert lignes[0] == "photo;type;attendu;ville;candidats;code_brut;score;temps_ms;predit;resultat"
    assert len(lignes) == len(mesures) + 1
    texte = resume(mesures, 0.6)
    assert "1 monuments, 1 selfies, 6 sans monument" in texte
    assert "Selfies reconnus" in texte


def test_les_selfies_ont_leur_propre_taux():
    selfie = Mesure("s.jpg", "selfie", "KOUTOUBIA", "Marrakech", "A,B", "", 0.2, 100)
    ligne = next(l for l in resume([mesure("KOUTOUBIA", "KOUTOUBIA", 0.9), selfie], 0.6).splitlines() if " *" in l)
    assert ligne.split() == ["0.60", "*", "100", "%", "0", "%", "0", "%", "0", "%", "-"]


MIGRATIONS = Path(__file__).parents[2] / "backend" / "src" / "main" / "resources" / "db" / "migration"


@pytest.mark.skipif(not MIGRATIONS.is_dir(), reason="dépôt complet nécessaire")
def test_monuments_identiques_a_la_base():
    """monuments.json recopie les données de V6 (nom, ville, coordonnées) et de V11 (nom anglais)."""
    v6 = (MIGRATIONS / "V6__seed_villes_lieux.sql").read_text(encoding="utf-8")
    v11 = (MIGRATIONS / "V11__monument_nom_anglais.sql").read_text(encoding="utf-8")
    texte = r"'((?:[^']|'')*)'"
    lignes = re.findall(rf"\({texte}, {texte}, {texte}, ([-\d.]+), ([-\d.]+),.*?'([A-Z_]+)'\)", v6.split("ins AS")[0], re.S)
    base = {code: (nom.replace("''", "'"), ville, float(lat), float(lon)) for nom, ville, _, lat, lon, code in lignes}
    assert base == {m["code"]: (m["nom"], m["ville"], m["latitude"], m["longitude"]) for m in MONUMENTS}
    assert dict(re.findall(rf"\('([A-Z_]+)', {texte}\)", v11)) == {m["code"]: m["nomAnglais"] for m in MONUMENTS}


def test_candidats_du_voisinage():
    koutoubia, hassan = (next(m for m in MONUMENTS if m["code"] == c) for c in ("KOUTOUBIA", "TOUR_HASSAN"))
    assert {m["code"] for m in voisins(koutoubia, MONUMENTS, None)} == {
        "KOUTOUBIA", "PALAIS_BAHIA", "MEDERSA_BEN_YOUSSEF", "TOMBEAUX_SAADIENS"}
    assert {m["code"] for m in voisins(koutoubia, MONUMENTS, 1.0)} == {"KOUTOUBIA", "TOMBEAUX_SAADIENS"}
    assert voisins(hassan, MONUMENTS, 1.0) == [hassan]  # la Kasbah des Oudayas est à 1,5 km


def test_le_candidat_porte_le_nom_anglais():
    m = {"code": "TOUR_HASSAN", "nom": "Tour Hassan", "nomAnglais": "Hassan Tower", "ville": "Rabat", "latitude": 34.0}
    assert candidat(m) == {"code": "TOUR_HASSAN", "nom": "Hassan Tower", "ville": "Rabat"}
    assert candidat({**m, "nomAnglais": None})["nom"] == "Tour Hassan"


def test_evaluation_avec_filtre_gps(tmp_path):
    for dossier in ["TOUR_HASSAN", "AUCUN"]:
        (tmp_path / dossier).mkdir()
        Image.new("RGB", (64, 64)).save(tmp_path / dossier / "a.jpg")
    service = httpx.MockTransport(lambda _: httpx.Response(200, json={"codeMonument": None, "scoreConfiance": 0.1}))
    with httpx.Client(base_url="http://ia", transport=service) as client:
        mesures = evaluer(client, lister_photos(tmp_path, {"TOUR_HASSAN"}), MONUMENTS, 1.0)

    assert [m.candidats for m in mesures if m.attendu == "TOUR_HASSAN"] == ["TOUR_HASSAN"]
    groupes = [m.candidats for m in mesures if m.attendu == "AUCUN"]
    assert len(groupes) == len(set(groupes)) > 6  # chaque voisinage une seule fois
