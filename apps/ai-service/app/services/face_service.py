"""Orchestration: registration, detection, embedding, matching, verification."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any

import numpy as np

from app.config import Settings
from app.models.face import Face
from app.services.engine import FaceEngine
from app.services.liveness import FrameSample, LivenessResult, SpoofDetector
from app.services.repository import FaceRecord, FaceRepository, SearchResult
from app.utils.errors import (
    FaceNotRegisteredError,
    IdentityNotMatchedError,
    MultipleFacesError,
    NoFaceFoundError,
)
from app.utils.images import align_face


@dataclass(frozen=True)
class MatchResult:
    matched: bool
    threshold: float
    top: SearchResult | None
    candidates: list[SearchResult]


@dataclass(frozen=True)
class VerifyResult:
    verified: bool
    person_id: str
    score: float
    threshold: float
    liveness: LivenessResult | None
    candidates: list[SearchResult]


class FaceService:
    def __init__(
        self,
        engine: FaceEngine,
        repository: FaceRepository,
        spoof_detector: SpoofDetector,
        settings: Settings,
    ) -> None:
        self._engine = engine
        self._repository = repository
        self._spoof_detector = spoof_detector
        self._settings = settings

    @property
    def repository(self) -> FaceRepository:
        return self._repository

    # ---- helpers -------------------------------------------------------------

    def _require_single_face(self, image: np.ndarray) -> Face:
        faces = self._engine.analyze(image)
        if not faces:
            raise NoFaceFoundError()
        if len(faces) > 1:
            raise MultipleFacesError(f"Expected 1 face, found {len(faces)}")
        return faces[0]

    # ---- public API ----------------------------------------------------------

    def is_enrolled(self, person_id: str) -> bool:
        return self._repository.get(person_id) is not None

    def register(
        self,
        person_id: str,
        image: np.ndarray,
        metadata: dict[str, Any] | None = None,
    ) -> FaceRecord:
        face = self._require_single_face(image)
        return self._repository.upsert(person_id, face.embedding, metadata)

    def detect(self, image: np.ndarray) -> list[Face]:
        return self._engine.analyze(image)

    def embed(self, image: np.ndarray) -> tuple[np.ndarray, float]:
        face = self._require_single_face(image)
        return face.embedding, face.det_score

    def align(self, image: np.ndarray) -> np.ndarray:
        face = self._require_single_face(image)
        return align_face(image, face.kps)

    def match(
        self,
        image: np.ndarray,
        threshold: float | None = None,
        top_k: int | None = None,
    ) -> MatchResult:
        face = self._require_single_face(image)
        t = self._settings.match_threshold if threshold is None else threshold
        k = self._settings.max_candidates if top_k is None else top_k
        if self._repository.count() == 0:
            raise FaceNotRegisteredError("No faces enrolled in the gallery")
        candidates = self._repository.search(face.embedding, t, k)
        top = candidates[0] if candidates else None
        return MatchResult(matched=top is not None, threshold=t, top=top, candidates=candidates)

    def verify_attendance(
        self,
        frames: list[np.ndarray],
        *,
        expected_person_id: str | None = None,
        require_liveness: bool | None = None,
    ) -> VerifyResult:
        samples: list[FrameSample] = []
        ref_face: Face | None = None

        for i, frame in enumerate(frames):
            faces = self._engine.analyze(frame)
            if len(faces) > 1:
                raise MultipleFacesError(f"frame_{i}")
            face = faces[0] if faces else None
            samples.append(FrameSample(frame, face))
            if face is not None and (ref_face is None or face.det_score > ref_face.det_score):
                ref_face = face

        if ref_face is None:
            raise NoFaceFoundError()

        want = self._settings.liveness_enabled if require_liveness is None else require_liveness
        liveness: LivenessResult | None = None
        if want:
            liveness = self._spoof_detector.assess(samples)
            if not liveness.passed:
                from app.utils.errors import SpoofDetectedError  # avoid top-level

                raise SpoofDetectedError(
                    "Anti-spoof liveness check failed",
                    details={"reasons": liveness.reasons},
                )

        if self._repository.count() == 0:
            raise FaceNotRegisteredError()

        candidates = self._repository.search(
            ref_face.embedding,
            self._settings.match_threshold,
            self._settings.max_candidates,
        )
        top = candidates[0] if candidates else None

        if expected_person_id is not None:
            if (
                top is None
                or top.person_id != expected_person_id
                or top.score < self._settings.match_threshold
            ):
                raise IdentityNotMatchedError(f"Face did not match {expected_person_id}")
            person_id, score = expected_person_id, top.score
        elif top is None:
            raise FaceNotRegisteredError("No matching face in the gallery")
        else:
            person_id, score = top.person_id, top.score

        return VerifyResult(
            verified=True,
            person_id=person_id,
            score=score,
            threshold=self._settings.match_threshold,
            liveness=liveness,
            candidates=candidates,
        )
