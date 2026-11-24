"""Контрольні тести контракту /analyze: захист від регресії сценарію лаб. 2."""

import sys
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from main import app  # noqa: E402

client = TestClient(app)

RESPONSE_FIELDS = {
    "code",
    "problem",
    "possible_causes",
    "severity",
    "recommendations",
    "needs_service",
}


def test_health_available():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_known_code_returns_full_contract():
    response = client.post("/analyze", json={"code": "P0301"})
    assert response.status_code == 200
    body = response.json()
    assert set(body) == RESPONSE_FIELDS
    assert body["code"] == "P0301"
    assert body["severity"] == "medium"
    assert body["needs_service"] is True
    assert len(body["possible_causes"]) >= 1


def test_lowercase_code_is_normalised():
    response = client.post("/analyze", json={"code": "p0128"})
    assert response.status_code == 200
    assert response.json()["code"] == "P0128"


def test_unknown_but_valid_code_falls_back_to_heuristic():
    response = client.post("/analyze", json={"code": "P0133"})
    assert response.status_code == 200
    body = response.json()
    assert body["severity"] == "unknown"
    assert set(body) == RESPONSE_FIELDS


@pytest.mark.parametrize("code", ["", "P030", "X1234", "   ", "P03011"])
def test_invalid_code_is_rejected(code):
    response = client.post("/analyze", json={"code": code})
    assert response.status_code == 422


def test_error_body_has_no_stack_trace():
    response = client.post("/analyze", json={"code": "X1234"})
    detail = response.json()["detail"]
    assert "Traceback" not in str(detail)
