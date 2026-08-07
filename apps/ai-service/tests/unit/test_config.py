"""Settings parsing and defaults."""

from __future__ import annotations

from app.config import Settings


def test_defaults() -> None:
    s = Settings(_env_file=None)
    assert s.embed_engine == "insightface"
    assert s.model_name == "buffalo_l"
    assert s.det_size == (640, 640)
    assert s.match_threshold == 0.5
    assert s.api_keys == []
    assert s.liveness_min_frames == 3
    assert s.onnx_providers == ["CPUExecutionProvider"]


def test_det_size_env_parsing(monkeypatch) -> None:
    monkeypatch.setenv("DET_SIZE", "320,224")
    assert Settings(_env_file=None).det_size == (320, 224)


def test_api_keys_csv(monkeypatch) -> None:
    monkeypatch.setenv("API_KEYS", "key-a,key-b, key-c")
    assert Settings(_env_file=None).api_keys == ["key-a", "key-b", "key-c"]


def test_api_keys_empty(monkeypatch) -> None:
    monkeypatch.setenv("API_KEYS", "")
    assert Settings(_env_file=None).api_keys == []


def test_providers_csv(monkeypatch) -> None:
    monkeypatch.setenv("ONNX_PROVIDERS", "CPUExecutionProvider,CoreMLExecutionProvider")
    s = Settings(_env_file=None)
    assert s.onnx_providers == ["CPUExecutionProvider", "CoreMLExecutionProvider"]


def test_boolean_env(monkeypatch) -> None:
    monkeypatch.setenv("LIVENESS_BLUR_CHECK", "false")
    monkeypatch.setenv("LOG_JSON", "false")
    s = Settings(_env_file=None)
    assert s.liveness_blur_check is False
    assert s.log_json is False
