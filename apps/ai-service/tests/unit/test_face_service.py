"""FaceService orchestration: register, match, verify."""

from __future__ import annotations

import numpy as np
import pytest

from app.services.face_service import FaceService
from app.utils.errors import (
    FaceNotRegisteredError,
    IdentityNotMatchedError,
    NoFaceFoundError,
    SpoofDetectedError,
)
from tests.fixtures.images import (
    decode,
    make_blink_frames,
    make_face_png,
    make_static_open_frames,
)


def _img(identity: int = 7, openness: float = 1.0) -> np.ndarray:
    return decode(make_face_png(identity=identity, eye_openness=openness))


class TestRegister:
    def test_register_success(self, service: FaceService) -> None:
        rec = service.register("EMP-001", _img(identity=10))
        assert rec.person_id == "EMP-001"
        assert service.is_enrolled("EMP-001")

    def test_register_replaces(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=10))
        service.register("EMP-001", _img(identity=20))
        assert service.repository.count() == 1

    def test_no_face_raises(self, service: FaceService) -> None:
        with pytest.raises(NoFaceFoundError):
            service.register("X", np.zeros((1, 1, 3), np.uint8))


class TestMatch:
    def test_match_found(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        result = service.match(_img(identity=5))
        assert result.matched is True
        assert result.top is not None
        assert result.top.person_id == "EMP-001"

    def test_match_not_found(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=5))
        result = service.match(_img(identity=99))
        assert result.matched is False

    def test_gallery_empty_raises(self, service: FaceService) -> None:
        with pytest.raises(FaceNotRegisteredError):
            service.match(_img(identity=5))


class TestVerifyAttendance:
    def test_blink_sequence_live(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_blink_frames(identity=7)]
        result = service.verify_attendance(frames)
        assert result.verified is True
        assert result.person_id == "EMP-001"
        assert result.liveness is not None
        assert result.liveness.verdict == "live"

    def test_single_frame_undetermined(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        result = service.verify_attendance([_img(identity=7)])
        assert result.verified is True
        assert result.liveness is not None
        assert result.liveness.verdict == "undetermined"

    def test_spoof_rejected(self, service: FaceService) -> None:
        service.register("EMP-001", _img(identity=7))
        frames = [decode(b) for b in make_static_open_frames(identity=7, n=3)]
        with pytest.raises(SpoofDetectedError):
            service.verify_attendance(frames)

    def test_expected_person_id_mismatch(self, service: FaceService) -> None:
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

    def test_no_faces_in_any_frame(self, service: FaceService) -> None:
        frames = [np.zeros((1, 1, 3), np.uint8)] * 3
        with pytest.raises(NoFaceFoundError):
            service.verify_attendance(frames)
