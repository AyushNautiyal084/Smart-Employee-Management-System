"""Integration tests for anti-spoof liveness at the API level."""

from __future__ import annotations

from fastapi.testclient import TestClient

from tests.fixtures.images import make_blink_frames, make_face_png, make_static_open_frames


def _register(client: TestClient, identity: int = 7) -> None:
    client.post(
        "/api/v1/faces/register",
        data={"person_id": "EMP-001"},
        files={"image": ("f.png", make_face_png(identity=identity), "image/png")},
    )


def _upload_frames(client: TestClient, frame_bytes: list[bytes], **data) -> dict:
    files = [
        ("frames", (f"frame_{i}.png", fbytes, "image/png"))
        for i, fbytes in enumerate(frame_bytes)
    ]
    return client.post("/api/v1/attendance/verify", data=data, files=files)


class TestAntiSpoofApi:
    def test_live_blink_frames_verified(self, client: TestClient) -> None:
        _register(client, identity=7)
        blink_frames = make_blink_frames(identity=7)
        resp = _upload_frames(client, blink_frames)
        assert resp.status_code == 200
        body = resp.json()
        assert body["verified"] is True
        assert body["liveness"]["verdict"] == "live"
        assert body["liveness"]["blinks_detected"] >= 1

    def test_static_image_no_blink_spoof(self, client: TestClient) -> None:
        _register(client, identity=7)
        static_frames = make_static_open_frames(identity=7, n=3)
        resp = _upload_frames(client, static_frames)
        assert resp.status_code == 422
        body = resp.json()
        assert body["error"]["code"] == "LIVENESS_FAILED"
        assert body["error"]["details"]["reasons"] == ["no_blink_detected"]

    def test_too_few_frames_undetermined(self, client: TestClient) -> None:
        _register(client, identity=7)
        single_frame = [make_face_png(identity=7)]
        resp = _upload_frames(client, single_frame)
        assert resp.status_code == 200
        body = resp.json()
        assert body["liveness"]["verdict"] == "undetermined"

    def test_exceeding_max_frames_error(self, client: TestClient) -> None:
        """Sending more than max_frames (default 16) should return an error."""
        _register(client, identity=7)
        many_frames = make_static_open_frames(identity=7, n=17)
        resp = _upload_frames(client, many_frames)
        assert resp.status_code == 400
        body = resp.json()
        assert body["error"]["code"] == "INVALID_IMAGE"

    def test_no_frames_error(self, client: TestClient) -> None:
        """Sending no frame files should return a validation error."""
        resp = client.post("/api/v1/attendance/verify")
        assert resp.status_code in (400, 422)

    def test_empty_frame_bytes_error(self, client: TestClient) -> None:
        """Sending a frame with empty bytes should return an error."""
        _register(client, identity=7)
        empty_frame = ("frame_0.png", b"", "image/png")
        resp = client.post("/api/v1/attendance/verify", files=[("frames", empty_frame)])
        assert resp.status_code in (400, 422)

    def test_liveness_disabled_skips_check(self, client: TestClient) -> None:
        _register(client, identity=7)
        static_frames = make_static_open_frames(identity=7, n=3)
        resp = _upload_frames(client, static_frames, require_liveness="false")
        assert resp.status_code == 200
        body = resp.json()
        assert body["verified"] is True
        assert body["liveness"] is None

    def test_blink_frames_with_expected_person(self, client: TestClient) -> None:
        _register(client, identity=7)
        blink_frames = make_blink_frames(identity=7)
        resp = _upload_frames(
            client, blink_frames, expected_person_id="EMP-001"
        )
        assert resp.status_code == 200
        assert resp.json()["person_id"] == "EMP-001"

    def test_blink_frames_wrong_expected_person(self, client: TestClient) -> None:
        _register(client, identity=7)
        blink_frames = make_blink_frames(identity=7)
        resp = _upload_frames(
            client, blink_frames, expected_person_id="EMP-999"
        )
        assert resp.status_code == 422
        assert resp.json()["error"]["code"] == "IDENTITY_NOT_MATCHED"

    def test_response_structure(self, client: TestClient) -> None:
        _register(client, identity=7)
        blink_frames = make_blink_frames(identity=7)
        resp = _upload_frames(client, blink_frames)
        body = resp.json()
        assert "verified" in body
        assert "person_id" in body
        assert "match_score" in body
        assert "threshold" in body
        assert "liveness" in body
        assert "candidates" in body
        assert isinstance(body["candidates"], list)
