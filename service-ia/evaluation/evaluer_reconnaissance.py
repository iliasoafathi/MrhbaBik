"""Évalue /recognize sur vos propres photos, pour calibrer SEUIL_VISION.

Photos (non commitées) :
    evaluation/photos/<CODE_MONUMENT>/*.jpg   ex. photos/KOUTOUBIA/photo1.jpg (codes : monuments.json)
    evaluation/photos/SELFIE_<CODE>/*.jpg     selfies devant ce monument, qui doit être reconnu
    evaluation/photos/AUCUN/*.jpg             photos sans monument

Lancement, service-ia démarré :
    python evaluation/evaluer_reconnaissance.py [--url http://localhost:8000] [--seuil 0.6] [--gps]

Candidats envoyés, avec leur nom anglais comme le fait le back-end :
    par défaut   tous les monuments de la ville du monument attendu ;
    --gps        seulement ceux à moins de 1 km (--rayon) du monument attendu, comme dans l'application. Le visiteur
                 est supposé être à l'emplacement du monument ; coordonnées de monuments.json, identiques à la base.
Une photo AUCUN est testée avec chaque groupe de candidats possible (les villes, ou les voisinages avec --gps). Le service est appelé avec ?seuil=0 : le seuil est ensuite appliqué ici,
ce qui permet de comparer plusieurs seuils sans relancer les calculs.
"""

import argparse
import csv
import io
import json
import math
import sys
import time
from dataclasses import asdict, dataclass
from pathlib import Path

import httpx
from PIL import Image, ImageOps

DOSSIER = Path(__file__).resolve().parent
AUCUN = "AUCUN"
PREFIXE_SELFIE = "SELFIE_"
EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp"}
SEUILS = [0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9]


@dataclass
class Mesure:
    photo: str
    type: str  # monument, selfie ou aucun
    attendu: str
    ville: str
    candidats: str  # codes envoyés, séparés par des virgules
    code_brut: str  # meilleur monument sans seuil ; vide si une classe négative l'emporte
    score: float
    temps_ms: int

    def predit(self, seuil: float) -> str:
        return self.code_brut if self.code_brut and self.score >= seuil else AUCUN

    def resultat(self, seuil: float) -> str:
        predit = self.predit(seuil)
        if predit == self.attendu:
            return "correct"
        if self.attendu == AUCUN:
            return "faux positif"
        return "non reconnu" if predit == AUCUN else "mauvais monument"


def taux(mesures: list[Mesure], seuil: float, resultat: str) -> float | None:
    """Part des mesures ayant ce résultat ; None s'il n'y a aucune mesure."""
    return sum(m.resultat(seuil) == resultat for m in mesures) / len(mesures) if mesures else None


def pourcentage(valeur: float | None) -> str:
    return "-" if valeur is None else f"{valeur * 100:.0f} %"


def resume(mesures: list[Mesure], seuil: float) -> str:
    avec, selfies, sans = ([m for m in mesures if m.type == t] for t in ("monument", "selfie", "aucun"))
    lignes = [
        f"Mesures : {len(avec)} monuments, {len(selfies)} selfies, {len(sans)} sans monument "
        "(une par photo AUCUN et par groupe de candidats)",
        f"Photos de monuments avec un seul candidat (cas facile) : {sum(',' not in m.candidats for m in avec)}",
        f"Temps moyen : {sum(m.temps_ms for m in mesures) / len(mesures):.0f} ms (cible ENF-03 : < 2000 ms)",
        "",
        "Seuil    Bonnes réponses  Non reconnus  Mauvais monument  Selfies reconnus  Faux positifs (AUCUN)",
    ]
    for s in sorted({*SEUILS, seuil}):
        lignes.append(f"{s:<4.2f}{' *' if s == seuil else '  '}   {pourcentage(taux(avec, s, 'correct')):>15}"
                      f"  {pourcentage(taux(avec, s, 'non reconnu')):>12}"
                      f"  {pourcentage(taux(avec, s, 'mauvais monument')):>16}"
                      f"  {pourcentage(taux(selfies, s, 'correct')):>16}"
                      f"  {pourcentage(taux(sans, s, 'faux positif')):>21}")
    lignes.append("* seuil évalué ; les trois premières colonnes portent sur les photos de monuments sans selfie")
    return "\n".join(lignes)


def ecrire_csv(mesures: list[Mesure], seuil: float, sortie: Path) -> None:
    """Séparateur « ; » et UTF-8 avec BOM : s'ouvre directement dans Excel en français."""
    sortie.parent.mkdir(parents=True, exist_ok=True)
    with sortie.open("w", newline="", encoding="utf-8-sig") as f:
        champs = [*Mesure.__dataclass_fields__, "predit", "resultat"]
        ecrivain = csv.DictWriter(f, champs, delimiter=";")
        ecrivain.writeheader()
        for m in mesures:
            ecrivain.writerow({**asdict(m), "predit": m.predit(seuil), "resultat": m.resultat(seuil)})


def preparer(photo: Path) -> bytes:
    """Même traitement que l'application : 1024 px de côté au plus, JPEG qualité 80."""
    with Image.open(photo) as image:
        image = ImageOps.exif_transpose(image).convert("RGB")
        image.thumbnail((1024, 1024))
        tampon = io.BytesIO()
        image.save(tampon, "JPEG", quality=80)
        return tampon.getvalue()


def lister_photos(racine: Path, codes: set[str]) -> list[tuple[str, str, Path]]:
    """Triplets (type, code attendu, photo) ; un dossier inconnu est signalé et ignoré."""
    photos = []
    for dossier in sorted(d for d in racine.iterdir() if d.is_dir()) if racine.is_dir() else []:
        attendu = dossier.name.removeprefix(PREFIXE_SELFIE)
        selfie = attendu != dossier.name
        if attendu not in codes and (selfie or attendu != AUCUN):
            print(f"Dossier ignoré, code inconnu : {dossier.name}", file=sys.stderr)
            continue
        genre = "selfie" if selfie else "aucun" if attendu == AUCUN else "monument"
        photos += [(genre, attendu, p) for p in sorted(dossier.iterdir()) if p.suffix.lower() in EXTENSIONS]
    return photos


def codes(groupe: list[dict]) -> str:
    return ",".join(m["code"] for m in groupe)


def distance_km(a: dict, b: dict) -> float:
    """Distance à vol d'oiseau entre deux monuments (haversine)."""
    lat_a, lat_b = math.radians(a["latitude"]), math.radians(b["latitude"])
    d_lat, d_lon = lat_b - lat_a, math.radians(b["longitude"] - a["longitude"])
    h = math.sin(d_lat / 2) ** 2 + math.cos(lat_a) * math.cos(lat_b) * math.sin(d_lon / 2) ** 2
    return 2 * 6371.0088 * math.asin(math.sqrt(h))


def voisins(monument: dict, monuments: list[dict], rayon_km: float | None) -> list[dict]:
    """Monuments candidats : ceux de la même ville, ou ceux du rayon (monument compris) si rayon_km est donné."""
    if rayon_km is None:
        return [m for m in monuments if m["ville"] == monument["ville"]]
    return [m for m in monuments if distance_km(monument, m) <= rayon_km]


def candidat(monument: dict) -> dict:
    """Candidat tel que l'envoie le back-end : nom anglais, sinon nom français."""
    return {"code": monument["code"], "nom": monument.get("nomAnglais") or monument["nom"], "ville": monument["ville"]}


def evaluer(client: httpx.Client, photos: list[tuple[str, str, Path]], monuments: list[dict],
            rayon_km: float | None = None) -> list[Mesure]:
    groupe_de = {m["code"]: (m["ville"], voisins(m, monuments, rayon_km)) for m in monuments}
    groupes = list({codes(g): (ville, g) for ville, g in groupe_de.values()}.values())  # sans doublon

    def appeler(octets: bytes, groupe: list[dict]) -> dict:
        reponse = client.post("/recognize", params={"seuil": 0}, files={"image": ("photo.jpg", octets, "image/jpeg")},
                              data={"candidats": json.dumps([candidat(m) for m in groupe])})
        reponse.raise_for_status()
        return reponse.json()

    mesures = []
    chauffees = set()
    for genre, attendu, photo in photos:
        try:
            octets = preparer(photo)
        except OSError:
            print(f"Photo illisible, ignorée : {photo}", file=sys.stderr)
            continue
        for ville, groupe in groupes if attendu == AUCUN else [groupe_de[attendu]]:
            if codes(groupe) not in chauffees:  # encodage initial des prompts du groupe : hors mesure
                appeler(octets, groupe)
                chauffees.add(codes(groupe))
            debut = time.perf_counter()
            r = appeler(octets, groupe)
            duree = time.perf_counter() - debut
            mesures.append(Mesure(f"{photo.parent.name}/{photo.name}", genre, attendu, ville,
                                  codes(groupe), r["codeMonument"] or "", r["scoreConfiance"], round(duree * 1000)))
    return mesures


def main() -> int:
    parseur = argparse.ArgumentParser(description="Évaluation de /recognize pour calibrer SEUIL_VISION")
    parseur.add_argument("--url", default="http://localhost:8000")
    parseur.add_argument("--photos", type=Path, default=DOSSIER / "photos")
    parseur.add_argument("--sortie", type=Path, help="défaut : resultats/reconnaissance_<ville ou gps>.csv")
    parseur.add_argument("--gps", action="store_true", help="candidats limités au voisinage du monument attendu")
    parseur.add_argument("--rayon", type=float, default=1.0, help="rayon en km avec --gps (défaut 1)")
    parseur.add_argument("--seuil", type=float, default=0.6, help="seuil appliqué dans le CSV (défaut 0.6)")
    options = parseur.parse_args()
    sortie = options.sortie or DOSSIER / "resultats" / f"reconnaissance_{'gps' if options.gps else 'ville'}.csv"

    monuments = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))
    photos = lister_photos(options.photos, {m["code"] for m in monuments})
    if not photos:
        print(f"Aucune photo dans {options.photos} (attendu : <CODE_MONUMENT>/, {PREFIXE_SELFIE}<CODE>/ et {AUCUN}/).",
              file=sys.stderr)
        return 1
    try:
        with httpx.Client(base_url=options.url, timeout=30) as client:
            mesures = evaluer(client, photos, monuments, options.rayon if options.gps else None)
    except httpx.HTTPError as e:
        print(f"service-ia ne répond pas correctement ({options.url}) : {e}", file=sys.stderr)
        return 1
    if not mesures:
        print("Aucune photo lisible.", file=sys.stderr)
        return 1
    ecrire_csv(mesures, options.seuil, sortie)
    print(f"Candidats : monuments à moins de {options.rayon:g} km" if options.gps else "Candidats : toute la ville")
    print(resume(mesures, options.seuil))
    print(f"\nDétail par photo : {sortie}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
