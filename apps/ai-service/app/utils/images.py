"""Image decoding/encoding and face alignment helpers (OpenCV)."""

from __future__ import annotations

import cv2
import numpy as np

from app.utils.errors import InvalidImageError

# ArcFace standard 112x112 alignment template (5 landmark targets).
_ARCFACE_TEMPLATE = np.float32(
    [
        [38.2946, 51.6963],
        [73.5318, 51.5014],
        [56.0252, 71.7366],
        [41.5493, 92.3655],
        [70.7299, 92.2041],
    ]
)
ALIGN_OUTPUT_SIZE = 112


def decode_image_bytes(data: bytes, *, max_bytes: int | None = None) -> np.ndarray:
    """Decode PNG/JPEG bytes into a BGR ndarray, enforcing a size cap."""
    if not data:
        raise InvalidImageError("Image payload is empty")
    if max_bytes is not None and len(data) > max_bytes:
        raise InvalidImageError(f"Image payload exceeds {max_bytes} byte limit")
    buf = np.frombuffer(data, dtype=np.uint8)
    img = cv2.imdecode(buf, cv2.IMREAD_COLOR)
    if img is None:
        raise InvalidImageError("Could not decode image; expected PNG or JPEG bytes")
    return img


def encode_png(image: np.ndarray) -> bytes:
    """Encode a BGR ndarray to PNG bytes."""
    ok, buf = cv2.imencode(".png", image)
    if not ok:
        raise InvalidImageError("Failed to encode image as PNG")
    return buf.tobytes()


def align_face(image: np.ndarray, kps: np.ndarray) -> np.ndarray:
    """Warp a face to the ArcFace 112x112 template using 5 landmarks.

    Uses a similarity transform (partial affine with LMEDS) when possible so the
    output is scale/rotation invariant; falls back to an affine transform on the
    first three points if the estimator degenerates.
    """
    kps = np.asarray(kps, dtype=np.float32)
    if kps.shape != (5, 2):
        raise InvalidImageError("Expected exactly 5 face landmarks for alignment")
    transform, _ = cv2.estimateAffinePartial2D(kps, _ARCFACE_TEMPLATE, method=cv2.LMEDS)
    if transform is None:
        transform = cv2.getAffineTransform(kps[:3], _ARCFACE_TEMPLATE[:3])
    return cv2.warpAffine(image, transform, (ALIGN_OUTPUT_SIZE, ALIGN_OUTPUT_SIZE), borderValue=0.0)


def laplacian_variance(image: np.ndarray) -> float:
    """Focus/sharpness score; low values indicate a blurry frame."""
    gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY) if image.ndim == 3 else image
    return float(cv2.Laplacian(gray, cv2.CV_64F).var())
