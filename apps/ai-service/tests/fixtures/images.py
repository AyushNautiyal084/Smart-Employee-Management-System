"""Deterministic test image helpers (PNG bytes) understood by FakeFaceEngine.

``make_face_png`` renders a solid-color face image where:
- red channel = identity  (median red → deterministic embedding seed)
- green channel = eye openness * 255  (median green → EAR landmark openness)
- blue channel = full-range random texture  (enough Laplacian variance to pass blur check)

Same ``identity`` + same ``eye_openness`` → byte-identical decoded BGR → identical embedding.
"""

from __future__ import annotations

import cv2
import numpy as np


def make_face_png(
    *,
    identity: int = 7,
    eye_openness: float = 1.0,
    size: int = 224,
) -> bytes:
    """Render a 224x224 PNG whose decoded median encodes identity and eye state."""
    img = np.zeros((size, size, 3), dtype=np.uint8)
    rng = np.random.default_rng(identity)
    img[..., 0] = rng.integers(0, 256, (size, size), dtype=np.uint8)  # B: texture
    img[..., 1] = int(round(eye_openness * 255))  # G: eye openness
    img[..., 2] = identity  # R: identity
    ok, buf = cv2.imencode(".png", img)
    assert ok, "PNG encode failed"
    return buf.tobytes()


def make_blink_frames(identity: int = 7) -> list[bytes]:
    """Open → closed → open sequence (one complete blink)."""
    return [
        make_face_png(identity=identity, eye_openness=1.0),
        make_face_png(identity=identity, eye_openness=0.0),
        make_face_png(identity=identity, eye_openness=1.0),
    ]


def make_static_open_frames(identity: int = 7, n: int = 3) -> list[bytes]:
    """N identical open-eye frames (no blink; liveness=spoof for ≥3 frames)."""
    return [make_face_png(identity=identity, eye_openness=1.0) for _ in range(n)]


def make_flat_frame() -> bytes:
    """Uniform image with zero Laplacian variance (too blurry)."""
    img = np.full((224, 224, 3), 128, dtype=np.uint8)
    ok, buf = cv2.imencode(".png", img)
    assert ok
    return buf.tobytes()


def decode(data: bytes) -> np.ndarray:
    """Decode PNG/JPEG bytes to BGR ndarray (mirrors the production decoder)."""
    buf = np.frombuffer(data, dtype=np.uint8)
    return cv2.imdecode(buf, cv2.IMREAD_COLOR)
