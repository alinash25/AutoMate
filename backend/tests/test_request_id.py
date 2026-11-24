"""Наскрізний request_id: контрольне розширення варіанта Б."""


def test_response_contains_generated_request_id(client):
    response = client.post("/analyze", json={"code": "P0301"})

    body_id = response.json()["request_id"]
    header_id = response.headers["x-request-id"]

    assert body_id
    assert body_id == header_id


def test_client_request_id_is_preserved(client):
    response = client.post(
        "/analyze",
        json={"code": "P0301"},
        headers={"X-Request-ID": "mobile-0042"},
    )

    assert response.json()["request_id"] == "mobile-0042"
    assert response.headers["x-request-id"] == "mobile-0042"


def test_error_response_also_carries_request_id(client):
    response = client.post(
        "/analyze",
        json={"code": "X1234"},
        headers={"X-Request-ID": "mobile-0043"},
    )

    assert response.status_code == 422
    assert response.json()["request_id"] == "mobile-0043"


def test_two_requests_get_different_ids(client):
    first = client.post("/analyze", json={"code": "P0301"}).json()["request_id"]
    second = client.post("/analyze", json={"code": "P0301"}).json()["request_id"]

    assert first != second
