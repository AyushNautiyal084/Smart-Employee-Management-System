"""FakeFaceEngine determinism and landmark contract."""

from __future__ import annotations

import numpy as np
import pytest

from app.services.embedding import cosine_similarity
from app.services.fake_engine import FakeFaceEngine
from app.services.liveness import LEFT_EYE_106, RIGHT_EYE_106, eye_aspect_ratio
from tests.fixtures.images import decode, make_face_png


def _image(identity: int = 7, openness: float = 1.0) -> np.ndarray:
    return decode(make_face_png(identity=identity, eye_openness=openness))


class TestFakeFaceEngine:
    def test_deterministic_per_identity(self) -> None:
        engine = FakeFaceEngine()
        img = _image(identity=42)
        e1 = engine.analyze(img)[0].embedding
        e2 = engine.analyze(img)[0].embedding
        assert np.array_equal(e1, e2)

    def test_different_identities_orthogonal(self) -> None:
        engine = FakeFaceEngine()
        a = engine.analyze(_image(identity=1))[0].embedding
        b = engine.analyze(_image(identity=99))[0].embedding
        assert cosine_similarity(a, b) < 0.3

    def test_same_identity_high_cosine(self) -> None:
        engine = FakeFaceEngine()
        a = engine.analyze(_image(identity=5))[0].embedding
        b = engine.analyze(_image(identity=5))[0].embedding
        assert cosine_similarity(a, b) == pytest.approx(1.0, abs=1e-6)

    def test_landmarks_encode_openness(self) -> None:
        engine = FakeFaceEngine()
        open_lm = engine.analyze(_image(openness=1.0))[0].landmark_2d_106
        closed_lm = engine.analyze(_image(openness=0.0))[0].landmark_2d_106
        open_ear = eye_aspect_ratio(open_lm[list(LEFT_EYE_106)])
        closed_ear = eye_aspect_ratio(closed_lm[list(RIGHT_EYE_106)])
        assert open_ear > closed_ear

    def test_empty_image_returns_empty(self) -> None:
        assert FakeFaceEngine().analyze(np.array([])) == []

    def test_det_score_matches_constructor(self) -> None:
        engine = FakeFaceEngine(det_score=0.75)
        assert engine.analyze(_image())[0].det_score == 0.75

    def test_embedding_unit_length(self) -> None:
        emb = FakeFaceEngine().analyze(_image())[0].embedding
        assert abs(float(np.linalg.norm(emb)) - 1.0) < 1e-6

    def test_is_ready_always_true(self) -> None:
        assert FakeFaceEngine().is_ready() is True
