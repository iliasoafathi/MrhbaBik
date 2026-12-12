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

Déposer des photos dans `evaluation/photos/<CODE_MONUMENT>/` (codes dans `evaluation/monuments.json`) et des photos
sans monument dans `evaluation/photos/AUCUN/`, puis :

```powershell
.venv\Scripts\python evaluation/evaluer_reconnaissance.py
```

Le résumé compare plusieurs seuils ; le détail est dans `evaluation/resultats/reconnaissance.csv`. Photos et
résultats ne sont pas commités.

## Limite connue

La seule classe négative est « ordinary street or building ». Une image sans rapport (photo unie, capture d'écran)
peut donc être prise pour un monument, parfois avec un score supérieur à 0,9 : relever `SEUIL_VISION` ne suffit pas.
Mettre aussi ce type d'images dans `evaluation/photos/AUCUN/`.
