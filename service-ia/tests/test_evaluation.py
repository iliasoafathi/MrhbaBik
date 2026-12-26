"""Script d'évaluation : classement des résultats, choix des candidats et CSV (service simulé)."""

import json
import re
from pathlib import Path

import httpx
import pytest
from PIL import Image

from evaluation.evaluer_reconnaissance import (DOSSIER, Mesure, Photo, candidat, distance_km, ecrire_csv,
                                               erreurs_par_type, evaluer, indicateurs, ligne_tableau, lire_types,
                                               lister_photos, matrice_confusion, position_simulee, resume, taux,
                                               voisins)

MONUMENTS = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))


def mesure(attendu, code_brut, score, type_photo="exterieur"):
    return Mesure("p.jpg", "aucun" if attendu == "AUCUN" else "monument", type_photo, attendu, "Marrakech", "A,B",
                  code_brut, score, 100)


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
    assert [(m.genre, m.ville) for m in mesures if m.attendu == "KOUTOUBIA"] == [
        ("monument", "Marrakech"), ("selfie", "Marrakech")]
    assert all(a.url.params["seuil"] == "0" for a in appels)

    ecrire_csv(mesures, 0.6, tmp_path / "r" / "r.csv")
    lignes = (tmp_path / "r" / "r.csv").read_text(encoding="utf-8-sig").splitlines()
    assert lignes[0] == "photo;genre;type_photo;attendu;ville;candidats;code_brut;score;temps_ms;monument_proche;predit;resultat"
    assert len(lignes) == len(mesures) + 1
    texte = resume(mesures, 0.6)
    assert "1 monuments, 1 selfies, 6 sans monument" in texte
    assert "Selfies reconnus" in texte


def test_les_selfies_ont_leur_propre_taux():
    selfie = Mesure("s.jpg", "selfie", "selfie", "KOUTOUBIA", "Marrakech", "A,B", "", 0.2, 100)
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


def test_le_candidat_porte_la_distance_quand_la_position_est_connue():
    koutoubia, tombeaux = (next(m for m in MONUMENTS if m["code"] == c) for c in ("KOUTOUBIA", "TOMBEAUX_SAADIENS"))
    assert candidat(koutoubia, koutoubia)["distanceMetres"] == 0
    assert candidat(tombeaux, koutoubia)["distanceMetres"] == round(distance_km(koutoubia, tombeaux) * 1000) > 500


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


def test_types_lus_dans_sources_et_jeu_de_test_ignore(tmp_path):
    sources = tmp_path / "sources.csv"
    sources.write_text("\ufefffichier;type;jeu\nKOUTOUBIA/a.jpg;nuit;reglage\n", encoding="utf-8")
    assert lire_types(sources) == {"KOUTOUBIA/a.jpg": "nuit"}
    for dossier in ["KOUTOUBIA", "test"]:
        (tmp_path / dossier).mkdir()
        Image.new("RGB", (8, 8)).save(tmp_path / dossier / "a.jpg")
    photos = lister_photos(tmp_path, {"KOUTOUBIA"}, lire_types(sources))
    assert [(p.attendu, p.type_photo) for p in photos] == [("KOUTOUBIA", "nuit")]


def test_matrice_de_confusion_et_erreurs_par_type():
    mesures = [mesure("KOUTOUBIA", "KOUTOUBIA", 0.9), mesure("KOUTOUBIA", "PALAIS_BAHIA", 0.9, "nuit"),
               mesure("AUCUN", "KOUTOUBIA", 0.9, "interieur"), mesure("AUCUN", "", 0.2)]
    etiquettes, comptes = matrice_confusion(mesures, 0.6)
    assert etiquettes == ["KOUTOUBIA", "PALAIS_BAHIA", "AUCUN"]
    assert comptes == {("KOUTOUBIA", "KOUTOUBIA"): 1, ("KOUTOUBIA", "PALAIS_BAHIA"): 1,
                       ("AUCUN", "KOUTOUBIA"): 1, ("AUCUN", "AUCUN"): 1}
    lignes = {l.split()[0]: l.split()[1:] for l in erreurs_par_type(mesures, 0.6).splitlines()[1:]}
    assert lignes == {"exterieur": ["2", "2", "0", "0", "0"], "interieur": ["1", "0", "0", "0", "1"],
                      "nuit": ["1", "0", "0", "1", "0"]}


def test_ligne_du_tableau_comparatif():
    mesures = [mesure("KOUTOUBIA", "KOUTOUBIA", 0.9), mesure("KOUTOUBIA", "PALAIS_BAHIA", 0.9),
               mesure("AUCUN", "KOUTOUBIA", 0.9), mesure("AUCUN", "", 0.2)]
    assert ligne_tableau("0. Référence", "test", "gps", indicateurs(mesures, 0.6)) == (
        "| 0. Référence | test | gps | 50 % (1/2) | 50 % (2/4) | 100 ms |")


def test_position_simulee_reproductible_et_dans_le_rayon():
    koutoubia = next(m for m in MONUMENTS if m["code"] == "KOUTOUBIA")
    a, b = position_simulee(koutoubia, 150, "x"), position_simulee(koutoubia, 150, "x")
    assert a == b != position_simulee(koutoubia, 150, "y")
    assert all(distance_km(koutoubia, position_simulee(koutoubia, 150, str(i))) <= 0.1501 for i in range(200))
    assert position_simulee(koutoubia, 0, "x") == pytest.approx({k: koutoubia[k] for k in ("latitude", "longitude")})


def test_evaluation_gps_avec_bruit(tmp_path):
    (tmp_path / "KOUTOUBIA").mkdir()
    Image.new("RGB", (64, 64)).save(tmp_path / "KOUTOUBIA" / "a.jpg")
    service = httpx.MockTransport(lambda _: httpx.Response(200, json={"codeMonument": None, "scoreConfiance": 0.1}))
    with httpx.Client(base_url="http://ia", transport=service) as client:
        mesures = evaluer(client, [Photo("monument", "KOUTOUBIA", tmp_path / "KOUTOUBIA" / "a.jpg")], MONUMENTS,
                          1.0, 150)
    assert len(mesures) == 1 and "KOUTOUBIA" in mesures[0].candidats.split(",")
