# syntax=docker/dockerfile:1

FROM python:3.11-slim AS builder

ENV PIP_NO_CACHE_DIR=1
ENV PIP_DISABLE_PIP_VERSION_CHECK=1
ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1

RUN apt-get update
RUN apt-get install -y --no-install-recommends build-essential unzip curl ca-certificates
RUN rm -rf /var/lib/apt/lists/*

COPY requirements.txt /build/

RUN pip install --no-deps insightface==1.0.1
RUN pip install -r /build/requirements.txt


FROM python:3.11-slim AS runtime

ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1
ENV MODELS_DIR=/app/models
ENV STORAGE_PATH=/app/data/faces.json
ENV LOG_JSON=true

RUN apt-get update
RUN apt-get install -y --no-install-recommends libglib2.0-0 libgomp1 libxcb1 libgl1 curl
RUN rm -rf /var/lib/apt/lists/*

RUN groupadd --system sems
RUN useradd --system --gid sems --no-create-home sems
RUN mkdir -p /app/models /app/data /app/scripts
RUN chown -R sems:sems /app

COPY --from=builder /usr/local/lib/python3.11/site-packages /usr/local/lib/python3.11/site-packages
COPY --from=builder /usr/local/bin /usr/local/bin

COPY scripts/download_models.py scripts/entrypoint.sh /app/scripts/

RUN chmod +x /app/scripts/entrypoint.sh

RUN python /app/scripts/download_models.py --root /app/models

RUN chown -R sems:sems /app/models

COPY --chown=sems:sems app /app/app

WORKDIR /app

USER sems

EXPOSE 8000

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health/live', timeout=3)" || exit 1

ENTRYPOINT ["/app/scripts/entrypoint.sh"]

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--workers", "1"]

