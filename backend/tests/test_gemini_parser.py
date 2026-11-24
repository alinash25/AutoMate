"""Перетворення відповіді моделі у доменну модель."""

import json

import pytest

from app.domain.models import Severity
from app.infrastructure.providers.gemini.parser import parse_diagnosis

VALID = {
    "problem": "Пропуски запалювання в першому циліндрі",
    "possible_causes": ["Свічка запалювання", "Котушка запалювання"],
    "severity": "medium",
    "recommendations": ["Перевірити свічку"],
    "needs_service": True,
}


def parse(payload, code="P0301"):
    raw = payload if isinstance(payload, str) else json.dumps(payload, ensure_ascii=False)
    return parse_diagnosis(raw, code)


def test_valid_response_becomes_diagnosis():
    diagnosis = parse(VALID)

    assert diagnosis is not None
    assert diagnosis.code == "P0301"
    assert diagnosis.severity is Severity.MEDIUM
    assert diagnosis.source == "ai_model"
    assert diagnosis.needs_service is True


@pytest.mark.parametrize("raw", ["", "   ", "не json", "[1, 2, 3]", "null"])
def test_broken_response_gives_no_result(raw):
    assert parse_diagnosis(raw, "P0301") is None


def test_empty_problem_means_model_does_not_know_the_code():
    assert parse({**VALID, "problem": "   "}) is None


def test_missing_causes_gives_no_result():
    assert parse({**VALID, "possible_causes": []}) is None


def test_missing_recommendations_gives_no_result():
    assert parse({**VALID, "recommendations": None}) is None


def test_unknown_severity_is_downgraded_not_rejected():
    diagnosis = parse({**VALID, "severity": "critical"})

    assert diagnosis is not None
    assert diagnosis.severity is Severity.UNKNOWN


def test_non_boolean_needs_service_defaults_to_true():
    diagnosis = parse({**VALID, "needs_service": "yes"})

    assert diagnosis is not None
    assert diagnosis.needs_service is True


def test_too_many_causes_are_cut_to_limit():
    diagnosis = parse({**VALID, "possible_causes": [f"причина {i}" for i in range(10)]})

    assert diagnosis is not None
    assert len(diagnosis.possible_causes) == 4


def test_long_text_is_truncated():
    diagnosis = parse({**VALID, "problem": "x" * 1000})

    assert diagnosis is not None
    assert len(diagnosis.problem) == 400


def test_empty_strings_in_lists_are_dropped():
    diagnosis = parse({**VALID, "possible_causes": ["Свічка", "", "   "]})

    assert diagnosis is not None
    assert diagnosis.possible_causes == ["Свічка"]
