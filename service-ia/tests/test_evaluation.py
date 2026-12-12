"""Script d'évaluation : classement des résultats, choix des candidats et CSV (service simulé)."""

import json

import httpx
from PIL import Image

from evaluation.evaluer_reconnaissance import DOSSIER, Mesure, ecrire_csv, evaluer, lister_photos, resume, taux

MONUMENTS = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))


def mesure(attendu, code_brut, score):
    return Mesure("p.jpg", attendu, "Marrakech", code_brut, score, 100)


def test_resultat_selon_le_seuil():
    assert mesure("KOUTOUBIA", "KOUTOUBIA", 0.7).resultat(0.6) == "correct"
    assert mesure("KOUTOUBIA", "KOUTOUBIA", 0.7).resultat(0.8) == "non reconnu"
    assert mesure("KOUTOUBIA", "PALAIS_BAHIA", 0.7).resultat(0.6) == "mauvais monument"
    assert mesure("AUCUN", "PALAIS_BAHIA", 0.7).resultat(0.6) == "faux positif"
    assert mesure("AUCUN", "", 0.1).resultat(0.0) == "correct"
    assert taux([], 0.6, "correct") is None


def test_evaluation_complete(tmp_path, capsys):
    for dossier in ["KOUTOUBIA", "AUCUN", "INCONNU"]:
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
    assert "INCONNU" in capsys.readouterr().err
    assert len([m for m in mesures if m.attendu == "AUCUN"]) == len(villes)
    assert [m.ville for m in mesures if m.attendu == "KOUTOUBIA"] == ["Marrakech"]
    assert all(a.url.params["seuil"] == "0" for a in appels)

    ecrire_csv(mesures, 0.6, tmp_path / "r" / "r.csv")
    lignes = (tmp_path / "r" / "r.csv").read_text(encoding="utf-8-sig").splitlines()
    assert lignes[0] == "photo;attendu;ville;code_brut;score;temps_ms;predit;resultat"
    assert len(lignes) == len(mesures) + 1
    assert "Temps moyen" in resume(mesures, 0.6)
