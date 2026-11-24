"""Composition root HTTP-шару: тут створюються сервіс і провайдер."""

from functools import lru_cache

from fastapi import Depends, Request

from app.core.config import Settings, get_settings
from app.domain.interfaces import DiagnosticsProvider
from app.core.logging import get_logger
from app.infrastructure.providers.fallback_provider import FallbackDiagnosticsProvider
from app.infrastructure.providers.gemini.client import GoogleGenAiClient
from app.infrastructure.providers.gemini.provider import GeminiDiagnosticsProvider
from app.infrastructure.providers.local_provider import LocalKnowledgeBaseProvider
from app.infrastructure.providers.mock_provider import MockDiagnosticsProvider
from app.services.diagnostics_service import DiagnosticsService

logger = get_logger()


@lru_cache
def _build_provider(
    provider_name: str,
    gemini_api_key: str,
    gemini_model: str,
    gemini_temperature: float,
) -> DiagnosticsProvider:
    """Єдине місце, де вибирається реалізація провайдера.

    Кешується за значеннями конфігурації, тому провайдер (і разом з ним стан
    fallback) створюється один раз на процес.
    """
    local = LocalKnowledgeBaseProvider()

    if provider_name == "mock":
        return MockDiagnosticsProvider()

    if provider_name == "gemini":
        if not gemini_api_key:
            logger.warning(
                "AUTOMATE_PROVIDER=gemini, але AUTOMATE_GEMINI_API_KEY не задано, "
                "працюємо на локальному довіднику"
            )
            return local

        client = GoogleGenAiClient(
            api_key=gemini_api_key,
            model=gemini_model,
            temperature=gemini_temperature,
        )
        return FallbackDiagnosticsProvider(
            primary=GeminiDiagnosticsProvider(client),
            fallback=local,
        )

    return local


def get_app_settings(request: Request) -> Settings:
    """Налаштування беруться з застосунку, а не з глобального кешу.

    Раніше залежності читали `get_settings()` напряму, тому
    `create_app(settings)` з явними налаштуваннями не впливав на провайдера:
    у тестах і в кількох застосунках в одному процесі вибирався провайдер
    зі змінних середовища. Дефект FT-11, виправлено у лабораторній роботі 7.
    """
    settings = getattr(request.app.state, "settings", None)
    return settings if settings is not None else get_settings()


def get_provider(
    settings: Settings = Depends(get_app_settings),
) -> DiagnosticsProvider:
    return _build_provider(
        settings.provider,
        settings.gemini_api_key,
        settings.gemini_model,
        settings.gemini_temperature,
    )


def get_diagnostics_service(
    provider: DiagnosticsProvider = Depends(get_provider),
    settings: Settings = Depends(get_app_settings),
) -> DiagnosticsService:
    return DiagnosticsService(
        provider=provider,
        timeout_seconds=settings.provider_timeout_seconds,
    )


def get_request_id(request: Request) -> str | None:
    return getattr(request.state, "request_id", None)
