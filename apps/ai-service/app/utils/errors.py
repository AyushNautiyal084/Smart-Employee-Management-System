"""Domain error hierarchy + the JSON error envelope returned by the API.

Every service error carries an HTTP ``status_code`` and a stable machine-readable
``code`` so clients can branch without string-matching messages.
"""

from __future__ import annotations

from typing import Any

from pydantic import BaseModel, Field


class AppError(Exception):
    """Base class for all expected service errors."""

    status_code: int = 500
    code: str = "INTERNAL_ERROR"

    def __init__(self, message: str | None = None, *, details: dict[str, Any] | None = None):
        self.message = message or self.__doc__ or self.code
        self.details = details
        super().__init__(self.message)


class InvalidImageError(AppError):
    """The uploaded bytes are empty, oversized, or not a decodable image."""

    status_code = 400
    code = "INVALID_IMAGE"


class AuthenticationError(AppError):
    """A valid API key is required to access this resource."""

    status_code = 401
    code = "UNAUTHENTICATED"


class FaceNotFoundError(AppError):
    """No enrollment exists for the requested person_id."""

    status_code = 404
    code = "FACE_NOT_FOUND"


class FaceNotRegisteredError(AppError):
    """The gallery is empty or contains no enrollment near the probe."""

    status_code = 404
    code = "FACE_NOT_REGISTERED"


class NoFaceFoundError(AppError):
    """No face was detected in the image."""

    status_code = 422
    code = "NO_FACE_FOUND"


class MultipleFacesError(AppError):
    """More than one face was detected where exactly one is required."""

    status_code = 422
    code = "MULTIPLE_FACES_FOUND"


class SpoofDetectedError(AppError):
    """The anti-spoof liveness check rejected the frame sequence."""

    status_code = 422
    code = "LIVENESS_FAILED"


class IdentityNotMatchedError(AppError):
    """The probe did not match the expected enrolled person."""

    status_code = 422
    code = "IDENTITY_NOT_MATCHED"


class ErrorEnvelope(BaseModel):
    """Uniform error body attached to every non-2xx response."""

    code: str
    message: str
    status: int
    request_id: str = Field(default="-")
    details: dict[str, Any] | None = None
