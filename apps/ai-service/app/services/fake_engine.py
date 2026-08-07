"""Deterministic, model-free face engine.

Used by the test suite (and by ``EMBED_ENGINE=fake``) so the full register ->
recognize -> verify flow can run offline with predictable results.

Determinism contract:
- identity  = median of the image's red channel
- eye state = median of the image's green channel (0=closed .. 255=open)

Same identity -> byte-identical unit embedding (cosine 1.0). Different identities
-> independent pseudo-random unit vectors (cosine ~0). Landmarks are positioned so
the eye-aspect-ratio (EAR) sweeps ~0.35 (open) -> ~0.05 (closed) with openness, so
a 3-frame open -> closed -> open sequence exercises the real blink-liveness path.
"""

from __future__ import annotations

import numpy as np

from app.models.face import Face

# A real detector returns nothing below this resolution.
_MIN_FACE_DIMENSION = 32


class FakeFaceEngine:
    def __init__(
        self,
        *,
        embedding_dim: int = 512,
        det_score: float = 0.98,
    ) -> None:
        self._dim = embedding_dim
        self._det_score = det_score

    def analyze(self, image: np.ndarray) -> list[Face]:
        if image is None or image.size == 0:
            return []
        if min(image.shape[:2]) < _MIN_FACE_DIMENSION:
            return []  # too small to contain a face
        pixels = image.reshape(-1, image.shape[-1])
        _, g, r = np.median(pixels, axis=0).round().astype(np.uint8)
        openness = float(g) / 255.0
        h, w = image.shape[:2]
        return [
            Face(
                bbox=np.array([4, 4, w - 5, h - 5], dtype=np.float32),
                kps=_make_kps(),
                det_score=self._det_score,
                embedding=self._embedding_for_identity(int(r)),
                landmark_2d_106=_make_landmark_106(openness),
            )
        ]

    def _embedding_for_identity(self, identity: int) -> np.ndarray:
        rng = np.random.default_rng(identity)
        v = rng.standard_normal(self._dim).astype(np.float32)
        norm = float(np.linalg.norm(v)) or 1.0
        return v / norm

    def is_ready(self) -> bool:
        return True

    def model_root(self) -> str:
        return "(fake)"


def _make_kps() -> np.ndarray:
    """Five reference landmarks on a 224px canvas (eye centers, nose, mouth corners)."""
    return np.array([[60, 60], [164, 60], [112, 100], [70, 150], [154, 150]], dtype=np.float32)


def _make_landmark_106(openness: float) -> np.ndarray:
    """106x2 landmarks; only the eye-contour rows are meaningful for EAR.

    The six contour points per eye are laid out so that:
        EAR = (|p1-p5| + |p2-p4|) / (2 * |p0-p3|)  ~=  0.05 + 0.30 * openness
    """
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
    return lm
