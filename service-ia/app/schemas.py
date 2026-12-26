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


class Leurre(BaseModel):
    """Monument connu mais absent de la base (config.MONUMENTS_LEURRES)."""

    nom: str = Field(min_length=1, max_length=150)
    ville: str = Field(min_length=1, max_length=100)


class ReponseReconnaissance(BaseModel):
    """codeMonument null : aucun monument reconnu (leurre ou classe négative gagnante, ou score sous le seuil).
    scoreConfiance : probabilité du meilleur monument candidat.
    monumentProche : nom du leurre qui l'emporte (« ressemble à ..., absent de notre base »), sinon null."""

    codeMonument: str | None
    scoreConfiance: float = Field(ge=0, le=1)
    monumentProche: str | None = None


class RequeteSentiment(BaseModel):
    texte: str = Field(min_length=1, max_length=5000)


class ReponseSentiment(BaseModel):
    sentiment: Sentiment
    score: float = Field(ge=0, le=1)


class Sante(BaseModel):
    status: Literal["ok"]
