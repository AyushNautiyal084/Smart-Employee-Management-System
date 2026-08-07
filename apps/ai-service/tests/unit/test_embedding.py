"""Embedding normalization and similarity math."""

from __future__ import annotations

import numpy as np
import pytest

from app.services.embedding import cosine_similarity, is_match, l2_normalize


def test_l2_normalize_unit_length() -> None:
    v = np.array([3.0, 4.0], dtype=np.float32)
    n = l2_normalize(v)
    assert np.isclose(np.linalg.norm(n), 1.0)
    assert np.allclose(n, np.array([0.6, 0.8], dtype=np.float32))


def test_l2_normalize_zero_vector_unchanged() -> None:
    z = np.zeros(3, dtype=np.float32)
    assert np.allclose(l2_normalize(z), z)


def test_cosine_identical_is_one() -> None:
    v = np.asarray(np.random.default_rng(0).standard_normal(512), dtype=np.float32)
    assert cosine_similarity(v, v) == pytest.approx(1.0, abs=1e-6)


def test_cosine_opposite_is_negative_one() -> None:
    a = np.array([1.0, 0.0])
    b = np.array([-1.0, 0.0])
    assert cosine_similarity(a, b) == pytest.approx(-1.0)


def test_cosine_orthogonal_is_zero() -> None:
    a = np.array([1.0, 0.0])
    b = np.array([0.0, 1.0])
    assert abs(cosine_similarity(a, b)) < 1e-6


def test_cosine_zero_vector() -> None:
    assert cosine_similarity(np.zeros(4), np.ones(4)) == 0.0


def test_is_match_boundary() -> None:
    assert is_match(0.5, 0.5) is True
    assert is_match(0.4999, 0.5) is False
    assert is_match(0.6, 0.5) is True
