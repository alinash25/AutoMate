"""Тести реального провайдера: довідник і евристичний розбір."""

import asyncio

import pytest

from app.domain.models import ObdCode, Severity, VehicleContext
from app.infrastructure.providers.local_provider import LocalKnowledgeBaseProvider

provider = LocalKnowledgeBaseProvider()


def analyze(code: str):
    return asyncio.run(provider.analyze(ObdCode(code), VehicleContext()))


def test_known_code_comes_from_knowledge_base():
    diagnosis = analyze("P0300")

    assert diagnosis is not None
    assert diagnosis.severity is Severity.HIGH
    assert "пропуски запалювання" in diagnosis.problem.lower()


@pytest.mark.parametrize(
    "code,expected_group",
    [
        ("P0133", "система подачі палива та повітря"),
        ("P0350", "система запалювання"),
        ("P0430", "система зниження токсичності"),
        ("P0705", "трансмісія"),
    ],
)
def test_unknown_powertrain_code_is_resolved_by_group(code, expected_group):
    diagnosis = analyze(code)

    assert diagnosis is not None
    assert expected_group in diagnosis.problem
    assert diagnosis.severity is Severity.UNKNOWN


@pytest.mark.parametrize(
    "code,expected_subsystem",
    [
        ("U0100", "мережа обміну даними"),
        ("B1234", "кузовна електроніка"),
        ("C0035", "шасі"),
    ],
)
def test_non_powertrain_code_is_resolved_by_subsystem(code, expected_subsystem):
    diagnosis = analyze(code)

    assert diagnosis is not None
    assert expected_subsystem in diagnosis.problem


def test_heuristic_never_invents_specific_cause():
    diagnosis = analyze("P0133")

    assert diagnosis is not None
    joined = " ".join(diagnosis.possible_causes).lower()
    assert "неможливо" in joined
    assert diagnosis.needs_service is True
