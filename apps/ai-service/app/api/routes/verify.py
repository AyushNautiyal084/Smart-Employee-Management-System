"""Attendance verification: liveness gate + identity match."""

from __future__ import annotations

import numpy as np
from fastapi import APIRouter, Depends, File, Form, Request, UploadFile

from app.api.deps import get_face_service, get_settings
from app.config import Settings
from app.models.schemas import (
    LivenessDto,
    MatchCandidateDto,
    VerifyResponse,
)
from app.services.face_service import FaceService
from app.utils.errors import InvalidImageError
from app.utils.images import decode_image_bytes

router = APIRouter(prefix="/attendance")


@router.post("/verify", response_model=VerifyResponse, tags=["attendance"])
async def verify_attendance(
    request: Request,
    frames: list[UploadFile] = File(..., description="Sequence of frame images (1-16)"),
    expected_person_id: str | None = Form(default=None),
    require_liveness: bool | None = Form(default=None),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> VerifyResponse:
    if not frames:
        raise InvalidImageError("At least one frame is required")
    if len(frames) > settings.max_frames:
        raise InvalidImageError(f"Frame count exceeds limit of {settings.max_frames}")

    decoded: list[np.ndarray] = []
    for f in frames:
        decoded.append(decode_image_bytes(f.file.read(), max_bytes=settings.max_image_bytes))

    result = service.verify_attendance(
        decoded,
        expected_person_id=expected_person_id,
        require_liveness=require_liveness,
    )

    liveness_dto = (
        LivenessDto(
            passed=result.liveness.passed,
            verdict=result.liveness.verdict,
            blinks_detected=result.liveness.blinks_detected,
            frames_analyzed=result.liveness.frames_analyzed,
            reasons=result.liveness.reasons,
        )
        if result.liveness
        else None
    )

    return VerifyResponse(
        verified=result.verified,
        person_id=result.person_id,
        match_score=result.score,
        threshold=result.threshold,
        liveness=liveness_dto,
        candidates=[
            MatchCandidateDto(person_id=c.person_id, score=c.score) for c in result.candidates
        ],
    )
