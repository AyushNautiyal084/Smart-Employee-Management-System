"""Embedding normalization and similarity math.

InsightFace recognition embeddings are already L2-normalized; we re-normalize
defensively so cosine similarity reduces to a dot product in [-1, 1].
"""

from __future__ import annotations

import numpy as np


def l2_normalize(v: np.ndarray) -> np.ndarray:
    """Normalize a vector to unit length; a zero vector is returned unchanged."""
    v = np.asarray(v, dtype=np.float32)
    norm = float(np.linalg.norm(v))
    if norm == 0.0:
        return v
    return v / norm


def cosine_similarity(a: np.ndarray, b: np.ndarray) -> float:
    """Cosine similarity of two vectors, clamped to [-1, 1] against float dust."""
    a = np.asarray(a, dtype=np.float32)
    b = np.asarray(b, dtype=np.float32)
    norm_a = float(np.linalg.norm(a))
    norm_b = float(np.linalg.norm(b))
    if norm_a == 0.0 or norm_b == 0.0:
        return 0.0
    return float(np.clip(np.dot(a, b) / (norm_a * norm_b), -1.0, 1.0))


def is_match(score: float, threshold: float) -> bool:
    """A candidate matches iff its cosine score clears the threshold."""
    return score >= threshold
