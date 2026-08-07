"""JSON-file-backed face repository.

Keeps an in-memory index for fast search and persists atomically (temp file +
``os.replace``) to the configured JSON file on every mutation. Fine to ~100k
embeddings; swap for a Redis/pgvector repository when scaling past that.
"""

from __future__ import annotations

import json
import os
import threading
from datetime import UTC, datetime
from pathlib import Path
from typing import Any

import numpy as np

from app.services.embedding import l2_normalize
from app.services.repository import FaceRecord, SearchResult

_SCHEMA_VERSION = 1


def _now() -> datetime:
    return datetime.now(UTC)


def _parse_dt(raw: str) -> datetime:
    return datetime.fromisoformat(raw.replace("Z", "+00:00"))


class JsonFaceRepository:
    def __init__(self, path: str | Path) -> None:
        self._path = Path(path)
        self._lock = threading.RLock()
        self._records: dict[str, FaceRecord] = {}

    def load(self) -> None:
        """Load persisted records from disk (idempotent; missing file = empty store)."""
        with self._lock:
            if not self._path.exists():
                return
            data = json.loads(self._path.read_text(encoding="utf-8"))
            for item in data.get("faces", []):
                self._records[item["person_id"]] = FaceRecord(
                    person_id=item["person_id"],
                    embedding=np.asarray(item["embedding"], dtype=np.float32),
                    created_at=_parse_dt(item["created_at"]),
                    updated_at=_parse_dt(item["updated_at"]),
                    metadata=item.get("metadata"),
                )

    def upsert(
        self,
        person_id: str,
        embedding: np.ndarray,
        metadata: dict[str, Any] | None = None,
    ) -> FaceRecord:
        with self._lock:
            now = _now()
            existing = self._records.get(person_id)
            record = FaceRecord(
                person_id=person_id,
                embedding=l2_normalize(np.asarray(embedding, dtype=np.float32)),
                created_at=existing.created_at if existing else now,
                updated_at=now,
                metadata=metadata,
            )
            self._records[person_id] = record
            self._persist()
            return record

    def get(self, person_id: str) -> FaceRecord | None:
        with self._lock:
            return self._records.get(person_id)

    def delete(self, person_id: str) -> bool:
        with self._lock:
            removed = self._records.pop(person_id, None) is not None
            if removed:
                self._persist()
            return removed

    def list(self, limit: int = 100, offset: int = 0) -> list[FaceRecord]:
        with self._lock:
            items = sorted(self._records.values(), key=lambda r: r.created_at)
        return items[offset : offset + limit]

    def count(self) -> int:
        with self._lock:
            return len(self._records)

    def search(
        self,
        embedding: np.ndarray,
        threshold: float,
        top_k: int,
    ) -> list[SearchResult]:
        """Ranked cosine search over the whole gallery (NumPy-vectorized)."""
        with self._lock:
            if not self._records:
                return []
            query = l2_normalize(np.asarray(embedding, dtype=np.float32))
            ids = list(self._records)
            matrix = np.vstack([self._records[i].embedding for i in ids])  # (N, D)
            scores = matrix @ query  # rows are pre-normalized -> cosine
            order = np.argsort(-scores)
            results: list[SearchResult] = []
            for idx in order:
                score = float(scores[idx])
                if score < threshold:
                    break
                results.append(SearchResult(ids[idx], score))
                if len(results) >= top_k:
                    break
            return results

    def _persist(self) -> None:
        with self._lock:
            self._path.parent.mkdir(parents=True, exist_ok=True)
            dim = next(iter(self._records.values()), None)
            payload = {
                "schema_version": _SCHEMA_VERSION,
                "embedding_dim": dim.embedding.shape[0] if dim else 0,
                "updated_at": _now().isoformat(),
                "faces": [
                    {
                        "person_id": r.person_id,
                        "embedding": [float(x) for x in r.embedding],
                        "created_at": r.created_at.isoformat(),
                        "updated_at": r.updated_at.isoformat(),
                        "metadata": r.metadata,
                    }
                    for r in self._records.values()
                ],
            }
            tmp = self._path.with_suffix(self._path.suffix + ".tmp")
            tmp.write_text(json.dumps(payload, indent=2), encoding="utf-8")
            os.replace(tmp, self._path)
