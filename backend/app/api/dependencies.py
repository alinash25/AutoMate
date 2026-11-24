"""Composition root HTTP-шару: тут створюються сервіс і провайдер."""

from functools import lru_cache

from fastapi import Depends, Request

from app.core.config import Settings, get_settings
from app.domain.interfaces import DiagnosticsProvider
from app.infrastructure.providers.local_provider import LocalKnowledgeBaseProvider
from app.infrastructure.providers.mock_provider import MockDiagnosticsProvider
from app.services.diagnostics_service import DiagnosticsService


@lru_cache
def _build_provider(provider_name: str) -> DiagnosticsProvider:
    """Єдине місце, де вибирається реалізація провайдера."""
    if provider_name == "mock":
        return MockDiagnosticsProvider()
    return LocalKnowledgeBaseProvider()


def get_provider(settings: Settings = Depends(get_settings)) -> DiagnosticsProvider:
    return _build_provider(settings.provider)


def get_diagnostics_service(
    provider: DiagnosticsProvider = Depends(get_provider),
    settings: Settings = Depends(get_settings),
) -> DiagnosticsService:
    return DiagnosticsService(
        provider=provider,
        timeout_seconds=settings.provider_timeout_seconds,
    )


def get_request_id(request: Request) -> str | None:
    return getattr(request.state, "request_id", None)
