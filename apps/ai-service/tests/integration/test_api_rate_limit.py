"""Integration tests for API key authentication middleware behavior.

NOTE: The AuthenticationError in this codebase uses HTTP 401 (not 403) with
code ``UNAUTHENTICATED``. Tests assert against the real behavior.
"""

from __future__ import annotations

import pytest
from fastapi.testclient import TestClient


class TestAuthMiddleware:
    """Auth middleware: missing key -> 401, wrong key -> 401, valid key -> 200."""

    def test_no_api_key_returns_401(self, authed_client: TestClient) -> None:
        resp = authed_client.get("/api/v1/faces")
        assert resp.status_code == 401
        body = resp.json()
        assert body["error"]["code"] == "UNAUTHENTICATED"
        assert "Missing API key" in body["error"]["message"]

    def test_invalid_api_key_returns_401(self, authed_client: TestClient) -> None:
        resp = authed_client.get(
            "/api/v1/faces", headers={"X-API-Key": "invalid-key-12345"}
        )
        assert resp.status_code == 401
        body = resp.json()
        assert body["error"]["code"] == "UNAUTHENTICATED"
        assert "Invalid API key" in body["error"]["message"]

    def test_valid_api_key_returns_200(self, authed_client: TestClient) -> None:
        resp = authed_client.get(
            "/api/v1/faces", headers={"X-API-Key": "test-key"}
        )
        assert resp.status_code == 200
        body = resp.json()
        assert "total" in body

    def test_health_live_always_public(self, authed_client: TestClient) -> None:
        """Health endpoint is outside /api/v1 and never requires authentication."""
        resp = authed_client.get("/health/live")
        assert resp.status_code == 200
        assert resp.json()["status"] == "ok"

    def test_health_ready_always_public(self, authed_client: TestClient) -> None:
        """Health/ready is also unauthenticated."""
        resp = authed_client.get("/health/ready")
        assert resp.status_code in (200, 503)
        body = resp.json()
        assert "status" in body

    def test_custom_api_key_header(self) -> None:
        """When api_key_header is customized, the middleware uses the new header."""
        import tempfile
        from pathlib import Path

        from app.config import Settings
        from app.main import create_app
        from app.services.fake_engine import FakeFaceEngine
        from app.services.json_repository import JsonFaceRepository
        from app.services.liveness import BlinkLivenessDetector

        with tempfile.TemporaryDirectory() as tmp:
            s = Settings(
                _env_file=None,
                embed_engine="fake",
                storage_path=str(Path(tmp) / "faces.json"),
                api_keys=["my-custom-key"],
                api_key_header="X-Custom-Auth",
            )
            eng = FakeFaceEngine(embedding_dim=s.embedding_dim)
            repo = JsonFaceRepository(s.storage_path)
            det = BlinkLivenessDetector.from_settings(s)
            application = create_app(s, engine=eng, repository=repo, spoof_detector=det)

            with TestClient(application) as c:
                # Old header should fail
                resp_old = c.get("/api/v1/faces", headers={"X-API-Key": "my-custom-key"})
                assert resp_old.status_code == 401

                # New header should work
                resp_new = c.get("/api/v1/faces", headers={"X-Custom-Auth": "my-custom-key"})
                assert resp_new.status_code == 200

    def test_empty_api_keys_disables_auth(self) -> None:
        """When api_keys is empty, all /api/v1/* endpoints are open."""
        import tempfile
        from pathlib import Path

        from app.config import Settings
        from app.main import create_app
        from app.services.fake_engine import FakeFaceEngine
        from app.services.json_repository import JsonFaceRepository
        from app.services.liveness import BlinkLivenessDetector

        with tempfile.TemporaryDirectory() as tmp:
            s = Settings(
                _env_file=None,
                embed_engine="fake",
                storage_path=str(Path(tmp) / "faces.json"),
                api_keys=[],
            )
            eng = FakeFaceEngine(embedding_dim=s.embedding_dim)
            repo = JsonFaceRepository(s.storage_path)
            det = BlinkLivenessDetector.from_settings(s)
            application = create_app(s, engine=eng, repository=repo, spoof_detector=det)

            with TestClient(application) as c:
                # No key needed
                resp = c.get("/api/v1/faces")
                assert resp.status_code == 200
