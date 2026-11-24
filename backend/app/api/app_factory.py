"""Створення застосунку FastAPI."""

from fastapi import FastAPI

from app.api.error_handlers import register_error_handlers
from app.api.middleware import RequestIdMiddleware
from app.api.routes import diagnostics, health
from app.core.config import Settings, get_settings
from app.core.logging import configure_logging


def create_app(settings: Settings | None = None) -> FastAPI:
    settings = settings or get_settings()
    logger = configure_logging(settings)

    app = FastAPI(
        title=settings.app_title,
        description="Backend для аналізу OBD-II кодів помилок",
        version=settings.app_version,
    )

    # Налаштування доступні залежностям через app.state, тому
    # create_app(settings) справді визначає провайдера цього застосунку.
    app.state.settings = settings

    app.add_middleware(RequestIdMiddleware)
    register_error_handlers(app)

    app.include_router(health.router)
    app.include_router(diagnostics.router)

    logger.info(
        "Застосунок створено: provider=%s, timeout=%ss",
        settings.provider,
        settings.provider_timeout_seconds,
    )
    return app
