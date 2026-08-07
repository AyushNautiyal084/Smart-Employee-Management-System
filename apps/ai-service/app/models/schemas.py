"""Pydantic request/response DTOs for the HTTP API."""

from __future__ import annotations

from datetime import datetime
from typing import Any

from pydantic import BaseModel


class BboxDto(BaseModel):
    x1: float
    y1: float
    x2: float
    y2: float


class DetectedFaceDto(BaseModel):
    bbox: BboxDto
    landmarks: list[list[float]]
    confidence: float
    embedding: list[float] | None = None


class DetectResponse(BaseModel):
    faces: list[DetectedFaceDto]
    image_width: int
    image_height: int


class EmbedResponse(BaseModel):
    embedding: list[float]
    dim: int
    det_score: float


class RegisterResponse(BaseModel):
    person_id: str
    created: bool
    embedding_dim: int
    created_at: datetime
    updated_at: datetime


class FaceRecordDto(BaseModel):
    person_id: str
    created_at: datetime
    updated_at: datetime
    metadata: dict[str, Any] | None = None
    embedding: list[float] | None = None


class FaceListResponse(BaseModel):
    total: int
    limit: int
    offset: int
    items: list[FaceRecordDto]


class MatchCandidateDto(BaseModel):
    person_id: str
    score: float


class MatchResponse(BaseModel):
    matched: bool
    threshold: float
    top_candidate: MatchCandidateDto | None
    candidates: list[MatchCandidateDto]


class LivenessDto(BaseModel):
    passed: bool
    verdict: str
    blinks_detected: int
    frames_analyzed: int
    reasons: list[str]


class VerifyResponse(BaseModel):
    verified: bool
    person_id: str
    match_score: float
    threshold: float
    liveness: LivenessDto | None
    candidates: list[MatchCandidateDto]
