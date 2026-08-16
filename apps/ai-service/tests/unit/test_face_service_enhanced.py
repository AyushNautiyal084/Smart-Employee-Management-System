"""Comprehensive FaceService unit tests: register, detect, embed, align, match, verify_attendance, is_enrolled."""

from __future__ import annotations

import numpy as np
import pytest

from app.services.face_service import FaceService
from app.utils.errors import (
    FaceNotRegisteredError,
    IdentityNotMatchedError,
    MultipleFacesError,
    NoFaceFoundError,
    SpoofDetectedError,
)
from tests.fixtures.images import decode, make_blink_frames, make_face_png, make_static_open_frames


def _img(identity: int = 7, openness: float = 1.0) -> np.ndarray:
    return decode(make_face_png(identity=identity, eye_openness=openness))


# ---------------------------------------------------------------------------
# register
# ---------------------------------------------------------------------------


class TestRegisterEnhanced:
    def test_register_returns_face_record(self, service: FaceService) -> None:
        rec = service.register("EMP-001", _img(identity=10))
        assert rec.person_id == "EMP-001"
        assert rec.embedding is not None
        assert rec.embedding.shape[0] == 512

    def test_register_with_metadata(self, service: FaceService) -> None:
        meta = {"department": "Engineering", "source": "kiosk"}
        rec = service.register("EMP-002", _img(identity=20), metadata=meta)
        assert rec.metadata == meta

    def test_register_no_face_raises(self, service: FaceService) -> None:
        tiny = np.zeros((1, 1, 3), dtype=np.uint8)
        with pytest.raises(NoFaceFoundError):
            service.register("EMP-003", tiny)

    def test_register_multiple_faces_raises(self, service: FaceService) -> None:
        """FakeFaceEngine always returns exactly one face, so we test the path
        by calling _require_single_face on a mock that returns 2 faces."""
        from unittest.mock import MagicMock

        mock_engine = MagicMock()
        from app.models.face import Face as FaceModel

        face1 = FaceModel(
            bbox=np.array([0, 0, 100, 100], dtype=np.float32),
            kps=np.zeros((5, 2), dtype=np.float32),
            det_score=0.99,
            embedding=np.zeros(512, dtype=np.float32),
        )
        face2 = FaceModel(
            bbox=np.array([50, 50, 150, 150], dtype=np.float32),
            kps=np.zeros((5, 2), dtype=np.float32),
            det_score=0.98,
            embedding=np.ones(512, dtype=np.float32),
        )
        mock_engine.analyze.return_value = [face1, face2]

        svc = FaceService(mock_engine, service.repository, service._spoof_detector, service._settings)
        with pytest.raises(MultipleFacesError):
            svc.register("EMP-004", _img(identity=10))

    def test_register_replaces_existing(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=10))
        rec2 = service.register("EMP-001", _img(identity=20))
        assert service.repository.count() == 1
        assert rec2.person_id == "EMP-001"


# ---------------------------------------------------------------------------
# detect
# ---------------------------------------------------------------------------


class TestDetectEnhanced:
    def test_detect_returns_face_list(self, service: FaceService) -> None:
        faces = service.detect(_img(identity=5))
        assert isinstance(faces, list)
        assert len(faces) == 1
        assert faces[0].det_score > 0

    def test_detect_empty_image(self, service: FaceService) -> None:
        faces = service.detect(np.zeros((1, 1, 3), dtype=np.uint8))
        assert faces == []

    def test_detect_face_has_embedding(self, service: FaceService) -> None:
        faces = service.detect(_img(identity=5))
        assert faces[0].embedding.shape[0] == 512


# ---------------------------------------------------------------------------
# embed
# ---------------------------------------------------------------------------


class TestEmbedEnhanced:
    def test_embed_returns_embedding_and_score(self, service: FaceService) -> None:
        emb, score = service.embed(_img(identity=5))
        assert emb.shape[0] == 512
        assert 0 <= score <= 1

    def test_embed_same_image_same_embedding(self, service: FaceService) -> None:
        img = _img(identity=5)
        emb1, _ = service.embed(img)
        emb2, _ = service.embed(img)
        np.testing.assert_array_equal(emb1, emb2)

    def test_embed_no_face_raises(self, service: FaceService) -> None:
        with pytest.raises(NoFaceFoundError):
            service.embed(np.zeros((1, 1, 3), dtype=np.uint8))


# ---------------------------------------------------------------------------
# align
# ---------------------------------------------------------------------------


class TestAlignEnhanced:
    def test_align_returns_image(self, service: FaceService) -> None:
        aligned = service.align(_img(identity=5))
        assert aligned.ndim == 3
        assert aligned.shape[2] == 3  # BGR channels

    def test_align_no_face_raises(self, service: FaceService) -> None:
        with pytest.raises(NoFaceFoundError):
            service.align(np.zeros((1, 1, 3), dtype=np.uint8))


# ---------------------------------------------------------------------------
# match
# ---------------------------------------------------------------------------


class TestMatchEnhanced:
    def test_match_success(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        result = service.match(_img(identity=5))
        assert result.matched is True
        assert result.top is not None
        assert result.top.person_id == "EMP-001"
        assert result.threshold == service._settings.match_threshold

    def test_match_empty_gallery_raises(self, service: FaceService) -> None:
        with pytest.raises(FaceNotRegisteredError):
            service.match(_img(identity=5))

    def test_match_no_match_returns_false(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        # Different identity produces a different embedding
        result = service.match(_img(identity=99))
        assert result.matched is False
        assert result.top is None

    def test_match_candidates_list(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        result = service.match(_img(identity=5))
        assert isinstance(result.candidates, list)
        assert len(result.candidates) >= 1

    def test_match_custom_threshold(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        # The fake engine returns cosine *exactly* 1.0 for the same identity and
        # the gallery search matches inclusively (score >= threshold), so a
        # threshold above the achievable maximum rejects even a perfect match.
        result = service.match(_img(identity=5), threshold=1.5)
        assert result.matched is False
        assert result.top is None
        assert result.threshold == 1.5
        # The default (lower) threshold still accepts the identical embedding.
        accepted = service.match(_img(identity=5))
        assert accepted.matched is True


# ---------------------------------------------------------------------------
# is_enrolled
# ---------------------------------------------------------------------------


class TestIsEnrolled:
    def test_is_enrolled_true(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        assert service.is_enrolled("EMP-001") is True

    def test_is_enrolled_false(self, service: FaceService) -> None:
        assert service.is_enrolled("NONEXISTENT") is False

    def test_is_enrolled_after_delete(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        assert service.is_enrolled("EMP-001") is True
        service.repository.delete("EMP-001")
        assert service.is_enrolled("EMP-001") is False


# ---------------------------------------------------------------------------
# verify_attendance
# ---------------------------------------------------------------------------


class TestVerifyAttendanceEnhanced:
    def test_success_with_liveness(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        result = service.verify_attendance(frames)
        assert result.verified is True
        assert result.person_id == "EMP-001"
        assert result.liveness is not None
        assert result.liveness.verdict == "live"
        assert result.score > 0

    def test_spoof_detected(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_static_open_frames(identity=7, n=3)]
        with pytest.raises(SpoofDetectedError) as exc_info:
            service.verify_attendance(frames)
        assert "reasons" in exc_info.value.details

    def test_no_face_in_frames(self, service: FaceService) -> None:
        frames = [np.zeros((1, 1, 3), dtype=np.uint8)] * 3
        with pytest.raises(NoFaceFoundError):
            service.verify_attendance(frames)

    def test_empty_gallery_after_liveness(self, service: FaceService) -> None:
        """Liveness passes but gallery is empty -> FaceNotRegisteredError."""
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        with pytest.raises(FaceNotRegisteredError):
            service.verify_attendance(frames)

    def test_identity_mismatch(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        with pytest.raises(IdentityNotMatchedError):
            service.verify_attendance(frames, expected_person_id="EMP-999")

    def test_liveness_disabled(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_static_open_frames(identity=7, n=3)]
        result = service.verify_attendance(frames, require_liveness=False)
        assert result.verified is True
        assert result.liveness is None

    def test_multiple_faces_in_frame(self, service: FaceService) -> None:
        from unittest.mock import MagicMock
        from app.models.face import Face as FaceModel

        mock_engine = MagicMock()
        face = FaceModel(
            bbox=np.array([0, 0, 100, 100], dtype=np.float32),
            kps=np.zeros((5, 2), dtype=np.float32),
            det_score=0.99,
            embedding=np.zeros(512, dtype=np.float32),
        )
        mock_engine.analyze.return_value = [face, face]

        svc = FaceService(mock_engine, service.repository, service._spoof_detector, service._settings)
        with pytest.raises(MultipleFacesError):
            svc.verify_attendance([_img(identity=7), _img(identity=7)])

    def test_expected_person_id_match(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        result = service.verify_attendance(frames, expected_person_id="EMP-001")
        assert result.verified is True
        assert result.person_id == "EMP-001"

    def test_verify_attendance_score_above_threshold(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        result = service.verify_attendance(frames)
        assert result.score >= result.threshold
