FROM python:3.12-slim

# HF_HUB_DISABLE_SYMLINKS : fichiers réels dans le cache, lisibles aussi depuis Windows (dossier partagé)
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    HF_HOME=/app/.cache/huggingface \
    HF_HUB_DISABLE_SYMLINKS=1

RUN useradd --create-home --uid 1000 ia
WORKDIR /app

# PyTorch CPU d'abord, dans sa propre couche : la plus lourde et la plus stable
RUN pip install --no-cache-dir torch==2.15.0 --index-url https://download.pytorch.org/whl/cpu
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Cache des modèles : appartient à l'utilisateur du service (recouvert par le dossier monté, voir docker-compose)
RUN mkdir -p "$HF_HOME" && chown -R ia:ia /app
COPY --chown=ia:ia app ./app

USER ia
EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
