"""Eye-aspect-ratio math, blink state machine, and BlinkLivenessDetector."""

from __future__ import annotations

import numpy as np
import pytest

from app.models.face import Face
from app.services.liveness import (
    BlinkLivenessDetector,
    FrameSample,
    count_blinks,
    eye_aspect_ratio,
    face_ear,
)

# ---------------------------------------------------------------------------
# EAR math
# ---------------------------------------------------------------------------


def _synthetic_face(openness: float, *, det_score: float = 0.99) -> Face:
    """Build a Face whose 106-point landmarks have EAR ~ 0.05 + 0.30 * openness."""
    c = 14.0
    ear = 0.05 + 0.30 * openness
    lm = np.tile(np.array([112.0, 112.0], dtype=np.float32), (106, 1))
    for cx, start in ((60.0, 33), (164.0, 87)):
        v = c * ear
        lm[start + 0] = (cx - c, 70.0)
        lm[start + 1] = (cx - c * 0.5, 70.0 - v)
        lm[start + 2] = (cx + c * 0.5, 70.0 - v)
        lm[start + 3] = (cx + c, 70.0)
        lm[start + 4] = (cx + c * 0.5, 70.0 + v)
        lm[start + 5] = (cx - c * 0.5, 70.0 + v)
    return Face(
        bbox=np.array([4, 4, 200, 200], dtype=np.float32),
        kps=np.array([[60, 60], [164, 60], [112, 100], [70, 150], [154, 150]], dtype=np.float32),
        det_score=det_score,
        embedding=np.zeros(512, dtype=np.float32),
        landmark_2d_106=lm,
    )


def test_eye_aspect_ratio_open() -> None:
    face = _synthetic_face(1.0)
    ear = eye_aspect_ratio(face.landmark_2d_106[33:39])  # type: ignore[index]
    assert ear == pytest.approx(0.35, abs=0.01)


def test_eye_aspect_ratio_closed() -> None:
    face = _synthetic_face(0.0)
    ear = eye_aspect_ratio(face.landmark_2d_106[33:39])  # type: ignore[index]
    assert ear == pytest.approx(0.05, abs=0.01)


def test_face_ear_mean_of_eyes() -> None:
    face = _synthetic_face(0.5)
    assert face_ear(face.landmark_2d_106) == pytest.approx(0.20, abs=0.02)


# ---------------------------------------------------------------------------
# blink state machine
# ---------------------------------------------------------------------------


def test_count_blinks_one_blink() -> None:
    ears = [0.35, 0.34, 0.05, 0.04, 0.35, 0.36]  # open → closed → open
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 1


def test_count_blinks_two_blinks() -> None:
    ears = [0.35, 0.05, 0.35, 0.05, 0.35]
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 2


def test_count_blinks_no_blink_open() -> None:
    ears = [0.35, 0.34, 0.33, 0.34]
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0


def test_count_blinks_no_blink_closed() -> None:
    ears = [0.05, 0.04, 0.03, 0.04]  # never recovers → no blink
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0


def test_count_blinks_requires_min_closed_frames() -> None:
    ears = [0.35, 0.05, 0.35]  # one frame below threshold
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=3) == 0
    assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 1


# ---------------------------------------------------------------------------
# BlinkLivenessDetector
# ---------------------------------------------------------------------------


def _make_sample(openness: float) -> FrameSample:
    face = _synthetic_face(openness)
    return FrameSample(image=np.zeros((224, 224, 3), dtype=np.uint8), face=face)


def _flat_sample() -> FrameSample:
    return FrameSample(image=np.full((224, 224, 3), 128, dtype=np.uint8), face=None)


class TestBlinkLivenessDetector:
    def test_live_blink(self) -> None:
        det = BlinkLivenessDetector(
            min_frames=3,
            ear_threshold=0.23,
            ear_recovery=0.26,
            min_closed_frames=1,
            blur_check=False,
            face_size_check=False,
            det_threshold=0.5,
        )
        samples = [_make_sample(1.0), _make_sample(0.0), _make_sample(1.0)]
        result = det.assess(samples)
        assert result.passed is True
        assert result.verdict == "live"
        assert result.blinks_detected == 1

    def test_spoof_all_open(self) -> None:
        det = BlinkLivenessDetector(
            min_frames=3,
            ear_threshold=0.23,
            ear_recovery=0.26,
            min_closed_frames=1,
            blur_check=False,
            face_size_check=False,
            det_threshold=0.5,
        )
        samples = [_make_sample(1.0)] * 3
        result = det.assess(samples)
        assert result.passed is False
        assert result.verdict == "spoof"
        assert result.reasons == ["no_blink_detected"]

    def test_undetermined_single_frame(self) -> None:
        det = BlinkLivenessDetector(
            min_frames=3,
            ear_threshold=0.23,
            ear_recovery=0.26,
            min_closed_frames=1,
            blur_check=False,
            face_size_check=False,
            det_threshold=0.5,
        )
        result = det.assess([_make_sample(1.0)])
        assert result.passed is True
        assert result.verdict == "undetermined"

    def test_spoof_no_face(self) -> None:
        det = BlinkLivenessDetector(blur_check=False, face_size_check=False, det_threshold=0.5)
        result = det.assess([_flat_sample(), _flat_sample(), _flat_sample()])
        assert result.passed is False
        assert result.verdict == "spoof"
        assert any("no_face" in r for r in result.reasons)

    def test_spoof_too_blurry(self) -> None:
        det = BlinkLivenessDetector(min_blur_variance=100.0, det_threshold=0.5)
        img = np.full((224, 224, 3), 128, dtype=np.uint8)
        face = _synthetic_face(1.0)
        result = det.assess([FrameSample(img, face)] * 3)
        assert result.passed is False
        assert any("too_blurry" in r for r in result.reasons)

    def test_spoof_low_confidence(self) -> None:
        det = BlinkLivenessDetector(blur_check=False, face_size_check=False, det_threshold=0.5)
        low_conf = FrameSample(np.zeros((10, 10), np.uint8), _synthetic_face(0.0, det_score=0.1))
        samples = [low_conf] * 3
        result = det.assess(samples)
        assert result.passed is False
        assert any("low_confidence" in r for r in result.reasons)

    def test_spoof_small_face(self) -> None:
        det = BlinkLivenessDetector(blur_check=False, det_threshold=0.5, min_face_size=200)
        face = _synthetic_face(1.0)  # bbox 4..200, width = 196 < 200
        result = det.assess([FrameSample(np.zeros((10, 10), np.uint8), face)] * 3)
        assert result.passed is False
        assert any("face_too_small" in r for r in result.reasons)

    def test_from_settings(self) -> None:
        from app.config import Settings

        s = Settings(_env_file=None)
        det = BlinkLivenessDetector.from_settings(s)
        assert det._min_frames == s.liveness_min_frames
        assert det._ear_threshold == s.liveness_ear_threshold
