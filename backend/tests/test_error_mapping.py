"""Перетворення доменних помилок на HTTP-статуси без stack trace."""

from app.api.error_handlers import status_for
from app.domain.errors import (
    DomainError,
    InvalidCodeError,
    ProviderTimeoutError,
    ProviderUnavailableError,
    UnknownCodeError,
)
from app.infrastructure.providers.mock_provider import MockDiagnosticsProvider


def test_status_mapping_is_explicit():
    assert status_for(InvalidCodeError()) == 422
    assert status_for(UnknownCodeError()) == 404
    assert status_for(ProviderUnavailableError()) == 503
    assert status_for(ProviderTimeoutError()) == 504
    assert status_for(DomainError()) == 500


def test_unavailable_provider_returns_503_without_internals(mock_client_factory):
    client = mock_client_factory(MockDiagnosticsProvider(fail=True))

    response = client.post("/analyze", json={"code": "P0301"})

    assert response.status_code == 503
    assert response.json()["detail"] == (
        "Сервіс аналізу тимчасово недоступний, спробуйте пізніше"
    )
    assert "Traceback" not in response.text


def test_unknown_code_returns_404(mock_client_factory):
    client = mock_client_factory(MockDiagnosticsProvider(unknown=True))

    response = client.post("/analyze", json={"code": "P9999"})

    assert response.status_code == 404
    assert response.json()["detail"] == "Для цього коду поки немає пояснення"


def test_broken_provider_returns_503_and_hides_message(mock_client_factory):
    class BrokenProvider:
        name = "broken"

        async def analyze(self, code, context):
            raise ValueError("SECRET_INTERNAL_DETAIL")

    client = mock_client_factory(BrokenProvider())

    response = client.post("/analyze", json={"code": "P0301"})

    assert response.status_code == 503
    assert "SECRET_INTERNAL_DETAIL" not in response.text


def test_mock_provider_replaces_real_one_without_touching_routes(mock_client_factory):
    """Заміна реалізації відбувається лише у composition root."""
    provider = MockDiagnosticsProvider()
    client = mock_client_factory(provider)

    response = client.post("/analyze", json={"code": "P0301"})

    assert response.status_code == 200
    assert response.json()["problem"] == "Тестовий розбір коду"
    assert provider.calls[0][0] == "P0301"
