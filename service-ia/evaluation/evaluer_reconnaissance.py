"""Évalue /recognize sur vos propres photos, pour calibrer SEUIL_VISION.

Photos (non commitées) :
    evaluation/photos/<CODE_MONUMENT>/*.jpg   ex. photos/KOUTOUBIA/photo1.jpg (codes : monuments.json)
    evaluation/photos/SELFIE_<CODE>/*.jpg     selfies devant ce monument, qui doit être reconnu
    evaluation/photos/AUCUN/*.jpg             photos sans monument

Lancement, service-ia démarré :
    python evaluation/evaluer_reconnaissance.py [--url http://localhost:8000] [--seuil 0.6]

Candidats envoyés : tous les monuments de la ville du monument attendu. Une photo AUCUN est testée avec
les candidats de chaque ville. Le service est appelé avec ?seuil=0 : le seuil est ensuite appliqué ici,
ce qui permet de comparer plusieurs seuils sans relancer les calculs.
"""

import argparse
import csv
import io
import json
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
        "(une par photo AUCUN et par ville)",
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


def evaluer(client: httpx.Client, photos: list[tuple[str, str, Path]], monuments: list[dict]) -> list[Mesure]:
    par_ville: dict[str, list[dict]] = {}
    for m in monuments:
        par_ville.setdefault(m["ville"], []).append(m)
    ville_de = {m["code"]: m["ville"] for m in monuments}

    def appeler(octets: bytes, ville: str) -> dict:
        reponse = client.post("/recognize", params={"seuil": 0}, files={"image": ("photo.jpg", octets, "image/jpeg")},
                              data={"candidats": json.dumps(par_ville[ville])})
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
        for ville in par_ville if attendu == AUCUN else [ville_de[attendu]]:
            if ville not in chauffees:  # encodage initial des prompts de la ville : hors mesure
                appeler(octets, ville)
                chauffees.add(ville)
            debut = time.perf_counter()
            r = appeler(octets, ville)
            duree = time.perf_counter() - debut
            mesures.append(Mesure(f"{photo.parent.name}/{photo.name}", genre, attendu, ville,
                                  r["codeMonument"] or "", r["scoreConfiance"], round(duree * 1000)))
    return mesures


def main() -> int:
    parseur = argparse.ArgumentParser(description="Évaluation de /recognize pour calibrer SEUIL_VISION")
    parseur.add_argument("--url", default="http://localhost:8000")
    parseur.add_argument("--photos", type=Path, default=DOSSIER / "photos")
    parseur.add_argument("--sortie", type=Path, default=DOSSIER / "resultats" / "reconnaissance.csv")
    parseur.add_argument("--seuil", type=float, default=0.6, help="seuil appliqué dans le CSV (défaut 0.6)")
    options = parseur.parse_args()

    monuments = json.loads((DOSSIER / "monuments.json").read_text(encoding="utf-8"))
    photos = lister_photos(options.photos, {m["code"] for m in monuments})
    if not photos:
        print(f"Aucune photo dans {options.photos} (attendu : <CODE_MONUMENT>/, {PREFIXE_SELFIE}<CODE>/ et {AUCUN}/).",
              file=sys.stderr)
        return 1
    try:
        with httpx.Client(base_url=options.url, timeout=30) as client:
            mesures = evaluer(client, photos, monuments)
    except httpx.HTTPError as e:
        print(f"service-ia ne répond pas correctement ({options.url}) : {e}", file=sys.stderr)
        return 1
    if not mesures:
        print("Aucune photo lisible.", file=sys.stderr)
        return 1
    ecrire_csv(mesures, options.seuil, options.sortie)
    print(resume(mesures, options.seuil))
    print(f"\nDétail par photo : {options.sortie}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
