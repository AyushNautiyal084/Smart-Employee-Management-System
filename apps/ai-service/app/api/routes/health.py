"""Health and readiness probes (outside /api/v1, unauthenticated)."""

from __future__ import annotations

from fastapi import APIRouter, Request
from fastapi.responses import JSONResponse

router = APIRouter(tags=["health"])


@router.get("/health/live")
async def health_live() -> dict:
    return {"status": "ok"}


@router.get("/health/ready")
async def health_ready(request: Request) -> JSONResponse:
    engine_ready = getattr(request.app.state, "engine", None)
    engine_ok = engine_ready is not None and engine_ready.is_ready()
    checks = {
        "engine": engine_ok,
        "repository": getattr(request.app.state, "repository", None) is not None,
    }
    if not all(checks.values()):
        return JSONResponse(status_code=503, content={"status": "degraded", "checks": checks})
    return JSONResponse(status_code=200, content={"status": "ok", "checks": checks})
