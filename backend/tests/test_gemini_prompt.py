"""Підготовка даних для моделі: що саме у промпті."""

from app.domain.models import ObdCode, VehicleContext
from app.infrastructure.providers.gemini.prompt import (
    RESPONSE_SCHEMA,
    build_prompt,
    describe_vehicle,
)


def test_prompt_contains_code():
    prompt = build_prompt(ObdCode("P0301"), VehicleContext())

    assert "P0301" in prompt


def test_prompt_without_context_asks_for_general_answer():
    prompt = build_prompt(ObdCode("P0301"), VehicleContext())

    assert "не вказано" in prompt


def test_prompt_includes_vehicle_when_given():
    prompt = build_prompt(
        ObdCode("P0301"), VehicleContext(brand="Skoda", model="Octavia", year=2014)
    )

    assert "Skoda Octavia 2014" in prompt


def test_partial_vehicle_context_is_handled():
    assert describe_vehicle(VehicleContext(brand="Skoda")) == "Skoda"
    assert describe_vehicle(VehicleContext(year=2014)) == "2014"
    assert describe_vehicle(VehicleContext(brand="  ")) == ""
    assert describe_vehicle(VehicleContext()) == ""


def test_schema_requires_all_result_fields():
    assert set(RESPONSE_SCHEMA["required"]) == {
        "problem",
        "possible_causes",
        "severity",
        "recommendations",
        "needs_service",
    }
    assert RESPONSE_SCHEMA["properties"]["severity"]["enum"] == [
        "low",
        "medium",
        "high",
        "unknown",
    ]
