"""FastAPI dependency-injection getters."""

from __future__ import annotations

import hmac

from fastapi import Request

from app.config import Settings
from app.services.face_service import FaceService
from app.utils.errors import AuthenticationError


def get_settings(request: Request) -> Settings:
    return request.app.state.settings


def get_face_service(request: Request) -> FaceService:
    return request.app.state.face_service


def require_api_key(request: Request) -> None:
    """Validates ``X-API-Key`` header (configurable) against ``Settings.api_keys``.

    When ``api_keys`` is empty the check is entirely skipped, so health endpoints
    remain unauthenticated.
    """
    settings: Settings = request.app.state.settings
    if not settings.api_keys:
        return
    key = request.headers.get(settings.api_key_header)
    if not key:
        raise AuthenticationError("Missing API key")
    if not any(hmac.compare_digest(key, candidate) for candidate in settings.api_keys):
        raise AuthenticationError("Invalid API key")
