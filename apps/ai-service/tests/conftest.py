"""Shared pytest fixtures (FakeFaceEngine, temp JSON store, TestClient)."""

from __future__ import annotations

import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from app.services.face_service import FaceService
from app.services.fake_engine import FakeFaceEngine
from app.services.json_repository import JsonFaceRepository
from app.services.liveness import BlinkLivenessDetector


@pytest.fixture
def settings(tmp_path) -> Settings:
    return Settings(
        _env_file=None,
        embed_engine="fake",
        storage_path=str(tmp_path / "faces.json"),
        liveness_min_blur_variance=10.0,  # low floor for synthetic test images
    )


@pytest.fixture
def engine(settings) -> FakeFaceEngine:
    return FakeFaceEngine(embedding_dim=settings.embedding_dim)


@pytest.fixture
def repository(settings) -> JsonFaceRepository:
    return JsonFaceRepository(settings.storage_path)


@pytest.fixture
def spoof_detector(settings) -> BlinkLivenessDetector:
    return BlinkLivenessDetector.from_settings(settings)


@pytest.fixture
def service(engine, repository, spoof_detector, settings) -> FaceService:
    return FaceService(engine, repository, spoof_detector, settings)


@pytest.fixture
def app(settings, engine, repository, spoof_detector):
    return create_app(settings, engine=engine, repository=repository, spoof_detector=spoof_detector)


@pytest.fixture
def client(app) -> TestClient:
    with TestClient(app) as c:
        yield c


@pytest.fixture
def authed_client(tmp_path) -> TestClient:
    s = Settings(
        _env_file=None,
        embed_engine="fake",
        storage_path=str(tmp_path / "faces.json"),
        api_keys=["test-key"],
        liveness_min_blur_variance=10.0,
    )
    eng = FakeFaceEngine(embedding_dim=s.embedding_dim)
    repo = JsonFaceRepository(s.storage_path)
    det = BlinkLivenessDetector.from_settings(s)
    application = create_app(s, engine=eng, repository=repo, spoof_detector=det)
    with TestClient(application) as c:
        yield c
