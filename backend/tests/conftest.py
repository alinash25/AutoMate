import sys
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.api.app_factory import create_app  # noqa: E402
from app.api.dependencies import get_diagnostics_service  # noqa: E402
from app.core.config import Settings  # noqa: E402
from app.infrastructure.providers.mock_provider import MockDiagnosticsProvider  # noqa: E402
from app.services.diagnostics_service import DiagnosticsService  # noqa: E402


@pytest.fixture
def settings() -> Settings:
    return Settings(provider="local", provider_timeout_seconds=5.0, log_level="WARNING")


@pytest.fixture
def app(settings):
    return create_app(settings)


@pytest.fixture
def client(app) -> TestClient:
    """Клієнт із реальним (локальним) провайдером."""
    return TestClient(app)


@pytest.fixture
def mock_client_factory(app):
    """Фабрика клієнта з підміненим провайдером через dependency_overrides."""

    def build(provider: MockDiagnosticsProvider, timeout_seconds: float = 5.0) -> TestClient:
        app.dependency_overrides[get_diagnostics_service] = lambda: DiagnosticsService(
            provider=provider, timeout_seconds=timeout_seconds
        )
        return TestClient(app, raise_server_exceptions=False)

    yield build
    app.dependency_overrides.clear()
