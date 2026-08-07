"""Detect, embed, align, match endpoints."""

from __future__ import annotations

import cv2
import numpy as np
from fastapi.testclient import TestClient

from tests.fixtures.images import make_face_png


def _upload_image(client: TestClient, identity: int = 7):
    return client.post(
        "/api/v1/faces/detect",
        files={"image": ("face.png", make_face_png(identity=identity), "image/png")},
    )


class TestDetect:
    def test_detect_response_shape(self, client: TestClient) -> None:
        body = _upload_image(client, identity=10).json()
        assert "faces" in body
        assert body["image_width"] == 224
        assert body["image_height"] == 224
        face = body["faces"][0]
        assert "bbox" in face and "confidence" in face

    def test_detect_with_embedding(self, client: TestClient) -> None:
        resp = client.post(
            "/api/v1/faces/detect",
            data={"include_embedding": "true"},
            files={"image": ("f.png", make_face_png(identity=5), "image/png")},
        )
        face = resp.json()["faces"][0]
        assert len(face["embedding"]) == 512


class TestEmbed:
    def test_embed_response(self, client: TestClient) -> None:
        resp = client.post(
            "/api/v1/faces/embed",
            files={"image": ("f.png", make_face_png(identity=3), "image/png")},
        )
        body = resp.json()
        assert len(body["embedding"]) == 512
        assert body["dim"] == 512
        assert body["det_score"] > 0


class TestAlign:
    def test_align_returns_png_112x112(self, client: TestClient) -> None:
        resp = client.post(
            "/api/v1/faces/align",
            files={"image": ("f.png", make_face_png(identity=3), "image/png")},
        )
        assert resp.status_code == 200
        assert resp.headers["content-type"] == "image/png"
        buf = np.frombuffer(resp.content, np.uint8)
        img = cv2.imdecode(buf, cv2.IMREAD_COLOR)
        assert img.shape == (112, 112, 3)


class TestMatch:
    def test_match_found(self, client: TestClient) -> None:
        client.post(
            "/api/v1/faces/register",
            data={"person_id": "EMP-001"},
            files={"image": ("f.png", make_face_png(identity=7), "image/png")},
        )
        resp = client.post(
            "/api/v1/faces/match",
            files={"image": ("f.png", make_face_png(identity=7), "image/png")},
        )
        body = resp.json()
        assert body["matched"] is True
        assert body["top_candidate"]["person_id"] == "EMP-001"

    def test_match_empty_gallery_404(self, client: TestClient) -> None:
        resp = client.post(
            "/api/v1/faces/match",
            files={"image": ("f.png", make_face_png(identity=1), "image/png")},
        )
        assert resp.status_code == 404
