"""Request-ID propagation and per-request structured logging."""

from __future__ import annotations

import logging
import time
import uuid

from starlette.middleware.base import BaseHTTPMiddleware, RequestResponseEndpoint
from starlette.requests import Request
from starlette.responses import Response

from app.utils.logging import request_id_var

logger = logging.getLogger("sems.request")


class RequestIDMiddleware(BaseHTTPMiddleware):
    """Reads or generates an ``X-Request-ID`` and echoes it on every response."""

    def __init__(self, app, *, request_id_header: str = "X-Request-ID") -> None:  # type: ignore[no-untyped-def]
        super().__init__(app)
        self._header = request_id_header

    async def dispatch(self, request: Request, call_next: RequestResponseEndpoint) -> Response:
        rid = request.headers.get(self._header) or uuid.uuid4().hex
        token = request_id_var.set(rid)
        start = time.perf_counter()
        status = 500
        try:
            response = await call_next(request)
            response.headers[self._header] = rid
            status = response.status_code
            return response
        finally:
            request_id_var.reset(token)
            duration_ms = (time.perf_counter() - start) * 1000
            logger.info(
                "request",
                extra={
                    "extra_fields": {
                        "method": request.method,
                        "path": request.url.path,
                        "status": status,
                        "duration_ms": round(duration_ms, 1),
                    }
                },
            )
