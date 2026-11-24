"""Тести прикладного сервісу: без HTTP, без реального провайдера."""

import asyncio

import pytest

from app.domain.errors import (
    InvalidCodeError,
    ProviderTimeoutError,
    ProviderUnavailableError,
    UnknownCodeError,
)
from app.domain.models import Diagnosis, ObdCode, Severity, VehicleContext
from app.infrastructure.providers.mock_provider import MockDiagnosticsProvider
from app.services.diagnostics_service import DiagnosticsService


@pytest.mark.parametrize("raw", ["", "   ", "P030", "X1234", "p03011"])
def test_invalid_code_does_not_reach_provider(raw):
    provider = MockDiagnosticsProvider()
    service = DiagnosticsService(provider)

    with pytest.raises(InvalidCodeError):
        asyncio.run(service.analyze(raw))

    assert provider.calls == []


def test_code_is_normalised_before_provider_call():
    provider = MockDiagnosticsProvider()
    service = DiagnosticsService(provider)

    asyncio.run(service.analyze("  p0301 "))

    assert provider.calls[0][0] == "P0301"


def test_vehicle_context_is_passed_to_provider():
    provider = MockDiagnosticsProvider()
    service = DiagnosticsService(provider)

    asyncio.run(
        service.analyze("P0301", VehicleContext(brand="Skoda", model="Octavia", year=2014))
    )

    assert provider.calls[0][1].brand == "Skoda"


def test_provider_result_is_returned_unchanged():
    expected = Diagnosis(
        code="P0301",
        problem="Очікуваний опис",
        possible_causes=["причина"],
        severity=Severity.HIGH,
        recommendations=["рекомендація"],
        needs_service=False,
    )
    service = DiagnosticsService(MockDiagnosticsProvider(diagnosis=expected))

    result = asyncio.run(service.analyze("P0301"))

    assert result == expected


def test_none_from_provider_becomes_unknown_code_error():
    service = DiagnosticsService(MockDiagnosticsProvider(unknown=True))

    with pytest.raises(UnknownCodeError):
        asyncio.run(service.analyze("P9999"))


def test_provider_failure_becomes_domain_error():
    service = DiagnosticsService(MockDiagnosticsProvider(fail=True))

    with pytest.raises(ProviderUnavailableError):
        asyncio.run(service.analyze("P0301"))


def test_unexpected_provider_exception_is_wrapped():
    class BrokenProvider:
        name = "broken"

        async def analyze(self, code, context):
            raise RuntimeError("деталі реалізації, які не повинні вийти назовні")

    service = DiagnosticsService(BrokenProvider())

    with pytest.raises(ProviderUnavailableError) as error:
        asyncio.run(service.analyze("P0301"))

    assert "деталі реалізації" not in str(error.value)


def test_slow_provider_is_cut_off_by_timeout():
    class SlowProvider:
        name = "slow"

        async def analyze(self, code, context):
            await asyncio.sleep(1)
            return None

    service = DiagnosticsService(SlowProvider(), timeout_seconds=0.05)

    with pytest.raises(ProviderTimeoutError):
        asyncio.run(service.analyze("P0301"))


def test_obd_code_exposes_subsystem_and_group():
    code = ObdCode("P0301")

    assert code.subsystem == "P"
    assert code.group == "3"
