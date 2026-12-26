"""API FastAPI du service IA : POST /recognize, POST /sentiment, GET /health.

Les modèles sont chargés une seule fois au démarrage (lifespan), jamais par requête.
"""

import io
import json
import logging
from contextlib import asynccontextmanager
from typing import Annotated

from fastapi import FastAPI, File, Form, HTTPException, Query, Request, UploadFile
from PIL import Image, ImageOps, UnidentifiedImageError
from pydantic import TypeAdapter, ValidationError

from app import config
from app.schemas import Candidat, Leurre, ReponseReconnaissance, ReponseSentiment, RequeteSentiment, Sante
from app.sentiment import AnalyseurSentiment
from app.vision import ReconnaisseurMonuments

LOG = logging.getLogger("service-ia")
_CANDIDATS = TypeAdapter(list[Candidat])
MAX_CANDIDATS = 50


def creer_app(vision=None, sentiment=None) -> FastAPI:
    """vision et sentiment : modèles déjà prêts (tests) ; absents, ils sont chargés au démarrage."""

    @asynccontextmanager
    async def cycle_de_vie(app: FastAPI):
        if vision is None or sentiment is None:
            LOG.info("Chargement des modèles (%s, %s)...", config.MODELE_VISION, config.MODELE_SENTIMENT)
        app.state.vision = vision or ReconnaisseurMonuments.charger(
            config.MODELE_VISION, config.SEUIL_VISION, config.CLASSES_NEGATIVES,
            leurres=[Leurre(**l) for l in config.MONUMENTS_LEURRES], marge_leurres=config.MARGE_LEURRES,
            poids_proximite=config.POIDS_PROXIMITE, portee_proximite_m=config.PORTEE_PROXIMITE_M)
        app.state.sentiment = sentiment or AnalyseurSentiment.charger(config.MODELE_SENTIMENT)
        LOG.info("Modèles prêts (seuil vision %.2f, poids proximité %.2f)", app.state.vision.seuil,
                 getattr(app.state.vision, "poids_proximite", 0.0))
        yield

    app = FastAPI(title="service-ia", version="1.0.0", lifespan=cycle_de_vie)

    @app.get("/health", response_model=Sante)
    def sante() -> Sante:
        return Sante(status="ok")

    # monumentProche est absent du JSON quand aucun leurre ne gagne : la réponse reste celle des versions précédentes.
    @app.post("/recognize", response_model=ReponseReconnaissance, response_model_exclude_unset=True)
    def reconnaitre(
        request: Request,
        image: Annotated[UploadFile, File(description="Photo JPEG/PNG/WebP, 5 Mo au plus")],
        candidats: Annotated[str, Form(description='JSON [{"code","nom","ville","distanceMetres"?}]')],
        seuil: Annotated[float | None, Query(ge=0, le=1, description="Évaluation seulement : remplace SEUIL_VISION")] = None,
    ) -> ReponseReconnaissance:
        liste = _lire_candidats(candidats)
        photo = _lire_image(image)
        decision = request.app.state.vision.reconnaitre(photo, liste, seuil)
        leurre = {"monumentProche": decision.monument_proche} if decision.monument_proche else {}
        return ReponseReconnaissance(codeMonument=decision.code_monument,
                                     scoreConfiance=round(decision.score_confiance, 4), **leurre)

    @app.post("/sentiment", response_model=ReponseSentiment)
    def sentiment_texte(request: Request, requete: RequeteSentiment) -> ReponseSentiment:
        texte = requete.texte.strip()
        if not texte:
            raise HTTPException(400, "Le texte est vide.")
        resultat = request.app.state.sentiment.analyser(texte)
        return ReponseSentiment(sentiment=resultat.sentiment, score=round(resultat.score, 4))

    return app


def _lire_candidats(brut: str) -> list[Candidat]:
    try:
        liste = _CANDIDATS.validate_python(json.loads(brut))
    except (json.JSONDecodeError, ValidationError):
        raise HTTPException(400, 'Candidats invalides : JSON attendu [{"code","nom","ville"}].') from None
    if not liste:
        raise HTTPException(400, "Au moins un monument candidat est requis.")
    if len(liste) > MAX_CANDIDATS:
        raise HTTPException(400, f"Au plus {MAX_CANDIDATS} candidats.")
    return liste


def _lire_image(fichier: UploadFile) -> Image.Image:
    contenu = fichier.file.read(config.TAILLE_MAX_IMAGE + 1)
    if len(contenu) > config.TAILLE_MAX_IMAGE:
        raise HTTPException(400, "Image trop volumineuse (5 Mo au plus).")
    if not contenu:
        raise HTTPException(400, "Image vide.")
    try:
        with Image.open(io.BytesIO(contenu)) as verification:
            # Dimensions lues dans l'en-tête, avant tout décodage
            if verification.width * verification.height > config.PIXELS_MAX_IMAGE:
                raise HTTPException(400, "Image trop grande (50 mégapixels au plus).")
            verification.verify()
        # Photos de téléphone : l'orientation est dans les métadonnées EXIF, pas dans les pixels.
        return ImageOps.exif_transpose(Image.open(io.BytesIO(contenu))).convert("RGB")
    except (UnidentifiedImageError, OSError, SyntaxError, ValueError, Image.DecompressionBombError):
        raise HTTPException(400, "Le fichier envoyé n'est pas une image lisible.") from None


logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s : %(message)s")
app = creer_app()
