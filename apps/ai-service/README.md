# SEMS AI Face-Recognition Microservice

Enterprise face-recognition service for the Smart Employee Management System
(SEMS), built with FastAPI, InsightFace, OpenCV, and ONNX Runtime (CPU).

## Features

| Capability | Description |
|---|---|
| **Registration** | Enroll a face for a `person_id`; upsert on re-register. |
| **Detection** | Bounding box, 5-landmark keypoints, and detection confidence. |
| **Alignment** | 112 × 112 ArcFace-template warp via similarity transform. |
| **Embedding** | 512-d L2-normalized InsightFace (buffalo_l / w600k_r50) vector. |
| **Matching** | Ranked cosine-similarity search across all enrolled faces. |
| **Attendance verification** | Liveness gate + identity match, accepting 1-16 frames. |
| **Anti-spoof (blink liveness)** | Eye-Aspect-Ratio heuristic over a frame sequence. Static photos / screen replays are rejected. |
| **API docs** | Interactive Swagger UI at `/docs`, ReDoc at `/redoc`. |
| **Docker** | Multi-stage CPU image with non-root user and health check. |
| **Unit tests** | Full offline test suite (FakeFaceEngine — zero model downloads). |

## Quick start (local)

```bash
cd apps/ai-service

python -m venv venv
# Windows:  venv\Scripts\activate
# Linux:    source venv/bin/activate

# IMPORTANT: insightface MUST be installed with --no-deps first.
pip install --no-deps insightface==1.0.1
pip install -r requirements.txt

# Run with the fake engine (no models needed)
EMBED_ENGINE=fake uvicorn app.main:app --reload --port 8000
```

Open **http://localhost:8000/docs** to explore the API.

## Quick start (Docker)

```bash
cd apps/ai-service
docker build -t sems/ai-service .
docker run -p 8000:8000 sems/ai-service
```

Or via the monorepo `docker-compose up ai-service` (the compose file in the
repo root already wires the `ai_models` volume and `ai_models:/app/models`).

## Configuration

All settings are read from environment variables (or a `.env` file in the
working directory). See [`.env.example`](.env.example) for the full list.

Key variables:

| Variable | Default | Description |
|---|---|---|
| `EMBED_ENGINE` | `insightface` | `insightface` for the real model, `fake` for testing. |
| `MODELS_DIR` | `/app/models` | Directory where buffalo_l ONNX files live. |
| `MATCH_THRESHOLD` | `0.5` | Cosine-similarity threshold for a positive match. |
| `LIVENESS_ENABLED` | `true` | Gate attendance verification on blink liveness. |
| `LIVENESS_MIN_FRAMES` | `3` | Minimum frames for blink detection (fewer → `undetermined`). |
| `API_KEYS` | *(empty)* | Comma-separated list enabling `X-API-Key` auth. Empty = no auth. |
| `STORAGE_PATH` | `data/faces.json` | JSON file for enrolled face embeddings. |

## InsightFace install gotcha

InsightFace 1.0.1 hard-pins `opencv-python` (non-headless) in its metadata and
may try to pull `onnxruntime-gpu`. To avoid conflicts:

```bash
pip install --no-deps insightface==1.0.1   # install first, no deps
pip install -r requirements.txt             # install everything else explicitly
```

This order must be followed in the Dockerfile, CI, and any local install.

## Running tests

```bash
pip install -r requirements-dev.txt
pytest --cov=app
```

Tests use a deterministic `FakeFaceEngine` — **no model downloads required**.
Coverage target: ≥ 80 %.

## Fallback versions

If insightface 1.0.1 proves unstable in your environment, the historically
tested fallback is:

```
insightface==0.7.3
numpy==1.26.4
onnxruntime==1.17.3
```

This combination is **not** the default and requires downgrading numpy.

## License

Copyright © 2026 THDC India Limited. All rights reserved.
