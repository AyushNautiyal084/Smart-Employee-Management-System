"""Image decode, encode, alignment, and Laplacian focus checks."""

from __future__ import annotations

import numpy as np
import pytest

from app.utils.errors import InvalidImageError
from app.utils.images import (
    decode_image_bytes,
    encode_png,
    laplacian_variance,
)
from tests.fixtures.images import make_face_png


class TestDecodeImageBytes:
    def test_valid_png(self) -> None:
        img = decode_image_bytes(make_face_png(identity=1))
        assert img.shape[2] == 3  # BGR
        assert img.dtype == np.uint8

    def test_empty_raises(self) -> None:
        with pytest.raises(InvalidImageError):
            decode_image_bytes(b"")

    def test_garbage_raises(self) -> None:
        with pytest.raises(InvalidImageError):
            decode_image_bytes(b"not an image")

    def test_size_limit(self) -> None:
        data = make_face_png(identity=1)
        with pytest.raises(InvalidImageError, match="byte limit"):
            decode_image_bytes(data, max_bytes=10)


class TestEncodePng:
    def test_roundtrip(self) -> None:
        original = np.zeros((10, 10, 3), dtype=np.uint8)
        original[5, 5, 1] = 255
        encoded = encode_png(original)
        decoded = decode_image_bytes(encoded)
        assert np.array_equal(decoded, original)


class TestLaplacianVariance:
    def test_flat_is_zero(self) -> None:
        img = np.full((20, 20), 128, dtype=np.uint8)
        assert laplacian_variance(img) == pytest.approx(0.0, abs=1e-10)

    def test_noisy_positive(self) -> None:
        rng = np.random.default_rng(0)
        img = rng.integers(0, 256, (50, 50), dtype=np.uint8)
        assert laplacian_variance(img) > 100

    def test_bgr(self) -> None:
        img = np.zeros((20, 20, 3), dtype=np.uint8)
        img[:, :10, :] = 255
        assert laplacian_variance(img) > 0
