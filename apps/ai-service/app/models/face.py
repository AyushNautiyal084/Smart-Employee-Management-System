"""Core face data model, decoupled from InsightFace's dict-like ``Face``."""

from __future__ import annotations

from dataclasses import dataclass

import numpy as np


@dataclass(frozen=True)
class Face:
    """A detected face with its aligned embedding and landmarks."""

    bbox: np.ndarray  # (4,) float32 [x1, y1, x2, y2]
    kps: np.ndarray  # (5, 2) float32 - 5 ArcFace reference landmarks
    det_score: float  # detection confidence in [0, 1]
    embedding: np.ndarray  # (D,) float32, L2-normalized
    landmark_2d_106: np.ndarray | None = None  # (106, 2) when the 106 model is loaded
    age: int | None = None
    sex: str | None = None
