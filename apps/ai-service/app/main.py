"""FastAPI app factory.

``create_app`` accepts optional overrides so tests can inject ``FakeFaceEngine``
and a temporary JSON store, while production always builds the real components at
startup.

Module-level ``app = create_app()`` is the ``uvicorn`` entry-point. Engine
construction is deferred into the lifespan handler so importing this module never
triggers a network model download.
"""

from __future__ import annotations

import logging
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI

from app.api.errors import register_exception_handlers
from app.api.middleware import RequestIDMiddleware
from app.api.router import build_api_router
from app.api.routes.health import router as health_router
from app.config import Settings
from app.services.engine import FaceEngine, InsightFaceEngine
from app.services.face_service import FaceService
from app.services.fake_engine import FakeFaceEngine
from app.services.json_repository import JsonFaceRepository
from app.services.liveness import BlinkLivenessDetector, SpoofDetector
from app.services.repository import FaceRepository
from app.utils.logging import setup_logging

logger = logging.getLogger(__name__)

_OPENAPI_TAGS = [
    {"name": "health", "description": "Liveness and readiness probes"},
    {"name": "faces", "description": "Face registration, detection, embedding, matching"},
    {"name": "attendance", "description": "Attendance verification with liveness gate"},
]

_DESCRIPTION = """
# SEMS AI Face-Recognition Service

Enterprise face-recognition microservice providing registration, detection,
alignment, embedding extraction, cosine-similarity matching and blink-based
anti-spoof liveness verification.

**Anti-spoof:** Blink liveness requires a short frame sequence (3-16 frames).
A single frame degrades to identity-only verification (verdict=undetermined).
"""


def _build_engine(settings: Settings) -> FaceEngine:
    if settings.embed_engine == "fake":
        return FakeFaceEngine(embedding_dim=settings.embedding_dim)
    return InsightFaceEngine(
        root=settings.models_dir,
        model_name=settings.model_name,
        det_size=settings.det_size,
        det_thresh=settings.det_threshold,
        providers=settings.onnx_providers,
    )


def create_app(
    settings: Settings | None = None,
    *,
    engine: FaceEngine | None = None,
    repository: FaceRepository | None = None,
    spoof_detector: SpoofDetector | None = None,
) -> FastAPI:
    settings = settings or Settings()
    setup_logging(log_level=settings.log_level, log_json=settings.log_json)

    # When components are injected (tests) we build the service eagerly so
    # app.state is populated without needing to enter the lifespan context.
    injected = engine is not None and repository is not None and spoof_detector is not None

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        eng = engine if engine is not None else _build_engine(settings)
        repo = repository if repository is not None else JsonFaceRepository(settings.storage_path)
        det = spoof_detector or BlinkLivenessDetector.from_settings(settings)
        if isinstance(repo, JsonFaceRepository):
            Path(settings.storage_path).parent.mkdir(parents=True, exist_ok=True)
            repo.load()
        app.state.engine = eng
        app.state.repository = repo
        app.state.spoof_detector = det
        app.state.face_service = FaceService(eng, repo, det, settings)
        app.state.ready = True
        yield

    app = FastAPI(
        title=settings.app_name,
        version=settings.app_version,
        description=_DESCRIPTION,
        lifespan=lifespan,
        docs_url="/docs",
        redoc_url="/redoc",
        openapi_url="/openapi.json",
        openapi_tags=_OPENAPI_TAGS,
    )

    app.state.settings = settings

    if injected:
        app.state.engine = engine
        app.state.repository = repository
        app.state.spoof_detector = spoof_detector
        app.state.face_service = FaceService(engine, repository, spoof_detector, settings)

    app.add_middleware(RequestIDMiddleware, request_id_header=settings.request_id_header)

    if settings.cors_origins:
        from fastapi.middleware.cors import CORSMiddleware

        app.add_middleware(
            CORSMiddleware,
            allow_origins=settings.cors_origins,
            allow_credentials=True,
            allow_methods=["*"],
            allow_headers=["*"],
        )

    register_exception_handlers(app)
    app.include_router(health_router)
    app.include_router(build_api_router())
    return app


# uvicorn entry-point: ``uvicorn app.main:app --host 0.0.0.0 --port 8000``
app = create_app()
