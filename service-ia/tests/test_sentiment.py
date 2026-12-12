"""Conversion des labels et choix de la classe, sans le vrai modèle."""

from types import SimpleNamespace

import pytest
import torch

from app.sentiment import AnalyseurSentiment, convertir_label


@pytest.mark.parametrize(("label", "attendu"), [
    ("negative", "NEGATIF"), ("Neutral", "NEUTRE"), ("positive", "POSITIF"),
    ("LABEL_0", "NEGATIF"), ("LABEL_1", "NEUTRE"), ("LABEL_2", "POSITIF"),
])
def test_convertir_label(label, attendu):
    assert convertir_label(label) == attendu


def test_label_inconnu_refuse():
    with pytest.raises(ValueError):
        convertir_label("joy")


def test_analyser_prend_la_classe_la_plus_probable_et_tronque():
    options = {}

    def tokenizer(texte, **kwargs):
        options.update(kwargs)
        return {}

    analyseur = AnalyseurSentiment(lambda: SimpleNamespace(logits=torch.tensor([[3.0, 0.0, 1.0]])), tokenizer,
                                   {0: "negative", 1: "neutral", 2: "positive"})
    resultat = analyseur.analyser("Très déçu")

    assert resultat.sentiment == "NEGATIF"
    assert 0.8 < resultat.score < 0.9
    assert options["truncation"] is True and options["max_length"] == 512
