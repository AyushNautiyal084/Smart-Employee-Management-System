# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Stage 1 — builder: install all Python dependencies into site-packages.
# InsightFace is installed with --no-deps to avoid the opencv-python /
# onnxruntime-gpu conflicts; everything else is pinned in requirements.txt.
# ---------------------------------------------------------------------------
FROM python:3.11-slim AS builder

ENV PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

RUN apt-get update && apt-get install -y --no-install-recommends \
        build-essential unzip curl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

COPY requirements.txt /build/
RUN pip install --no-deps insightface==1.0.1 \
    && pip install --no-deps -r /build/requirements.txt

# ---------------------------------------------------------------------------
# Stage 2 — runtime: lightweight image with the pre-built wheels and a
# non-root user.  Models are downloaded at build time so the image is fully
# self-contained.
# ---------------------------------------------------------------------------
FROM python:3.11-slim AS runtime

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    MODELS_DIR=/app/models \
    STORAGE_PATH=/app/data/faces.json \
    LOG_JSON=true

RUN apt-get update && apt-get install -y --no-install-recommends \
        libglib2.0-0 libgomp1 curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system sems \
    && useradd --system --gid sems --no-create-home sems \
    && mkdir -p /app/models /app/data /app/scripts \
    && chown -R sems:sems /app

COPY --from=builder /usr/local/lib/python3.11/site-packages /usr/local/lib/python3.11/site-packages
COPY --from=builder /usr/local/bin /usr/local/bin

COPY scripts/download_models.py scripts/entrypoint.sh /app/scripts/

# Pre-download the buffalo_l model pack (~326 MB) at build time.
# Requires outbound HTTPS at build; re-run at container start is idempotent.
RUN python /app/scripts/download_models.py --root /app/models \
    && du -sh /app/models

COPY --chown=sems:sems app /app/app
WORKDIR /app
USER sems

EXPOSE 8000

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 \
    CMD python -c "import urllib.request,sys; urllib.request.urlopen('http://127.0.0.1:8000/health/live',timeout=3); sys.exit(0)" || exit 1

ENTRYPOINT ["/app/scripts/entrypoint.sh"]
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--workers", "1"]
