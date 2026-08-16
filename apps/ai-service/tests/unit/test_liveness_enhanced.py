"""Comprehensive anti-spoof liveness tests: EAR math, blink state machine, BlinkLivenessDetector scenarios."""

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


def _synthetic_face(openness: float, *, det_score: float = 0.99, bbox_size: int = 200) -> Face:
    """Build a Face whose 106-point landmarks produce EAR ~ 0.05 + 0.30 * openness."""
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
        bbox=np.array([4, 4, bbox_size, bbox_size], dtype=np.float32),
        kps=np.array([[60, 60], [164, 60], [112, 100], [70, 150], [154, 150]], dtype=np.float32),
        det_score=det_score,
        embedding=np.zeros(512, dtype=np.float32),
        landmark_2d_106=lm,
    )


def _blur_free_image() -> np.ndarray:
    """Image with enough Laplacian variance to pass the blur check."""
    img = np.random.default_rng(42).integers(0, 256, (224, 224, 3), dtype=np.uint8)
    return img


def _sample(openness: float, **kwargs) -> FrameSample:
    return FrameSample(image=_blur_free_image(), face=_synthetic_face(openness, **kwargs))


def _flat_sample() -> FrameSample:
    """No face at all (face=None)."""
    return FrameSample(image=np.full((224, 224, 3), 128, dtype=np.uint8), face=None)


def _detector(**overrides) -> BlinkLivenessDetector:
    defaults = dict(
        min_frames=3,
        ear_threshold=0.23,
        ear_recovery=0.26,
        min_closed_frames=1,
        blur_check=False,
        face_size_check=False,
        det_threshold=0.5,
    )
    defaults.update(overrides)
    return BlinkLivenessDetector(**defaults)


# ---------------------------------------------------------------------------
# eye_aspect_ratio
# ---------------------------------------------------------------------------


class TestEyeAspectRatio:
    def test_open_eye(self) -> None:
        face = _synthetic_face(1.0)
        ear = eye_aspect_ratio(face.landmark_2d_106[list(range(33, 39))])
        assert ear == pytest.approx(0.35, abs=0.01)

    def test_closed_eye(self) -> None:
        face = _synthetic_face(0.0)
        ear = eye_aspect_ratio(face.landmark_2d_106[list(range(33, 39))])
        assert ear == pytest.approx(0.05, abs=0.01)

    def test_half_open_eye(self) -> None:
        face = _synthetic_face(0.5)
        ear = eye_aspect_ratio(face.landmark_2d_106[list(range(33, 39))])
        assert ear == pytest.approx(0.20, abs=0.02)

    def test_closed_eye_near_zero(self) -> None:
        face = _synthetic_face(0.0)
        ear = eye_aspect_ratio(face.landmark_2d_106[list(range(33, 39))])
        assert ear < 0.10


# ---------------------------------------------------------------------------
# face_ear
# ---------------------------------------------------------------------------


class TestFaceEar:
    def test_mean_of_both_eyes(self) -> None:
        face = _synthetic_face(0.5)
        fe = face_ear(face.landmark_2d_106)
        assert fe == pytest.approx(0.20, abs=0.02)

    def test_open_eyes(self) -> None:
        face = _synthetic_face(1.0)
        fe = face_ear(face.landmark_2d_106)
        assert fe == pytest.approx(0.35, abs=0.01)

    def test_closed_eyes(self) -> None:
        face = _synthetic_face(0.0)
        fe = face_ear(face.landmark_2d_106)
        assert fe == pytest.approx(0.05, abs=0.01)


# ---------------------------------------------------------------------------
# count_blinks
# ---------------------------------------------------------------------------


class TestCountBlinks:
    def test_normal_blink_sequence(self) -> None:
        ears = [0.35, 0.34, 0.05, 0.04, 0.35, 0.36]
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 1

    def test_no_blinks_ever_open(self) -> None:
        ears = [0.35, 0.34, 0.33, 0.34, 0.35]
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0

    def test_no_blinks_ever_closed(self) -> None:
        ears = [0.05, 0.04, 0.03, 0.04, 0.03]
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0

    def test_multiple_blinks(self) -> None:
        ears = [0.35, 0.05, 0.35, 0.05, 0.35]
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 2

    def test_hysteresis_band_holds_state(self) -> None:
        """EAR in the hysteresis band (0.23..0.26) should not trigger state changes."""
        ears = [0.35, 0.24, 0.24, 0.35]  # 0.24 is between threshold and recovery
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0

    def test_min_closed_frames_not_met(self) -> None:
        ears = [0.35, 0.05, 0.35]  # only 1 closed frame
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=3) == 0

    def test_min_closed_frames_exactly_met(self) -> None:
        ears = [0.35, 0.05, 0.05, 0.05, 0.35]  # 3 closed frames
        assert count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=3) == 1

    def test_empty_ear_series(self) -> None:
        assert count_blinks([], ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0

    def test_single_open_frame(self) -> None:
        assert count_blinks([0.35], ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0

    def test_single_closed_frame(self) -> None:
        assert count_blinks([0.05], ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1) == 0


# ---------------------------------------------------------------------------
# BlinkLivenessDetector.assess
# ---------------------------------------------------------------------------


class TestBlinkLivenessDetectorEnhanced:
    def test_live_enough_blinks(self) -> None:
        det = _detector()
        samples = [_sample(1.0), _sample(0.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is True
        assert result.verdict == "live"
        assert result.blinks_detected >= 1

    def test_spoof_no_blinks(self) -> None:
        det = _detector()
        samples = [_sample(1.0)] * 3
        result = det.assess(samples)
        assert result.passed is False
        assert result.verdict == "spoof"
        assert result.reasons == ["no_blink_detected"]

    def test_undetermined_too_few_frames(self) -> None:
        det = _detector()
        result = det.assess([_sample(1.0)])
        assert result.passed is True
        assert result.verdict == "undetermined"
        assert "insufficient_frames_for_blink" in result.reasons

    def test_frame_no_face(self) -> None:
        det = _detector()
        samples = [_flat_sample(), _sample(1.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is False
        assert result.verdict == "spoof"
        assert any("no_face" in r for r in result.reasons)

    def test_frame_low_confidence(self) -> None:
        det = _detector()
        low_conf = FrameSample(
            image=_blur_free_image(),
            face=_synthetic_face(1.0, det_score=0.1),
        )
        samples = [low_conf, _sample(1.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is False
        assert result.verdict == "spoof"
        assert any("low_confidence" in r for r in result.reasons)

    def test_frame_small_face(self) -> None:
        det = _detector(face_size_check=True, min_face_size=300)
        small_face = FrameSample(
            image=_blur_free_image(),
            face=_synthetic_face(1.0, bbox_size=100),  # width = 100-4 = 96 < 300
        )
        samples = [small_face, _sample(1.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is False
        assert any("face_too_small" in r for r in result.reasons)

    def test_frame_too_blurry(self) -> None:
        det = _detector(blur_check=True, min_blur_variance=1000.0)
        flat_img = np.full((224, 224, 3), 128, dtype=np.uint8)
        blurry = FrameSample(image=flat_img, face=_synthetic_face(1.0))
        samples = [blurry, _sample(1.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is False
        assert any("too_blurry" in r for r in result.reasons)

    def test_eyes_too_close(self) -> None:
        """When the eye landmarks are too close together, the frame is flagged."""
        det = _detector(min_eye_distance=100.0)  # very high threshold
        samples = [_sample(1.0), _sample(0.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.passed is False
        assert result.verdict == "spoof"
        assert any("eyes_too_small" in r for r in result.reasons)

    def test_multiple_blinks_detected(self) -> None:
        det = _detector()
        samples = [
            _sample(1.0), _sample(0.0), _sample(1.0),
            _sample(0.0), _sample(1.0),
        ]
        result = det.assess(samples)
        assert result.passed is True
        assert result.blinks_detected == 2

    def test_frames_analyzed_count(self) -> None:
        det = _detector()
        samples = [_sample(1.0), _sample(0.0), _sample(1.0)]
        result = det.assess(samples)
        assert result.frames_analyzed == 3

    def test_spoof_with_mixed_reasons(self) -> None:
        """Multiple failure reasons in a single assessment."""
        det = _detector(blur_check=True, min_blur_variance=1000.0, det_threshold=0.5)
        flat_img = np.full((224, 224, 3), 128, dtype=np.uint8)
        samples = [
            _flat_sample(),  # no face
            FrameSample(flat_img, _synthetic_face(1.0, det_score=0.1)),  # low confidence
        ]
        result = det.assess(samples)
        assert result.passed is False
        assert len(result.reasons) >= 2

    def test_from_settings(self) -> None:
        from app.config import Settings

        s = Settings(_env_file=None)
        det = BlinkLivenessDetector.from_settings(s)
        assert det._min_frames == s.liveness_min_frames
        assert det._ear_threshold == s.liveness_ear_threshold
        assert det._ear_recovery == s.liveness_ear_recovery
        assert det._min_closed_frames == s.liveness_min_closed_frames

    def test_det_score_exactly_at_threshold_passes(self) -> None:
        """Face with det_score == threshold should NOT be flagged as low confidence."""
        det = _detector(det_threshold=0.5)
        at_threshold = FrameSample(
            image=_blur_free_image(),
            face=_synthetic_face(1.0, det_score=0.5),
        )
        samples = [at_threshold, _sample(1.0), _sample(1.0)]
        # No low_confidence reason since score == threshold (not <)
        result = det.assess(samples)
        assert not any("low_confidence" in r for r in result.reasons)
