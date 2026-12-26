---
name: service-ia
description: Développer ou modifier le micro-service Python service-ia (FastAPI) qui expose la reconnaissance de monuments par CLIP zero-shot et l'analyse de sentiments. À utiliser pour tout travail dans service-ia/ ou sur son intégration côté Spring.
---

# Micro-service service-ia

Un seul service FastAPI, deux endpoints. **Aucun entraînement de modèle** : inférence uniquement.

## Endpoints (contrat figé, utilisé par le back-end)

`POST /recognize` — multipart : `image` (fichier) + `candidats` (JSON `[{"code","nom","ville","distanceMetres"?}]`)
→ `{"codeMonument": "KOUTOUBIA" | null, "scoreConfiance": 0.0..1.0, "monumentProche"?: "Bab Agnaou Gate"}`
(`monumentProche` : seulement si un leurre l'emporte, avec `codeMonument` null)

`POST /sentiment` — JSON `{"texte": "..."}`
→ `{"sentiment": "POSITIF" | "NEUTRE" | "NEGATIF", "score": 0.0..1.0}`

`GET /health` → `{"status": "ok"}`

## Modèles

- Vision : `openai/clip-vit-base-patch32`, zero-shot.
  - Prompts en anglais : `"a photo of {nom} in {ville}, Morocco"` par candidat, plus **plusieurs classes
    négatives** listées dans `CLASSES_NEGATIVES` (`app/config.py`) : rue ou bâtiment ordinaire, portrait sans bâtiment
    visible, pièce moderne ordinaire, nourriture, paysage naturel (montagnes ou désert), capture d'écran, image vide.
  - `nom` doit être le **nom anglais** du monument (« Hassan Tower », pas « Tour Hassan ») : CLIP confond sinon les
    monuments d'une même ville.
  - Garder ces classes étroites : pas de classe « personne » générique (selfies devant les monuments), ni « intérieur »
    générique (médersas et palais de la Bahia photographiés de l'intérieur).
  - Leurres (`MONUMENTS_LEURRES`) : monuments absents de la base, en classes négatives nommées, avec `MARGE_LEURRES`.
    Retirer de la liste un monument ajouté à la base. `POIDS_PROXIMITE` départage les candidats selon la distance.
    Régler sur le jeu de réglage d'`evaluation/`, jamais sur le jeu de test.
  - Softmax sur les similarités ; si une classe négative gagne ou score < `SEUIL_VISION` (défaut 0.6,
    variable d'environnement) → `codeMonument = null`.
- Sentiment : `cardiffnlp/twitter-xlm-roberta-base-sentiment` ; mapper les labels vers POSITIF / NEUTRE / NEGATIF.

## Performance (obligatoire)

- Charger les deux modèles **une seule fois** au démarrage (lifespan FastAPI), jamais par requête.
- `torch.no_grad()` pour toute inférence ; `model.eval()`.
- Mettre en cache les vecteurs texte des prompts déjà calculés (dictionnaire en mémoire).
- PyTorch CPU : `pip install torch --index-url https://download.pytorch.org/whl/cpu`.
- Cache Hugging Face dans `/root/.cache/huggingface`, monté en volume Docker.
- Refuser les images > 5 Mo ou non-image (HTTP 400).

## Fichiers

```
service-ia/
  app/main.py        FastAPI + lifespan
  app/vision.py      CLIP zero-shot
  app/sentiment.py   classification
  app/schemas.py     modèles Pydantic
  tests/             pytest (images et textes d'exemple)
  requirements.txt   Dockerfile
```

## Intégration côté Spring

`RestClient` avec timeout (connexion 2 s, lecture 10 s) ; en cas d'échec, réponse dégradée claire
(« reconnaissance indisponible »), jamais d'erreur 500 brute. Profil Spring `mock` : réponses factices.
Le back-end fournit les `candidats` après filtrage PostGIS des monuments à moins de ~1 km de la position,
construits avec `CandidatMonument.depuis(monument)` : `nom` = `Monument.nomAnglais`, ou `nom` s'il est vide. Tout nouveau
monument doit avoir un `nomAnglais`.
