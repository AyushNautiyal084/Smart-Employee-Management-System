"""Application settings, loaded from environment variables or an optional .env file."""

from __future__ import annotations

from pydantic import field_validator
from pydantic_settings import BaseSettings, EnvSettingsSource, SettingsConfigDict


class _CsvEnvSource(EnvSettingsSource):
    """Env source that skips JSON decoding for string-parsed fields.

    pydantic-settings treats ``list``/``tuple`` annotations as complex types and
    attempts ``json.loads`` on the raw env value before any field validator runs.
    For fields we parse ourselves (CSV lists, "640,640" tuples), pass the raw
    string straight through and let the field validators do the parsing.
    """

    _RAW_STRING_FIELDS = frozenset({"api_keys", "onnx_providers", "cors_origins", "det_size"})

    def prepare_field_value(  # type: ignore[override]
        self, field_name: str, field, value, value_is_complex: bool
    ) -> object:
        if field_name in self._RAW_STRING_FIELDS and isinstance(value, str):
            return value  # raw string — let our field_validator parse it
        return super().prepare_field_value(field_name, field, value, value_is_complex)


class Settings(BaseSettings):
    """Runtime configuration. Every field maps to an env var (see .env.example)."""

    model_config = SettingsConfigDict(
        env_file=".env",
        extra="ignore",
        case_sensitive=False,
    )

    @classmethod
    def settings_customise_sources(  # type: ignore[override]
        cls, settings_cls, init_settings, env_settings, dotenv_settings, file_secret_settings
    ):
        return (
            init_settings,
            _CsvEnvSource(settings_cls),
            dotenv_settings,
            file_secret_settings,
        )

    # ---- App ------------------------------------------------------------------
    app_name: str = "SEMS AI Face Service"
    app_version: str = "1.0.0"
    environment: str = "development"  # ENVIRONMENT
    debug: bool = False  # DEBUG
    log_level: str = "INFO"  # LOG_LEVEL
    log_json: bool = True  # LOG_JSON

    # ---- Server ---------------------------------------------------------------
    host: str = "0.0.0.0"  # HOST
    port: int = 8000  # PORT
    max_image_bytes: int = 10_000_000  # MAX_IMAGE_BYTES (per uploaded file)
    max_frames: int = 16  # MAX_FRAMES (verify sequence length cap)

    # ---- Engine ---------------------------------------------------------------
    embed_engine: str = "insightface"  # EMBED_ENGINE ("insightface" | "fake")
    models_dir: str = "/app/models"  # MODELS_DIR
    model_name: str = "buffalo_l"  # MODEL_NAME
    det_size: tuple[int, int] = (640, 640)  # DET_SIZE ("640,640") - never None
    det_threshold: float = 0.5  # DET_THRESHOLD
    onnx_providers: list[str] = ["CPUExecutionProvider"]  # ONNX_PROVIDERS

    # ---- Storage --------------------------------------------------------------
    storage_backend: str = "json"  # STORAGE_BACKEND ("json" | future "redis" | "pgvector")
    storage_path: str = "data/faces.json"  # STORAGE_PATH
    embedding_dim: int = 512  # EMBEDDING_DIM
    match_threshold: float = 0.5  # MATCH_THRESHOLD (cosine similarity)
    max_candidates: int = 5  # MAX_CANDIDATES

    # ---- Liveness / anti-spoof -------------------------------------------------
    liveness_enabled: bool = True  # LIVENESS_ENABLED
    liveness_min_frames: int = 3  # LIVENESS_MIN_FRAMES
    liveness_ear_threshold: float = 0.23  # LIVENESS_EAR_THRESHOLD (closed)
    liveness_ear_recovery: float = 0.26  # LIVENESS_EAR_RECOVERY (open)
    liveness_min_closed_frames: int = 1  # LIVENESS_MIN_CLOSED_FRAMES
    liveness_min_eye_distance: float = 8.0  # LIVENESS_MIN_EYE_DISTANCE (px)
    liveness_min_blur_variance: float = 100.0  # LIVENESS_MIN_BLUR_VARIANCE (Laplacian var floor)
    liveness_min_face_size: int = 40  # LIVENESS_MIN_FACE_SIZE (bbox px)
    liveness_blur_check: bool = True  # LIVENESS_BLUR_CHECK
    liveness_face_size_check: bool = True  # LIVENESS_FACE_SIZE_CHECK

    # ---- Auth --------------------------------------------------------------
    # Empty list disables API-key auth entirely. Health endpoints are never protected.
    api_keys: list[str] = []  # API_KEYS (comma-separated)
    api_key_header: str = "X-API-Key"  # API_KEY_HEADER
    request_id_header: str = "X-Request-ID"  # REQUEST_ID_HEADER

    # ---- Reserved (docker-compose provides; unused by the json backend) ---------
    database_url: str | None = None  # DATABASE_URL
    redis_url: str | None = None  # REDIS_URL
    cors_origins: list[str] = []  # CORS_ORIGINS

    @field_validator("det_size", mode="before")
    @classmethod
    def _parse_det_size(cls, value: object) -> object:
        if isinstance(value, str):
            x, y = value.split(",")
            return (int(x), int(y))
        return value

    @field_validator("api_keys", "onnx_providers", "cors_origins", mode="before")
    @classmethod
    def _parse_csv_list(cls, value: object) -> object:
        # pydantic-settings would otherwise JSON-decode complex-typed env vars.
        if isinstance(value, str):
            value = value.strip()
            return [item.strip() for item in value.split(",") if item.strip()] if value else []
        return value
