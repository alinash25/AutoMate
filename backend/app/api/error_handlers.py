"""Перетворення доменних помилок на HTTP-відповіді.

Єдине місце, де предметна область зустрічається зі статусами HTTP.
Внутрішні повідомлення і stack trace у відповідь не потрапляють.
"""

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.core.logging import get_logger
from app.domain.errors import (
    DomainError,
    InvalidCodeError,
    ProviderConfigurationError,
    ProviderTimeoutError,
    ProviderUnavailableError,
    UnknownCodeError,
)

logger = get_logger()

# Доменна помилка → HTTP-статус
STATUS_BY_ERROR: dict[type[DomainError], int] = {
    InvalidCodeError: 422,
    UnknownCodeError: 404,
    ProviderTimeoutError: 504,
    ProviderConfigurationError: 503,
    ProviderUnavailableError: 503,
}

DEFAULT_STATUS = 500
DEFAULT_MESSAGE = "Внутрішня помилка сервісу"


def status_for(error: DomainError) -> int:
    for error_type, status in STATUS_BY_ERROR.items():
        if isinstance(error, error_type):
            return status
    return DEFAULT_STATUS


def register_error_handlers(app: FastAPI) -> None:

    @app.exception_handler(DomainError)
    async def handle_domain_error(request: Request, error: DomainError) -> JSONResponse:
        request_id = getattr(request.state, "request_id", None)
        status = status_for(error)
        logger.info("Доменна помилка %s (status=%s, request_id=%s)", type(error).__name__, status, request_id)
        return JSONResponse(
            status_code=status,
            content={"detail": error.message, "request_id": request_id},
        )

    @app.exception_handler(Exception)
    async def handle_unexpected_error(request: Request, error: Exception) -> JSONResponse:
        request_id = getattr(request.state, "request_id", None)
        # Повний текст помилки йде лише в лог; користувач бачить нейтральне речення.
        logger.exception("Необроблена помилка (request_id=%s)", request_id)
        return JSONResponse(
            status_code=DEFAULT_STATUS,
            content={"detail": DEFAULT_MESSAGE, "request_id": request_id},
        )
