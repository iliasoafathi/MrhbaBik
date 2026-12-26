"""Configuration par variables d'environnement."""

import os

# Sans cette option, transformers télécharge en arrière-plan une seconde copie (safetensors) de chaque modèle
# publié en .bin : environ 1,7 Go de disque en double.
os.environ.setdefault("DISABLE_SAFETENSORS_CONVERSION", "1")

MODELE_VISION = os.getenv("MODELE_VISION", "openai/clip-vit-base-patch32")
MODELE_SENTIMENT = os.getenv("MODELE_SENTIMENT", "cardiffnlp/twitter-xlm-roberta-base-sentiment")

# Probabilité minimale du meilleur monument pour le reconnaître (calibrée avec evaluation/).
SEUIL_VISION = float(os.getenv("SEUIL_VISION", "0.6"))

# Pondération par la distance (candidats envoyés avec distanceMetres) : chaque monument perd
# POIDS_PROXIMITE × (proximité du plus proche − sa proximité) sur son logit, avec proximité = 1 − min(d / PORTEE, 1).
# Le plus proche ne gagne rien sur les classes négatives : la distance départage les monuments sans rendre une photo
# quelconque plus « monument ». 0 désactive la pondération. Réglé sur le jeu de réglage d'evaluation/.
POIDS_PROXIMITE = float(os.getenv("POIDS_PROXIMITE", "0"))
PORTEE_PROXIMITE_M = float(os.getenv("PORTEE_PROXIMITE_M", "1000"))

# Classes négatives, comparées à la photo en même temps que les monuments candidats. Si l'une d'elles est plus
# probable que le meilleur monument, la réponse est « aucun monument » (codeMonument null).
# À garder étroites, pour ne pas rejeter de vraies photos :
# - personne : seulement un portrait sans bâtiment, car les touristes font des selfies devant les monuments ;
# - intérieur : seulement une pièce moderne, car médersas et palais se photographient aussi de l'intérieur ;
# - paysage : seulement montagnes ou désert, car des monuments se photographient de loin, en bord de mer ou en ville.
# Après toute modification : pytest -m modeles, puis evaluation/evaluer_reconnaissance.py.
CLASSES_NEGATIVES = [
    "a photo of an ordinary street or building",
    "a close-up portrait of a person with no building visible",
    "a photo of an ordinary modern room such as an office, bedroom or classroom",
    "a photo of food",
    "a photo of a natural landscape with mountains or desert",
    "a screenshot",
    "a blank image",
]

# Photo : 5 Mo au plus (ENF-09).
TAILLE_MAX_IMAGE = 5 * 1024 * 1024
# Une petite image très compressée peut occuper des centaines de Mo une fois décodée.
PIXELS_MAX_IMAGE = 50_000_000
