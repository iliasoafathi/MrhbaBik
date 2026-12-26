"""Évalue /recognize sur un jeu de photos : taux de reconnaissance, faux monuments, matrice de confusion et erreurs
par type de photo.

Deux jeux de photos (non commités, voir README) :
    réglage  evaluation/photos/<DOSSIER>/       sert à choisir les paramètres
    test     evaluation/photos/test/<DOSSIER>/  sert seulement à mesurer
avec pour <DOSSIER> :
    <CODE_MONUMENT>   ex. KOUTOUBIA (codes : monuments.json)
    SELFIE_<CODE>     personnes devant ce monument, qui doit être reconnu
    AUCUN             photos sans monument de la base
Le type de chaque photo (exterieur, interieur, nuit, selfie, qualite) est lu dans la colonne « type » de
photos/sources.csv ; une photo absente du fichier est classée « non annoté ».

Lancement, service-ia démarré :
    python evaluation/evaluer_reconnaissance.py [--jeu test] [--gps] [--etape "libellé"]

Candidats envoyés, avec leur nom anglais comme le fait le back-end :
    par défaut   tous les monuments de la ville du monument attendu ;
    --gps        ceux à moins de 1 km (--rayon) d'une position simulée, décalée du monument d'une distance tirée
                 entre 0 et --bruit-gps mètres (150 par défaut) dans une direction au hasard. Le tirage dépend
                 seulement du nom de la photo : deux évaluations utilisent les mêmes positions.
Une photo AUCUN est testée avec chaque groupe de candidats possible (les villes, ou les voisinages avec --gps).
Le service est appelé avec ?seuil=0 : le seuil est appliqué ici, ce qui permet de comparer plusieurs seuils sans
relancer les calculs.
"""

import argparse
import csv
import hashlib
import io
import json
import math
import random
import sys
import time
from collections import Counter
from dataclasses import asdict, dataclass
from pathlib import Path

import httpx
from PIL import Image, ImageOps

DOSSIER = Path(__file__).resolve().parent
PHOTOS = DOSSIER / "photos"
DOSSIER_TEST = "test"
SOURCES = PHOTOS / "sources.csv"
AUCUN = "AUCUN"
PREFIXE_SELFIE = "SELFIE_"
EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp"}
SEUILS = [0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9]
TYPES = ["exterieur", "interieur", "nuit", "selfie", "qualite"]
NON_ANNOTE = "non annoté"
RAYON_TERRE_KM = 6371.0088


@dataclass
class Photo:
    genre: str  # monument, selfie ou aucun
    attendu: str
    chemin: Path
    type_photo: str = NON_ANNOTE  # exterieur, interieur, nuit, selfie, qualite


@dataclass
class Mesure:
    photo: str
    genre: str  # monument, selfie ou aucun
    type_photo: str
    attendu: str
    ville: str
    candidats: str  # codes envoyés, séparés par des virgules
    code_brut: str  # meilleur monument sans seuil ; vide si une classe négative l'emporte
    score: float
    temps_ms: int
    monument_proche: str = ""  # leurre gagnant : monument connu, absent de la base

    def predit(self, seuil: float) -> str:
        return self.code_brut if self.code_brut and self.score >= seuil else AUCUN

    def resultat(self, seuil: float) -> str:
        predit = self.predit(seuil)
        if predit == self.attendu:
            return "correct"
        if self.attendu == AUCUN:
            return "faux positif"
        return "non reconnu" if predit == AUCUN else "mauvais monument"

    def faux_monument(self, seuil: float) -> bool:
        """Un monument affiché alors que ce n'est pas le bon : l'erreur la plus gênante pour le visiteur."""
        return self.resultat(seuil) in ("mauvais monument", "faux positif")


def taux(mesures: list[Mesure], seuil: float, resultat: str) -> float | None:
    """Part des mesures ayant ce résultat ; None s'il n'y a aucune mesure."""
    return sum(m.resultat(seuil) == resultat for m in mesures) / len(mesures) if mesures else None


def pourcentage(valeur: float | None) -> str:
    return "-" if valeur is None else f"{valeur * 100:.0f} %"


def avec_monument(mesures: list[Mesure]) -> list[Mesure]:
    return [m for m in mesures if m.genre != "aucun"]


@dataclass(frozen=True)
class Indicateurs:
    """Les trois chiffres du tableau comparatif du README."""

    reconnus: int
    photos_monument: int
    faux_monuments: int
    reponses: int
    temps_moyen_ms: float


def indicateurs(mesures: list[Mesure], seuil: float) -> Indicateurs:
    avec = avec_monument(mesures)
    return Indicateurs(sum(m.resultat(seuil) == "correct" for m in avec), len(avec),
                       sum(m.faux_monument(seuil) for m in mesures), len(mesures),
                       sum(m.temps_ms for m in mesures) / len(mesures) if mesures else 0)


def ligne_tableau(etape: str, jeu: str, mode: str, i: Indicateurs) -> str:
    """Ligne Markdown prête à coller dans evaluation/README.md."""
    reconnus = i.reconnus / i.photos_monument if i.photos_monument else None
    faux = i.faux_monuments / i.reponses if i.reponses else None
    return (f"| {etape} | {jeu} | {mode} | {pourcentage(reconnus)} ({i.reconnus}/{i.photos_monument}) "
            f"| {pourcentage(faux)} ({i.faux_monuments}/{i.reponses}) | {i.temps_moyen_ms:.0f} ms |")


def resume(mesures: list[Mesure], seuil: float) -> str:
    avec, selfies, sans = ([m for m in mesures if m.genre == t] for t in ("monument", "selfie", "aucun"))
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


def matrice_confusion(mesures: list[Mesure], seuil: float) -> tuple[list[str], dict[tuple[str, str], int]]:
    """Étiquettes (monuments présents, puis AUCUN) et nombre de mesures par couple (attendu, prédit)."""
    comptes = Counter((m.attendu, m.predit(seuil)) for m in mesures)
    codes = sorted({c for couple in comptes for c in couple} - {AUCUN})
    return [*codes, AUCUN], dict(comptes)


def texte_confusion(mesures: list[Mesure], seuil: float) -> str:
    etiquettes, comptes = matrice_confusion(mesures, seuil)
    courtes = [e[:6] for e in etiquettes]
    largeur = max(len(e) for e in etiquettes)
    lignes = ["Matrice de confusion (lignes : attendu, colonnes : prédit)",
              " " * largeur + "".join(f"{c:>7}" for c in courtes)]
    for attendu in etiquettes:
        if any(comptes.get((attendu, p)) for p in etiquettes):
            lignes.append(f"{attendu:<{largeur}}" + "".join(f"{comptes.get((attendu, p), 0) or '.':>7}"
                                                             for p in etiquettes))
    return "\n".join(lignes)


def erreurs_par_type(mesures: list[Mesure], seuil: float) -> str:
    """Résultats par type de photo : où se concentrent les erreurs."""
    resultats = ["correct", "non reconnu", "mauvais monument", "faux positif"]
    lignes = ["Par type de photo      Mesures  " + "".join(f"{r:>18}" for r in resultats)]
    presents = {m.type_photo for m in mesures}
    for type_photo in [*TYPES, *sorted(presents - set(TYPES))]:
        groupe = [m for m in mesures if m.type_photo == type_photo]
        if groupe:
            comptes = Counter(m.resultat(seuil) for m in groupe)
            lignes.append(f"{type_photo:<20}  {len(groupe):>7}  " + "".join(f"{comptes[r]:>18}" for r in resultats))
    return "\n".join(lignes)


def liste_erreurs(mesures: list[Mesure], seuil: float) -> str:
    erreurs = [m for m in mesures if m.resultat(seuil) != "correct"]
    lignes = [f"Erreurs ({len(erreurs)})"]
    lignes += [f"  {m.type_photo:<10} {m.photo:<45} attendu {m.attendu:<20} prédit {m.predit(seuil):<20} "
               f"score {m.score:.2f}  [{m.candidats}]" for m in sorted(erreurs, key=lambda m: (m.type_photo, m.photo))]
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


def ecrire_confusion(mesures: list[Mesure], seuil: float, sortie: Path) -> None:
    etiquettes, comptes = matrice_confusion(mesures, seuil)
    with sortie.open("w", newline="", encoding="utf-8-sig") as f:
        ecrivain = csv.writer(f, delimiter=";")
        ecrivain.writerow(["attendu \\ prédit", *etiquettes])
        for attendu in etiquettes:
            ecrivain.writerow([attendu, *(comptes.get((attendu, p), 0) for p in etiquettes)])


def preparer(photo: Path) -> bytes:
    """Même traitement que l'application : 1024 px de côté au plus, JPEG qualité 80."""
    with Image.open(photo) as image:
        image = ImageOps.exif_transpose(image).convert("RGB")
        image.thumbnail((1024, 1024))
        tampon = io.BytesIO()
        image.save(tampon, "JPEG", quality=80)
        return tampon.getvalue()


def lire_types(sources: Path) -> dict[str, str]:
    """Type de chaque photo, par chemin relatif à photos/ (ex. test/KOUTOUBIA/01-nuit.jpg)."""
    if not sources.is_file():
        return {}
    with sources.open(encoding="utf-8-sig", newline="") as f:
        return {ligne["fichier"]: ligne["type"] for ligne in csv.DictReader(f, delimiter=";") if ligne.get("type")}


def lister_photos(racine: Path, codes: set[str], types: dict[str, str] | None = None) -> list[Photo]:
    """Photos des dossiers <CODE>, SELFIE_<CODE> et AUCUN ; un dossier inconnu est signalé et ignoré."""
    types = types or {}
    photos = []
    for dossier in sorted(d for d in racine.iterdir() if d.is_dir()) if racine.is_dir() else []:
        if dossier.name == DOSSIER_TEST:  # jeu de test, rangé sous le jeu de réglage
            continue
        attendu = dossier.name.removeprefix(PREFIXE_SELFIE)
        selfie = attendu != dossier.name
        if attendu not in codes and (selfie or attendu != AUCUN):
            print(f"Dossier ignoré, code inconnu : {dossier.name}", file=sys.stderr)
            continue
        genre = "selfie" if selfie else "aucun" if attendu == AUCUN else "monument"
        for p in sorted(dossier.iterdir()):
            if p.suffix.lower() in EXTENSIONS:
                cle = p.relative_to(PHOTOS).as_posix() if p.is_relative_to(PHOTOS) else f"{dossier.name}/{p.name}"
                photos.append(Photo(genre, attendu, p, types.get(cle, "selfie" if selfie else NON_ANNOTE)))
    return photos


def codes(groupe: list[dict]) -> str:
    return ",".join(m["code"] for m in groupe)


def distance_km(a: dict, b: dict) -> float:
    """Distance à vol d'oiseau entre deux points {latitude, longitude} (haversine)."""
    lat_a, lat_b = math.radians(a["latitude"]), math.radians(b["latitude"])
    d_lat, d_lon = lat_b - lat_a, math.radians(b["longitude"] - a["longitude"])
    h = math.sin(d_lat / 2) ** 2 + math.cos(lat_a) * math.cos(lat_b) * math.sin(d_lon / 2) ** 2
    return 2 * RAYON_TERRE_KM * math.asin(math.sqrt(h))


def position_simulee(monument: dict, bruit_m: float, graine: str) -> dict:
    """Position du visiteur : à une distance entre 0 et bruit_m du monument, toujours la même pour une graine."""
    tirage = random.Random(hashlib.sha256(graine.encode()).digest())
    distance, cap = tirage.uniform(0, bruit_m) / 1000, tirage.uniform(0, 2 * math.pi)
    lat = monument["latitude"] + math.degrees(distance * math.cos(cap) / RAYON_TERRE_KM)
    lon = monument["longitude"] + math.degrees(
        distance * math.sin(cap) / (RAYON_TERRE_KM * math.cos(math.radians(monument["latitude"]))))
    return {"latitude": lat, "longitude": lon}


def voisins(position: dict, monuments: list[dict], rayon_km: float | None, ville: str | None = None) -> list[dict]:
    """Monuments candidats : ceux de la ville si rayon_km est None, sinon ceux du rayon, du plus proche au plus loin."""
    if rayon_km is None:
        return [m for m in monuments if m["ville"] == (ville or position["ville"])]
    proches = [m for m in monuments if distance_km(position, m) <= rayon_km]
    return sorted(proches, key=lambda m: distance_km(position, m))


def candidat(monument: dict, position: dict | None = None) -> dict:
    """Candidat tel que l'envoie le back-end : nom anglais, sinon nom français ; distance si la position est connue."""
    c = {"code": monument["code"], "nom": monument.get("nomAnglais") or monument["nom"], "ville": monument["ville"]}
    return c if position is None else {**c, "distanceMetres": round(distance_km(position, monument) * 1000)}


def evaluer(client: httpx.Client, photos: list[Photo], monuments: list[dict], rayon_km: float | None = None,
            bruit_m: float = 0) -> list[Mesure]:
    par_code = {m["code"]: m for m in monuments}
    villes = {m["ville"]: voisins(m, monuments, None) for m in monuments}

    def groupes_de(photo: Photo) -> list[tuple[str, list[dict], dict | None]]:
        """(ville, candidats, position) pour chaque appel : un seul pour une photo de monument, tous les lieux pour AUCUN."""
        depart = monuments if photo.attendu == AUCUN else [par_code[photo.attendu]]
        if rayon_km is None:
            return list({m["ville"]: (m["ville"], villes[m["ville"]], None) for m in depart}.values())
        groupes = {}
        for m in depart:
            position = position_simulee(m, bruit_m, f"{photo.chemin.parent.name}/{photo.chemin.name}/{m['code']}")
            groupe = voisins(position, monuments, rayon_km)
            groupes.setdefault(codes(groupe), (m["ville"], groupe, position))
        return [g for g in groupes.values() if g[1]]

    def appeler(octets: bytes, groupe: list[dict], position: dict | None) -> dict:
        reponse = client.post("/recognize", params={"seuil": 0}, files={"image": ("photo.jpg", octets, "image/jpeg")},
                              data={"candidats": json.dumps([candidat(m, position) for m in groupe])})
        reponse.raise_for_status()
        return reponse.json()

    mesures = []
    chauffees = set()
    for photo in photos:
        try:
            octets = preparer(photo.chemin)
        except OSError:
            print(f"Photo illisible, ignorée : {photo.chemin}", file=sys.stderr)
            continue
        for ville, groupe, position in groupes_de(photo):
            if codes(groupe) not in chauffees:  # encodage initial des prompts du groupe : hors mesure
                appeler(octets, groupe, position)
                chauffees.add(codes(groupe))
            debut = time.perf_counter()
            r = appeler(octets, groupe, position)
            duree = time.perf_counter() - debut
            mesures.append(Mesure(f"{photo.chemin.parent.name}/{photo.chemin.name}", photo.genre, photo.type_photo,
                                  photo.attendu, ville, codes(groupe), r["codeMonument"] or "", r["scoreConfiance"],
                                  round(duree * 1000), r.get("monumentProche") or ""))
    return mesures


def main() -> int:
    parseur = argparse.ArgumentParser(description="Évaluation de /recognize")
    parseur.add_argument("--url", default="http://localhost:8000")
    parseur.add_argument("--jeu", choices=["reglage", "test"], default="reglage")
    parseur.add_argument("--photos", type=Path, help="dossier de photos (remplace --jeu)")
    parseur.add_argument("--sortie", type=Path, help="défaut : resultats/<jeu>_<ville ou gps>.csv")
    parseur.add_argument("--gps", action="store_true", help="candidats limités au voisinage d'une position simulée")
    parseur.add_argument("--rayon", type=float, default=1.0, help="rayon en km avec --gps (défaut 1, comme le back-end)")
    parseur.add_argument("--bruit-gps", type=float, default=150, help="écart maximal en m entre la position simulée "
                                                                      "et le monument (défaut 150)")
    parseur.add_argument("--seuil", type=float, default=0.6, help="seuil appliqué (défaut 0.6, comme SEUIL_VISION)")
    parseur.add_argument("--etape", default="?", help="libellé de la ligne du tableau comparatif")
    options = parseur.parse_args()
    racine = options.photos or (PHOTOS / DOSSIER_TEST if options.jeu == "test" else PHOTOS)
    mode = "gps" if options.gps else "ville"
    sortie = options.sortie or DOSSIER / "resultats" / f"{options.jeu}_{mode}.csv"

    monuments = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))
    photos = lister_photos(racine, {m["code"] for m in monuments}, lire_types(SOURCES))
    if not photos:
        print(f"Aucune photo dans {racine} (attendu : <CODE_MONUMENT>/, {PREFIXE_SELFIE}<CODE>/ et {AUCUN}/).",
              file=sys.stderr)
        return 1
    try:
        with httpx.Client(base_url=options.url, timeout=60) as client:
            mesures = evaluer(client, photos, monuments, options.rayon if options.gps else None, options.bruit_gps)
    except httpx.HTTPError as e:
        print(f"service-ia ne répond pas correctement ({options.url}) : {e}", file=sys.stderr)
        return 1
    if not mesures:
        print("Aucune photo lisible.", file=sys.stderr)
        return 1
    ecrire_csv(mesures, options.seuil, sortie)
    ecrire_confusion(mesures, options.seuil, sortie.with_name(sortie.stem + "_confusion.csv"))
    print(f"Jeu : {options.jeu} ({racine})")
    print(f"Candidats : moins de {options.rayon:g} km d'une position à {options.bruit_gps:g} m au plus du monument"
          if options.gps else "Candidats : toute la ville")
    for bloc in (resume(mesures, options.seuil), texte_confusion(mesures, options.seuil),
                 erreurs_par_type(mesures, options.seuil), liste_erreurs(mesures, options.seuil)):
        print(f"\n{bloc}")
    print("\nLigne du tableau comparatif :")
    print(ligne_tableau(options.etape, options.jeu, mode, indicateurs(mesures, options.seuil)))
    print(f"\nDétail par photo : {sortie}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
