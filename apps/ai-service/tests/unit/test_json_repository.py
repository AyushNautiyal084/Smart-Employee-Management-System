"""JsonFaceRepository: upsert, search, persistence roundtrip."""

from __future__ import annotations

import json
import time

import numpy as np
import pytest

from app.services.json_repository import JsonFaceRepository


def _embed(seed: int = 0) -> np.ndarray:
    rng = np.random.default_rng(seed)
    v = rng.standard_normal(512).astype(np.float32)
    return v / np.linalg.norm(v)


class TestJsonFaceRepository:
    def test_upsert_new(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        rec = repo.upsert("EMP-001", _embed(1), metadata={"source": "test"})
        assert rec.person_id == "EMP-001"
        assert repo.count() == 1

    def test_upsert_replace_keeps_created_at(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        r1 = repo.upsert("EMP-001", _embed(1))
        time.sleep(0.01)
        r2 = repo.upsert("EMP-001", _embed(2))
        assert r1.created_at == r2.created_at
        assert r2.updated_at > r1.updated_at
        assert repo.count() == 1

    def test_get_and_delete(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        repo.upsert("EMP-001", _embed(1))
        assert repo.get("EMP-001") is not None
        assert repo.delete("EMP-001") is True
        assert repo.get("EMP-001") is None
        assert repo.delete("EMP-001") is False  # already gone

    def test_list_ordering_and_pagination(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        repo.upsert("C", _embed(1))
        time.sleep(0.01)
        repo.upsert("A", _embed(2))
        repo.upsert("B", _embed(3))
        all_items = repo.list(limit=100)
        assert [r.person_id for r in all_items] == ["C", "A", "B"]  # by created_at
        assert repo.list(limit=1, offset=1)[0].person_id == "A"

    def test_search_ranked(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        e1 = _embed(10)
        e2 = _embed(20)
        e3 = _embed(30)
        repo.upsert("EMP-001", e1)
        repo.upsert("EMP-002", e2)
        repo.upsert("EMP-003", e3)
        results = repo.search(e1, threshold=0.0, top_k=3)
        assert results[0].person_id == "EMP-001"
        assert results[0].score == pytest.approx(1.0, abs=1e-6)

    def test_search_threshold_filters(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        repo.upsert("A", _embed(0))
        repo.upsert("B", _embed(1))
        results = repo.search(_embed(0), threshold=0.5, top_k=10)
        assert len(results) == 1
        assert results[0].person_id == "A"

    def test_search_empty_gallery(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        assert repo.search(_embed(), threshold=0.0, top_k=5) == []

    def test_embedding_normalized_on_write(self, tmp_path) -> None:
        repo = JsonFaceRepository(tmp_path / "f.json")
        raw = np.ones(512, dtype=np.float32)  # not normalized
        repo.upsert("A", raw)
        rec = repo.get("A")
        assert rec is not None
        assert abs(float(np.linalg.norm(rec.embedding)) - 1.0) < 1e-6

    def test_persistence_roundtrip(self, tmp_path) -> None:
        path = tmp_path / "f.json"
        r1 = JsonFaceRepository(path)
        r1.upsert("EMP-001", _embed(1))
        r1.upsert("EMP-002", _embed(2))

        r2 = JsonFaceRepository(path)
        r2.load()
        assert r2.count() == 2
        assert r2.get("EMP-001") is not None

    def test_atomic_write_valid_json(self, tmp_path) -> None:
        path = tmp_path / "f.json"
        repo = JsonFaceRepository(path)
        repo.upsert("X", _embed(0))
        assert path.exists()
        data = json.loads(path.read_text(encoding="utf-8"))
        assert data["schema_version"] == 1
        assert len(data["faces"]) == 1
        assert not (tmp_path / "f.json.tmp").exists()
