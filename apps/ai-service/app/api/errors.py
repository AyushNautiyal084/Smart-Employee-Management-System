"""Exception handlers mapping domain/HTTP errors to the uniform JSON envelope."""

from __future__ import annotations

import logging

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

from app.utils.errors import AppError, ErrorEnvelope
from app.utils.logging import request_id_var

logger = logging.getLogger("sems.errors")


def _envelope_response(
    request: Request,
    *,
    code: str,
    message: str,
    status: int,
    details: dict | None = None,
) -> JSONResponse:
    body = ErrorEnvelope(
        code=code,
        message=message,
        status=status,
        request_id=request_id_var.get(),
        details=details,
    )
    return JSONResponse(
        status_code=status,
        content={"error": body.model_dump(exclude_none=True)},
    )


def register_exception_handlers(app: FastAPI) -> None:
    @app.exception_handler(AppError)
    async def _app_error(request: Request, exc: AppError) -> JSONResponse:
        return _envelope_response(
            request,
            code=exc.code,
            message=exc.message,
            status=exc.status_code,
            details=exc.details,
        )

    @app.exception_handler(RequestValidationError)
    async def _validation_error(request: Request, exc: RequestValidationError) -> JSONResponse:
        return _envelope_response(
            request,
            code="VALIDATION_ERROR",
            message="Request validation failed",
            status=422,
            details={"errors": exc.errors()},
        )

    @app.exception_handler(StarletteHTTPException)
    async def _http_error(request: Request, exc: StarletteHTTPException) -> JSONResponse:
        return _envelope_response(
            request,
            code="HTTP_ERROR",
            message=str(exc.detail),
            status=exc.status_code,
        )

    @app.exception_handler(Exception)
    async def _unhandled(request: Request, exc: Exception) -> JSONResponse:
        logger.exception("unhandled exception")
        return _envelope_response(
            request, code="INTERNAL_ERROR", message="Internal server error", status=500
        )
