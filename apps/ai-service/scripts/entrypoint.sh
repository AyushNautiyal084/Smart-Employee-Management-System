#!/usr/bin/env bash
# Docker ENTRYPOINT — ensure models are present (idempotent no-op if cached),
# then exec the CMD (default: uvicorn).

set -euo pipefail

echo "[entrypoint] checking models …"
python /app/scripts/download_models.py --root "${MODELS_DIR:-/app/models}" || {
    echo "[entrypoint] model download failed — starting in degraded mode" >&2
}

echo "[entrypoint] launching: $*"
exec "$@"
