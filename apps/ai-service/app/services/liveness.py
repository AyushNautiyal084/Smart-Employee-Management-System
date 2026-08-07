"""Anti-spoof liveness via eye-aspect-ratio (EAR) blink analysis.

EAR is computed from the InsightFace 106-point landmark model. The six contour
points per eye are ordered [outer corner, upper, upper, inner corner, lower,
lower]; EAR = (|p1-p5| + |p2-p4|) / (2 * |p0-p3|).

A blink is a transition open -> closed (EAR below threshold) -> open (above the
recovery level, with hysteresis). A static photo - open or closed - yields zero
blinks and is rejected. Fewer than ``min_frames`` degrades to
``verdict="undetermined"`` (identity is still verified).
"""

from __future__ import annotations

from collections.abc import Sequence
from dataclasses import dataclass, field
from typing import Protocol

import numpy as np

from app.models.face import Face
from app.utils.images import laplacian_variance

# Index of the six per-eye contour points in InsightFace's 106-point output.
LEFT_EYE_106 = (33, 34, 35, 36, 37, 38)
RIGHT_EYE_106 = (87, 88, 89, 90, 91, 92)


@dataclass(frozen=True)
class LivenessResult:
    passed: bool
    verdict: str  # "live" | "spoof" | "undetermined"
    blinks_detected: int
    frames_analyzed: int
    reasons: list[str] = field(default_factory=list)


@dataclass
class FrameSample:
    image: np.ndarray
    face: Face | None


class SpoofDetector(Protocol):
    def assess(self, samples: Sequence[FrameSample]) -> LivenessResult: ...


def eye_aspect_ratio(eye_pts: np.ndarray) -> float:
    """EAR for one eye from 6 contour points (see module docstring for order)."""
    a = float(np.linalg.norm(eye_pts[1] - eye_pts[5]))
    b = float(np.linalg.norm(eye_pts[2] - eye_pts[4]))
    c = float(np.linalg.norm(eye_pts[0] - eye_pts[3]))
    return (a + b) / (2.0 * c + 1e-6)


def face_ear(landmark_106: np.ndarray) -> float:
    """Mean EAR across both eyes for one face."""
    left = eye_aspect_ratio(landmark_106[list(LEFT_EYE_106)])
    right = eye_aspect_ratio(landmark_106[list(RIGHT_EYE_106)])
    return (left + right) / 2.0


def count_blinks(
    ears: Sequence[float],
    *,
    ear_threshold: float,
    ear_recovery: float,
    min_closed_frames: int,
) -> int:
    """Count completed blinks from an EAR time series (with hysteresis)."""
    state = "OPEN"
    closed_run = 0
    blinks = 0
    for ear in ears:
        if ear < ear_threshold:
            if state == "OPEN":
                state = "CLOSED"
                closed_run = 1
            else:
                closed_run += 1
        elif ear > ear_recovery and state == "CLOSED":
            state = "OPEN"
            if closed_run >= min_closed_frames:
                blinks += 1
            closed_run = 0
        # else: hysteresis band - hold state.
    return blinks


class BlinkLivenessDetector:
    """Static per-frame sanity checks + blink detection across the sequence."""

    def __init__(
        self,
        *,
        min_frames: int = 3,
        ear_threshold: float = 0.23,
        ear_recovery: float = 0.26,
        min_closed_frames: int = 1,
        min_eye_distance: float = 8.0,
        min_blur_variance: float = 100.0,
        min_face_size: int = 40,
        det_threshold: float = 0.5,
        blur_check: bool = True,
        face_size_check: bool = True,
    ) -> None:
        self._min_frames = min_frames
        self._ear_threshold = ear_threshold
        self._ear_recovery = ear_recovery
        self._min_closed_frames = min_closed_frames
        self._min_eye_distance = min_eye_distance
        self._min_blur_variance = min_blur_variance
        self._min_face_size = min_face_size
        self._det_threshold = det_threshold
        self._blur_check = blur_check
        self._face_size_check = face_size_check

    @classmethod
    def from_settings(cls, settings) -> BlinkLivenessDetector:  # type: ignore[no-untyped-def]
        return cls(
            min_frames=settings.liveness_min_frames,
            ear_threshold=settings.liveness_ear_threshold,
            ear_recovery=settings.liveness_ear_recovery,
            min_closed_frames=settings.liveness_min_closed_frames,
            min_eye_distance=settings.liveness_min_eye_distance,
            min_blur_variance=settings.liveness_min_blur_variance,
            min_face_size=settings.liveness_min_face_size,
            det_threshold=settings.det_threshold,
            blur_check=settings.liveness_blur_check,
            face_size_check=settings.liveness_face_size_check,
        )

    def assess(self, samples: Sequence[FrameSample]) -> LivenessResult:
        reasons: list[str] = []
        ears: list[float] = []
        for i, sample in enumerate(samples):
            face = sample.face
            if face is None:
                reasons.append(f"frame_{i}_no_face")
                continue
            if face.det_score < self._det_threshold:
                reasons.append(f"frame_{i}_low_confidence")
            if self._face_size_check:
                w = face.bbox[2] - face.bbox[0]
                h = face.bbox[3] - face.bbox[1]
                if min(w, h) < self._min_face_size:
                    reasons.append(f"frame_{i}_face_too_small")
            if self._blur_check and laplacian_variance(sample.image) < self._min_blur_variance:
                reasons.append(f"frame_{i}_too_blurry")

            lm = face.landmark_2d_106
            if lm is not None and len(lm) >= 93:
                left_c = float(np.linalg.norm(lm[33] - lm[36]))
                right_c = float(np.linalg.norm(lm[87] - lm[90]))
                if min(left_c, right_c) < self._min_eye_distance:
                    reasons.append(f"frame_{i}_eyes_too_small")
                else:
                    ears.append(face_ear(lm))

        if reasons:
            return LivenessResult(
                passed=False,
                verdict="spoof",
                blinks_detected=0,
                frames_analyzed=len(samples),
                reasons=reasons,
            )

        if len(samples) < self._min_frames:
            return LivenessResult(
                passed=True,
                verdict="undetermined",
                blinks_detected=0,
                frames_analyzed=len(samples),
                reasons=["insufficient_frames_for_blink"],
            )

        if not ears:
            return LivenessResult(
                passed=False,
                verdict="spoof",
                blinks_detected=0,
                frames_analyzed=len(samples),
                reasons=["no_landmarks_for_ear"],
            )

        blinks = count_blinks(
            ears,
            ear_threshold=self._ear_threshold,
            ear_recovery=self._ear_recovery,
            min_closed_frames=self._min_closed_frames,
        )
        if blinks >= 1:
            return LivenessResult(
                passed=True,
                verdict="live",
                blinks_detected=blinks,
                frames_analyzed=len(samples),
                reasons=[],
            )
        return LivenessResult(
            passed=False,
            verdict="spoof",
            blinks_detected=0,
            frames_analyzed=len(samples),
            reasons=["no_blink_detected"],
        )
