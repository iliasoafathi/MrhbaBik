# service-ia

Reconnaissance de monuments (CLIP zero-shot) et analyse de sentiments. Inférence seulement, sur CPU.

## Lancer

Les modèles (environ 1,7 Go) sont téléchargés une seule fois dans `D:/HFCache`, partagé entre Docker et le poste.
Autre dossier : variable `HF_CACHE_HOTE` dans `.env` (Docker) et `HF_HOME` (en local).

```powershell
docker compose up -d service-ia          # http://localhost:8000/docs

# ou en local, depuis service-ia/
$env:HF_HOME = "D:/HFCache"
.venv\Scripts\python -m uvicorn app.main:app --port 8000
```

Sans `HF_HOME`, les modèles sont cherchés dans le profil Windows (`.cache` sur C:) et retéléchargés.

Hôte Linux : le dossier monté doit appartenir à l'utilisateur du conteneur (`chown 1000 <dossier>`).

`POST /recognize` accepte un paramètre facultatif `?seuil=` qui remplace `SEUIL_VISION` : il est réservé au script
d'évaluation, le back-end ne l'utilise pas.

Installation locale : `pip install torch==2.15.0 --index-url https://download.pytorch.org/whl/cpu`, puis
`pip install -r requirements-dev.txt`.

## Tests

```powershell
.venv\Scripts\python -m pytest             # rapides, faux modèles
$env:HF_HOME = "D:/HFCache"
.venv\Scripts\python -m pytest -m modeles -s   # vrais modèles, à la demande
```

## Calibrer SEUIL_VISION

Déposer les photos dans `evaluation/photos/` (codes dans `evaluation/monuments.json`) :

- `<CODE_MONUMENT>/` : le monument, dont des vues intérieures pour les médersas et le palais de la Bahia ;
- `SELFIE_<CODE_MONUMENT>/` : selfies devant le monument, qui doit être reconnu (taux affiché à part) ;
- `AUCUN/` : photos sans monument, y compris hors sujet (repas, capture d'écran, pièce moderne).

Puis, service démarré :

```powershell
.venv\Scripts\python evaluation/evaluer_reconnaissance.py         # candidats : toute la ville
.venv\Scripts\python evaluation/evaluer_reconnaissance.py --gps   # candidats : moins de 1 km, comme l'application
```

Le résumé compare plusieurs seuils ; le détail est dans `evaluation/resultats/`. Photos et résultats ne sont pas
commités. Jeux de photos et résultats obtenus : [evaluation/README.md](evaluation/README.md).

## Classes négatives

La photo est comparée aux monuments candidats et aux classes de `CLASSES_NEGATIVES` (`app/config.py`) : rue ou bâtiment
ordinaire, portrait sans bâtiment, pièce moderne, nourriture, paysage naturel, capture d'écran, image vide. Si l'une
d'elles l'emporte, `codeMonument` est null. Les garder étroites : un selfie devant un monument ou l'intérieur d'une
médersa doivent rester reconnus. Après une modification, relancer les tests `modeles` et l'évaluation.

## Leurres et distance

- `MONUMENTS_LEURRES` : monuments connus mais absents de la base (Bab Agnaou, El Badi...), comparés à la photo comme des
  classes négatives nommées. Si l'un d'eux l'emporte, `codeMonument` est null et la réponse contient `monumentProche`, son
  nom ; ce champ est absent sinon. Variable d'environnement : JSON `[{"nom", "ville"}]`, `[]` pour les désactiver.
- `MARGE_LEURRES` (3) : avance nécessaire à un leurre pour l'emporter. À 0, nos propres monuments sont rejetés.
- `POIDS_PROXIMITE` (4) : pénalise les candidats plus éloignés que le plus proche, si `distanceMetres` est fourni.

Un monument ajouté à la base doit être retiré de `MONUMENTS_LEURRES`. Mesures : [evaluation/README.md](evaluation/README.md).
