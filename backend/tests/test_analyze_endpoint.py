"""Контракт `POST /analyze`: захист від регресії сценарію лаб. 2-4."""

import pytest

RESPONSE_FIELDS = {
    "code",
    "problem",
    "possible_causes",
    "severity",
    "recommendations",
    "needs_service",
    "source",
    "request_id",
}


def test_health_reports_active_provider(client):
    response = client.get("/health")
    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ok"
    assert body["provider"] == "local"


def test_known_code_returns_full_contract(client):
    response = client.post("/analyze", json={"code": "P0301"})
    assert response.status_code == 200
    body = response.json()
    assert set(body) == RESPONSE_FIELDS
    assert body["code"] == "P0301"
    assert body["severity"] == "medium"
    assert body["needs_service"] is True
    assert body["source"] == "knowledge_base"
    assert len(body["possible_causes"]) >= 1


def test_lowercase_code_is_normalised(client):
    response = client.post("/analyze", json={"code": " p0128 "})
    assert response.status_code == 200
    assert response.json()["code"] == "P0128"


def test_unknown_but_valid_code_falls_back_to_heuristic(client):
    response = client.post("/analyze", json={"code": "P0133"})
    assert response.status_code == 200
    body = response.json()
    assert body["severity"] == "unknown"
    assert body["source"] == "code_structure"


@pytest.mark.parametrize("code", ["", "P030", "X1234", "   ", "P03011"])
def test_invalid_code_is_rejected(client, code):
    response = client.post("/analyze", json={"code": code})
    assert response.status_code == 422
    assert response.json()["detail"] == "Некоректний формат OBD-II коду"


def test_vehicle_context_is_accepted_and_ignored(client):
    with_context = client.post(
        "/analyze",
        json={"code": "P0301", "brand": "Skoda", "model": "Octavia", "year": 2014},
    ).json()
    without_context = client.post("/analyze", json={"code": "P0301"}).json()

    assert with_context["problem"] == without_context["problem"]


def test_error_body_has_no_stack_trace(client):
    response = client.post("/analyze", json={"code": "X1234"})
    assert "Traceback" not in response.text


def test_explicit_settings_select_provider():
    """create_app(settings) справді визначає провайдера (дефект FT-11)."""
    from fastapi.testclient import TestClient

    from app.api.app_factory import create_app
    from app.core.config import Settings

    mock_app = create_app(Settings(provider="mock", log_level="WARNING"))

    with TestClient(mock_app) as mock_client:
        assert mock_client.get("/health").json()["provider"] == "mock"
        body = mock_client.post("/analyze", json={"code": "P0301"}).json()
        assert body["source"] == "mock"
