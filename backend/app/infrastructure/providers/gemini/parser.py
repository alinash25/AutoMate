"""Перетворення результату.

Третій з трьох кроків AI-функції. Відповідь моделі це дані, а не істина:
перед тим як стати `Diagnosis`, вона перевіряється на структуру та межі.
Якщо перевірку не пройдено, повертається None, тобто «немає придатного результату».
"""

from __future__ import annotations

import json

from app.core.logging import get_logger
from app.domain.models import Diagnosis, Severity

logger = get_logger()

MAX_CAUSES = 4
MAX_RECOMMENDATIONS = 3
MAX_TEXT_LENGTH = 400
ALLOWED_SEVERITY = {s.value for s in Severity}


def parse_diagnosis(raw: str, code: str) -> Diagnosis | None:
    """Розбирає JSON-відповідь моделі у доменну модель або повертає None."""
    if not raw or not raw.strip():
        logger.info("Порожня відповідь моделі для коду %s", code)
        return None

    try:
        payload = json.loads(raw)
    except json.JSONDecodeError:
        logger.info("Відповідь моделі для коду %s не є коректним JSON", code)
        return None

    if not isinstance(payload, dict):
        logger.info("Відповідь моделі для коду %s не є об'єктом", code)
        return None

    problem = _clean_text(payload.get("problem"))
    if not problem:
        # Модель сама повідомила, що код їй невідомий.
        logger.info("Модель не дала опису проблеми для коду %s", code)
        return None

    causes = _clean_list(payload.get("possible_causes"), MAX_CAUSES)
    recommendations = _clean_list(payload.get("recommendations"), MAX_RECOMMENDATIONS)

    if not causes or not recommendations:
        logger.info("Неповна відповідь моделі для коду %s", code)
        return None

    severity_raw = str(payload.get("severity", "")).strip().lower()
    if severity_raw not in ALLOWED_SEVERITY:
        logger.info(
            "Модель повернула невідомий severity %r для коду %s", severity_raw, code
        )
        severity_raw = Severity.UNKNOWN.value

    needs_service = payload.get("needs_service")
    if not isinstance(needs_service, bool):
        # Безпечніше припустити, що сервіс потрібен.
        needs_service = True

    return Diagnosis(
        code=code,
        problem=problem,
        possible_causes=causes,
        severity=Severity(severity_raw),
        recommendations=recommendations,
        needs_service=needs_service,
        source="ai_model",
    )


def _clean_text(value) -> str:
    if not isinstance(value, str):
        return ""
    return value.strip()[:MAX_TEXT_LENGTH]


def _clean_list(value, limit: int) -> list[str]:
    if not isinstance(value, list):
        return []
    cleaned = [_clean_text(item) for item in value]
    return [item for item in cleaned if item][:limit]
