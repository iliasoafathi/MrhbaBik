"""Modèles Pydantic : contrat figé utilisé par le back-end Spring."""

from typing import Literal

from pydantic import BaseModel, Field

Sentiment = Literal["POSITIF", "NEUTRE", "NEGATIF"]


class Candidat(BaseModel):
    """Monument candidat, fourni par le back-end après filtrage GPS."""

    code: str = Field(min_length=1, max_length=50)
    nom: str = Field(min_length=1, max_length=150)
    ville: str = Field(min_length=1, max_length=100)
    # Optionnel : distance entre le visiteur et le monument ; absente quand les candidats viennent d'une ville.
    distanceMetres: int | None = Field(default=None, ge=0)


class ReponseReconnaissance(BaseModel):
    """codeMonument null : aucun monument reconnu (classe négative gagnante ou score sous le seuil).
    scoreConfiance : probabilité du meilleur monument candidat."""

    codeMonument: str | None
    scoreConfiance: float = Field(ge=0, le=1)


class RequeteSentiment(BaseModel):
    texte: str = Field(min_length=1, max_length=5000)


class ReponseSentiment(BaseModel):
    sentiment: Sentiment
    score: float = Field(ge=0, le=1)


class Sante(BaseModel):
    status: Literal["ok"]
