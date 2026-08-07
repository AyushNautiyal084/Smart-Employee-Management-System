"""Aggregates the versioned API router (auth-protected ``/api/v1/*``)."""

from __future__ import annotations

from fastapi import APIRouter, Depends

from app.api.deps import require_api_key
from app.api.routes import faces, verify

API_PREFIX = "/api/v1"


def build_api_router() -> APIRouter:
    router = APIRouter(
        prefix=API_PREFIX,
        dependencies=[Depends(require_api_key)],
        tags=["faces"],
    )
    router.include_router(faces.router)
    router.include_router(verify.router, tags=["attendance"])
    return router
