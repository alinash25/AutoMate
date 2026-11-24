"""Провайдер на генеративній моделі, з fake-клієнтом замість мережі."""

import asyncio
import json

from app.domain.models import ObdCode, Severity, VehicleContext
from app.infrastructure.providers.gemini.provider import GeminiDiagnosticsProvider
from tests.fakes import FakeGeminiClient

VALID_RESPONSE = json.dumps(
    {
        "problem": "Пропуски запалювання в першому циліндрі",
        "possible_causes": ["Свічка запалювання", "Котушка"],
        "severity": "medium",
        "recommendations": ["Перевірити свічку"],
        "needs_service": True,
    },
    ensure_ascii=False,
)


def analyze(client, code="P0301", context=None):
    provider = GeminiDiagnosticsProvider(client)
    return asyncio.run(provider.analyze(ObdCode(code), context or VehicleContext()))


def test_valid_model_response_becomes_diagnosis():
    diagnosis = analyze(FakeGeminiClient(response=VALID_RESPONSE))

    assert diagnosis is not None
    assert diagnosis.severity is Severity.MEDIUM
    assert diagnosis.source == "ai_model"


def test_vehicle_context_reaches_the_prompt():
    client = FakeGeminiClient(response=VALID_RESPONSE)

    analyze(client, context=VehicleContext(brand="Skoda", model="Octavia", year=2014))

    assert "Skoda Octavia 2014" in client.calls[0]["prompt"]


def test_prompt_contains_only_code_and_vehicle():
    """У зовнішній сервіс не йде нічого, крім коду і контексту автомобіля."""
    client = FakeGeminiClient(response=VALID_RESPONSE)

    analyze(client, context=VehicleContext(brand="Skoda"))

    prompt = client.calls[0]["prompt"]
    assert "P0301" in prompt
    assert "Skoda" in prompt
    assert len(prompt.splitlines()) <= 4


def test_schema_is_passed_to_model():
    client = FakeGeminiClient(response=VALID_RESPONSE)

    analyze(client)

    assert "severity" in client.calls[0]["schema"]["properties"]


def test_empty_model_response_gives_no_result():
    assert analyze(FakeGeminiClient(response="")) is None


def test_unusable_model_response_gives_no_result():
    unusable = json.dumps({"problem": "", "possible_causes": [], "severity": "medium",
                           "recommendations": [], "needs_service": True})

    assert analyze(FakeGeminiClient(response=unusable)) is None


def test_provider_does_not_swallow_client_errors():
    """Помилку клієнта обробляє сервіс або fallback, а не сам провайдер."""
    from app.domain.errors import ProviderUnavailableError

    client = FakeGeminiClient(error=ProviderUnavailableError())
    raised = False

    try:
        analyze(client)
    except ProviderUnavailableError:
        raised = True

    assert raised
