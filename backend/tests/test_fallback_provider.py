"""Резервне джерело та поведінка при помилці налаштування."""

import asyncio
import json

from app.domain.models import ObdCode, VehicleContext
from app.infrastructure.providers.fallback_provider import FallbackDiagnosticsProvider
from app.infrastructure.providers.gemini.provider import GeminiDiagnosticsProvider
from app.infrastructure.providers.local_provider import LocalKnowledgeBaseProvider
from tests.fakes import FakeGeminiClient, misconfigured_client, unavailable_client

VALID_RESPONSE = json.dumps(
    {
        "problem": "Опис від моделі",
        "possible_causes": ["причина"],
        "severity": "high",
        "recommendations": ["рекомендація"],
        "needs_service": True,
    },
    ensure_ascii=False,
)


def build(client) -> FallbackDiagnosticsProvider:
    return FallbackDiagnosticsProvider(
        primary=GeminiDiagnosticsProvider(client),
        fallback=LocalKnowledgeBaseProvider(),
    )


def analyze(provider, code="P0301"):
    return asyncio.run(provider.analyze(ObdCode(code), VehicleContext()))


def test_successful_model_answer_is_used():
    diagnosis = analyze(build(FakeGeminiClient(response=VALID_RESPONSE)))

    assert diagnosis is not None
    assert diagnosis.source == "ai_model"
    assert diagnosis.problem == "Опис від моделі"


def test_unavailable_model_falls_back_to_knowledge_base():
    diagnosis = analyze(build(unavailable_client()))

    assert diagnosis is not None
    assert diagnosis.source == "knowledge_base"
    assert "першому циліндрі" in diagnosis.problem


def test_model_without_usable_result_falls_back():
    diagnosis = analyze(build(FakeGeminiClient(response="не json")))

    assert diagnosis is not None
    assert diagnosis.source == "knowledge_base"


def test_configuration_error_disables_primary_once():
    client = misconfigured_client()
    provider = build(client)

    first = analyze(provider)
    second = analyze(provider)
    third = analyze(provider)

    assert first is not None and first.source == "knowledge_base"
    assert second is not None and third is not None
    # Головне: після першої помилки налаштування модель більше не викликається.
    assert len(client.calls) == 1
    assert provider.primary_disabled is True


def test_temporary_failure_does_not_disable_primary():
    client = unavailable_client()
    provider = build(client)

    analyze(provider)
    analyze(provider)

    assert len(client.calls) == 2
    assert provider.primary_disabled is False


def test_unknown_code_returns_none_after_both_sources():
    """Код з невідомою підсистемою не дає результату ні там, ні там."""
    provider = build(FakeGeminiClient(response=""))

    assert asyncio.run(provider.analyze(ObdCode("Z0000"), VehicleContext())) is None


def test_name_reports_active_sources():
    provider = build(misconfigured_client())
    assert "gemini" in provider.name

    analyze(provider)
    assert "вимкнено" in provider.name
