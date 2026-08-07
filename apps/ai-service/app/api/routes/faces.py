"""Face management endpoints: register, detect, align, embed, match, CRUD."""

from __future__ import annotations

import json
from typing import Any

import numpy as np
from fastapi import APIRouter, Depends, File, Form, Query, Request, Response, UploadFile
from fastapi.responses import Response as StarletteResponse

from app.api.deps import get_face_service, get_settings
from app.config import Settings
from app.models.schemas import (
    BboxDto,
    DetectedFaceDto,
    DetectResponse,
    EmbedResponse,
    FaceListResponse,
    FaceRecordDto,
    MatchCandidateDto,
    MatchResponse,
    RegisterResponse,
)
from app.services.face_service import FaceService
from app.utils.errors import InvalidImageError
from app.utils.images import decode_image_bytes, encode_png

router = APIRouter(prefix="/faces")


def _decode(upload: UploadFile, settings: Settings) -> np.ndarray:
    data = upload.file.read()
    return decode_image_bytes(data, max_bytes=settings.max_image_bytes)


@router.post("/detect", response_model=DetectResponse, tags=["faces"])
async def detect(
    request: Request,
    image: UploadFile = File(...),
    include_embedding: bool = Form(default=False),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> DetectResponse:
    img = _decode(image, settings)
    faces = service.detect(img)
    return DetectResponse(
        faces=[
            DetectedFaceDto(
                bbox=BboxDto(
                    x1=float(f.bbox[0]),
                    y1=float(f.bbox[1]),
                    x2=float(f.bbox[2]),
                    y2=float(f.bbox[3]),
                ),
                landmarks=[p.tolist() for p in f.kps],
                confidence=f.det_score,
                embedding=f.embedding.tolist() if include_embedding else None,
            )
            for f in faces
        ],
        image_width=img.shape[1],
        image_height=img.shape[0],
    )


@router.post("/align", tags=["faces"])
async def align(
    request: Request,
    image: UploadFile = File(...),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> Response:
    img = _decode(image, settings)
    aligned = service.align(img)
    return StarletteResponse(
        content=encode_png(aligned),
        media_type="image/png",
        headers={"X-Face-Align": "112x112"},
    )


@router.post("/embed", response_model=EmbedResponse, tags=["faces"])
async def embed(
    request: Request,
    image: UploadFile = File(...),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> EmbedResponse:
    emb, score = service.embed(_decode(image, settings))
    return EmbedResponse(embedding=emb.tolist(), dim=emb.shape[0], det_score=score)


@router.post("/match", response_model=MatchResponse, tags=["faces"])
async def match(
    request: Request,
    image: UploadFile = File(...),
    threshold: float | None = Form(default=None),
    top_k: int | None = Form(default=None),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> MatchResponse:
    result = service.match(_decode(image, settings), threshold=threshold, top_k=top_k)
    return MatchResponse(
        matched=result.matched,
        threshold=result.threshold,
        top_candidate=(
            MatchCandidateDto(person_id=result.top.person_id, score=result.top.score)
            if result.top
            else None
        ),
        candidates=[
            MatchCandidateDto(person_id=c.person_id, score=c.score) for c in result.candidates
        ],
    )


@router.post("/register", response_model=RegisterResponse, tags=["faces"])
async def register(
    request: Request,
    response: Response,
    person_id: str = Form(...),
    image: UploadFile = File(...),
    metadata: str | None = Form(default=None),
    service: FaceService = Depends(get_face_service),
    settings: Settings = Depends(get_settings),
) -> RegisterResponse:
    created = not service.is_enrolled(person_id)
    meta: dict[str, Any] | None = None
    if metadata:
        try:
            meta = json.loads(metadata)
        except json.JSONDecodeError as exc:
            raise InvalidImageError("metadata must be valid JSON") from exc
    record = service.register(person_id, _decode(image, settings), meta)
    response.status_code = 201 if created else 200
    return RegisterResponse(
        person_id=record.person_id,
        created=created,
        embedding_dim=record.embedding.shape[0],
        created_at=record.created_at,
        updated_at=record.updated_at,
    )


@router.get("/{person_id}", response_model=FaceRecordDto, tags=["faces"])
async def get_face(
    request: Request,
    person_id: str,
    include_embedding: bool = Query(default=False),
    service: FaceService = Depends(get_face_service),
) -> FaceRecordDto:
    rec = await _require_record(service, person_id)
    return FaceRecordDto(
        person_id=rec.person_id,
        created_at=rec.created_at,
        updated_at=rec.updated_at,
        metadata=rec.metadata,
        embedding=rec.embedding.tolist() if include_embedding else None,
    )


@router.delete("/{person_id}", tags=["faces"])
async def delete_face(
    request: Request,
    person_id: str,
    service: FaceService = Depends(get_face_service),
) -> dict:
    removed = service.repository.delete(person_id)
    if not removed:
        from app.utils.errors import FaceNotFoundError

        raise FaceNotFoundError(f"Person {person_id} not found")
    return {"deleted": True, "person_id": person_id}


@router.get("", response_model=FaceListResponse, tags=["faces"])
async def list_faces(
    request: Request,
    limit: int = Query(default=100, ge=1, le=500),
    offset: int = Query(default=0, ge=0),
    include_embedding: bool = Query(default=False),
    service: FaceService = Depends(get_face_service),
) -> FaceListResponse:
    total = service.repository.count()
    records = service.repository.list(limit=limit, offset=offset)
    return FaceListResponse(
        total=total,
        limit=limit,
        offset=offset,
        items=[
            FaceRecordDto(
                person_id=r.person_id,
                created_at=r.created_at,
                updated_at=r.updated_at,
                metadata=r.metadata,
                embedding=r.embedding.tolist() if include_embedding else None,
            )
            for r in records
        ],
    )


async def _require_record(service: FaceService, person_id: str):
    rec = service.repository.get(person_id)
    if rec is None:
        from app.utils.errors import FaceNotFoundError

        raise FaceNotFoundError(f"Person {person_id} not found")
    return rec
