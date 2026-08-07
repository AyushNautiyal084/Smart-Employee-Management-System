"""Structured logging: JSON formatter, request-id context, and logger setup.

Only the stdlib ``logging`` module is used - no external dependency.
"""

from __future__ import annotations

import json
import logging
import sys
from contextvars import ContextVar
from datetime import UTC, datetime
from typing import Any

request_id_var: ContextVar[str] = ContextVar("request_id", default="-")

_PLAIN_FMT = "%(asctime)s %(levelname)s %(name)s %(message)s"


class JsonFormatter(logging.Formatter):
    """Emit one JSON object per log line, including the request id."""

    def format(self, record: logging.LogRecord) -> str:
        payload: dict[str, Any] = {
            "ts": datetime.now(UTC).isoformat(),
            "level": record.levelname,
            "logger": record.name,
            "message": record.getMessage(),
            "request_id": request_id_var.get(),
        }
        if record.exc_info:
            payload["exc_info"] = self.formatException(record.exc_info)
        if hasattr(record, "extra_fields"):
            payload.update(record.extra_fields)
        return json.dumps(payload, default=str)


def setup_logging(*, log_level: str = "INFO", log_json: bool = True) -> None:
    """Configure the root logger on stdout. Safe to call more than once."""
    root = logging.getLogger()
    root.setLevel(log_level.upper())
    handler = logging.StreamHandler(sys.stdout)
    handler.setFormatter(JsonFormatter() if log_json else logging.Formatter(_PLAIN_FMT))
    root.handlers.clear()
    root.addHandler(handler)
    # uvicorn.access duplicates our request logging; keep the noise down.
    logging.getLogger("uvicorn.access").setLevel(logging.WARNING)
