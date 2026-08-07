"""API-key auth middleware and request-ID echo."""

from __future__ import annotations

from fastapi.testclient import TestClient


class TestApiKeyAuth:
    def test_no_key_returns_401(self, authed_client: TestClient) -> None:
        resp = authed_client.get("/api/v1/faces")
        assert resp.status_code == 401
        assert resp.json()["error"]["code"] == "UNAUTHENTICATED"

    def test_wrong_key_returns_401(self, authed_client: TestClient) -> None:
        resp = authed_client.get("/api/v1/faces", headers={"X-API-Key": "wrong"})
        assert resp.status_code == 401

    def test_correct_key_returns_200(self, authed_client: TestClient) -> None:
        resp = authed_client.get("/api/v1/faces", headers={"X-API-Key": "test-key"})
        assert resp.status_code == 200

    def test_health_endpoints_unauthenticated(self, authed_client: TestClient) -> None:
        assert authed_client.get("/health/live").status_code == 200
        assert authed_client.get("/health/ready").status_code in (200, 503)


class TestRequestId:
    def test_request_id_echoed(self, client: TestClient) -> None:
        resp = client.get("/health/live", headers={"X-Request-ID": "my-rid-123"})
        assert resp.headers.get("X-Request-ID") == "my-rid-123"

    def test_request_id_generated_if_absent(self, client: TestClient) -> None:
        resp = client.get("/health/live")
        assert "X-Request-ID" in resp.headers
        assert len(resp.headers["X-Request-ID"]) == 32  # uuid4 hex
