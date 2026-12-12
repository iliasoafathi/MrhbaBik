"""Analyse de sentiment multilingue (XLM-RoBERTa, aucun entraînement)."""

from collections.abc import Mapping
from dataclasses import dataclass
from threading import Lock

import torch

from app.schemas import Sentiment

_LABELS = {"negative": "NEGATIF", "neutral": "NEUTRE", "positive": "POSITIF"}
# Anciennes configurations sans noms de labels (ordre documenté du modèle cardiffnlp)
_LABELS_INDEX = {"label_0": "NEGATIF", "label_1": "NEUTRE", "label_2": "POSITIF"}


def convertir_label(label: str) -> Sentiment:
    cle = label.strip().lower()
    if cle in _LABELS:
        return _LABELS[cle]
    if cle in _LABELS_INDEX:
        return _LABELS_INDEX[cle]
    raise ValueError(f"label de sentiment inconnu : {label}")


@dataclass(frozen=True)
class ResultatSentiment:
    sentiment: Sentiment
    score: float


class AnalyseurSentiment:
    """Modèle chargé une seule fois ; textes tronqués à 512 jetons."""

    def __init__(self, modele, tokenizer, labels: Mapping[int, str]):
        self.modele = modele
        self.tokenizer = tokenizer
        self.labels = {int(i): convertir_label(l) for i, l in labels.items()}
        # Les requêtes arrivent de plusieurs threads ; les tokenizers rapides ne supportent pas les appels simultanés.
        self._verrou = Lock()

    @classmethod
    def charger(cls, nom_modele: str) -> "AnalyseurSentiment":
        from transformers import AutoModelForSequenceClassification, AutoTokenizer

        modele = AutoModelForSequenceClassification.from_pretrained(nom_modele)
        modele.eval()
        return cls(modele, AutoTokenizer.from_pretrained(nom_modele), modele.config.id2label)

    @torch.no_grad()
    def analyser(self, texte: str) -> ResultatSentiment:
        with self._verrou:
            entrees = self.tokenizer(texte, return_tensors="pt", truncation=True, max_length=512)
            probabilites = self.modele(**entrees).logits.softmax(dim=-1)[0]
        indice = int(probabilites.argmax())
        return ResultatSentiment(self.labels[indice], float(probabilites[indice]))
