"""Attendance verification via multipart frame upload."""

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
        ("frames", (f"frame_{i}.png", fbytes, "image/png")) for i, fbytes in enumerate(frame_bytes)
    ]
    return client.post("/api/v1/attendance/verify", data=data, files=files)


class TestVerify:
    def test_blink_sequence_live(self, client: TestClient) -> None:
        _register(client, identity=7)
        body = _upload_frames(client, make_blink_frames(identity=7))
        assert body.status_code == 200
        resp = body.json()
        assert resp["verified"] is True
        assert resp["liveness"]["verdict"] == "live"

    def test_single_frame_undetermined(self, client: TestClient) -> None:
        _register(client, identity=7)
        body = _upload_frames(client, [make_face_png(identity=7)])
        assert body.status_code == 200
        assert body.json()["liveness"]["verdict"] == "undetermined"

    def test_spoof_all_open_422(self, client: TestClient) -> None:
        _register(client, identity=7)
        body = _upload_frames(client, make_static_open_frames(identity=7, n=3))
        assert body.status_code == 422
        assert body.json()["error"]["code"] == "LIVENESS_FAILED"

    def test_expected_person_id_mismatch_422(self, client: TestClient) -> None:
        _register(client, identity=7)
        body = _upload_frames(
            client,
            make_blink_frames(identity=7),
            expected_person_id="EMP-999",
        )
        assert body.status_code == 422
        assert body.json()["error"]["code"] == "IDENTITY_NOT_MATCHED"

    def test_empty_frames_422(self, client: TestClient) -> None:
        _register(client, identity=7)
        empty_frame = ("f.png", b"", "image/png")
        resp = client.post("/api/v1/attendance/verify", files=[("frames", empty_frame)])
        assert resp.status_code in (400, 422)
