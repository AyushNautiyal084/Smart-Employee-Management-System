"""Face engine abstraction.

``InsightFaceEngine`` wraps InsightFace's ``FaceAnalysis`` (buffalo_l pack); the
rest of the service depends only on the ``FaceEngine`` protocol, so tests and the
``EMBED_ENGINE=fake`` setting can substitute ``FakeFaceEngine`` without models.

InsightFace is imported lazily inside the constructor: the module stays importable
(and the unit/integration suite stays runnable) even when insightface/onnxruntime
are not installed.
"""

from __future__ import annotations

import logging
import threading
from typing import Protocol

import numpy as np

from app.models.face import Face

logger = logging.getLogger(__name__)


class FaceEngine(Protocol):
    """Analyzes an image, returning detected faces with embeddings/landmarks."""

    def analyze(self, image: np.ndarray) -> list[Face]: ...

    def is_ready(self) -> bool: ...

    def model_root(self) -> str: ...


class InsightFaceEngine:
    """Real engine backed by InsightFace FaceAnalysis (CPU)."""

    def __init__(
        self,
        *,
        root: str,
        model_name: str = "buffalo_l",
        det_size: tuple[int, int] = (640, 640),
        det_thresh: float = 0.5,
        providers: list[str] | None = None,
        allowed_modules: tuple[str, ...] = ("detection", "landmark_2d_106", "recognition"),
    ) -> None:
        from insightface.app import FaceAnalysis  # type: ignore[import-not-found]

        self._root = root
        self._det_size = det_size
        self._lock = threading.Lock()
        self._app = None
        self._ready = False
        try:
            self._app = FaceAnalysis(
                name=model_name,
                root=root,
                allowed_modules=list(allowed_modules),
                providers=list(providers or ["CPUExecutionProvider"]),
            )
            # det_size is always explicit: None would enable the slower two-pass
            # "Auto" SCRFD detection and is less deterministic.
            self._app.prepare(ctx_id=-1, det_thresh=det_thresh, det_size=det_size)
            self._ready = True
        except Exception as exc:  # noqa: BLE001 - report model/init failures to health
            logger.error("InsightFace engine failed to initialize: %s", exc)

    def analyze(self, image: np.ndarray) -> list[Face]:
        if not self._ready or self._app is None:
            raise RuntimeError("Face engine is not ready (models failed to initialize)")
        with self._lock:
            raw = self._app.get(image)
        return [self._convert(f) for f in raw]

    def _convert(self, f) -> Face:  # type: ignore[no-untyped-def]
        emb = np.asarray(f.embedding, dtype=np.float32)
        norm = float(np.linalg.norm(emb)) or 1.0
        lm106 = getattr(f, "landmark_2d_106", None)
        return Face(
            bbox=np.asarray(f.bbox, dtype=np.float32),
            kps=np.asarray(f.kps, dtype=np.float32),
            det_score=float(f.det_score),
            embedding=emb / norm,
            landmark_2d_106=np.asarray(lm106, dtype=np.float32) if lm106 is not None else None,
        )

    def is_ready(self) -> bool:
        return self._ready

    def model_root(self) -> str:
        return self._root
