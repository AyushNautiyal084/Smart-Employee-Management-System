"""Full lifecycle: register → recognize → verify blink → verify static."""

from __future__ import annotations

from fastapi.testclient import TestClient

from tests.fixtures.images import make_blink_frames, make_face_png, make_static_open_frames


def test_full_lifecycle(client: TestClient) -> None:
    # 1. Register EMP-001 with identity=7
    reg = client.post(
        "/api/v1/faces/register",
        data={"person_id": "EMP-001"},
        files={"image": ("f.png", make_face_png(identity=7), "image/png")},
    )
    assert reg.status_code == 201

    # 2. Match identity 7 → should hit EMP-001
    match_resp = client.post(
        "/api/v1/faces/match",
        files={"image": ("f.png", make_face_png(identity=7), "image/png")},
    )
    assert match_resp.json()["matched"] is True
    assert match_resp.json()["top_candidate"]["person_id"] == "EMP-001"

    # 3. Match identity 99 → should not match
    nomatch = client.post(
        "/api/v1/faces/match",
        files={"image": ("f.png", make_face_png(identity=99), "image/png")},
    )
    assert nomatch.json()["matched"] is False

    # 4. Verify with blink → live
    files = [("frames", (f"f{i}.png", b, "image/png")) for i, b in enumerate(make_blink_frames(7))]
    verify = client.post("/api/v1/attendance/verify", files=files)
    assert verify.status_code == 200
    assert verify.json()["liveness"]["verdict"] == "live"

    # 5. Verify with static open frames → spoof
    static = make_static_open_frames(identity=7, n=3)
    files2 = [("frames", (f"f{i}.png", b, "image/png")) for i, b in enumerate(static)]
    spoof = client.post("/api/v1/attendance/verify", files=files2)
    assert spoof.status_code == 422
    assert spoof.json()["error"]["code"] == "LIVENESS_FAILED"

    # 6. Delete
    del_resp = client.delete("/api/v1/faces/EMP-001")
    assert del_resp.json()["deleted"] is True
