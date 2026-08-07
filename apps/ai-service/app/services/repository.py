"""Face repository protocol and record models.

The protocol is the extension point for production vector stores: implement it
against Redis (VSS) or PostgreSQL/pgvector and swap the backend via
``STORAGE_BACKEND`` without touching the service or API layers.
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any, Protocol

import numpy as np


@dataclass(frozen=True)
class FaceRecord:
    """An enrolled identity with its (normalized) embedding."""

    person_id: str
    embedding: np.ndarray  # (D,) float32, L2-normalized on write
    created_at: datetime
    updated_at: datetime
    metadata: dict[str, Any] | None = None


@dataclass(frozen=True)
class SearchResult:
    """A gallery hit: person_id plus cosine similarity score in [-1, 1]."""

    person_id: str
    score: float


class FaceRepository(Protocol):
    def upsert(
        self,
        person_id: str,
        embedding: np.ndarray,
        metadata: dict[str, Any] | None = None,
    ) -> FaceRecord: ...

    def get(self, person_id: str) -> FaceRecord | None: ...

    def delete(self, person_id: str) -> bool: ...

    def list(self, limit: int = 100, offset: int = 0) -> list[FaceRecord]: ...

    def count(self) -> int: ...

    def search(
        self,
        embedding: np.ndarray,
        threshold: float,
        top_k: int,
    ) -> list[SearchResult]: ...
