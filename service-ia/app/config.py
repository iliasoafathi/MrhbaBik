"""Configuration par variables d'environnement."""

import os

# Sans cette option, transformers télécharge en arrière-plan une seconde copie (safetensors) de chaque modèle
# publié en .bin : environ 1,7 Go de disque en double.
os.environ.setdefault("DISABLE_SAFETENSORS_CONVERSION", "1")

MODELE_VISION = os.getenv("MODELE_VISION", "openai/clip-vit-base-patch32")
MODELE_SENTIMENT = os.getenv("MODELE_SENTIMENT", "cardiffnlp/twitter-xlm-roberta-base-sentiment")

# Probabilité minimale du meilleur monument pour le reconnaître (calibrée avec evaluation/).
SEUIL_VISION = float(os.getenv("SEUIL_VISION", "0.6"))

# Photo : 5 Mo au plus (ENF-09).
TAILLE_MAX_IMAGE = 5 * 1024 * 1024
# Une petite image très compressée peut occuper des centaines de Mo une fois décodée.
PIXELS_MAX_IMAGE = 50_000_000
