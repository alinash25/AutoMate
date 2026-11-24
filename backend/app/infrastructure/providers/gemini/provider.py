"""Провайдер розборів на основі генеративної моделі Gemini.

Складає три відокремлені кроки:

    підготовка даних   prompt.build_prompt()
    виклик моделі      GeminiClient.generate_json()
    перетворення       parser.parse_diagnosis()

Сам провайдер лише з'єднує їх і не містить ні тексту промпта, ні розбору JSON,
ні знання про SDK.
"""

from __future__ import annotations

from app.core.logging import get_logger
from app.domain.models import Diagnosis, ObdCode, VehicleContext
from app.infrastructure.providers.gemini.client import GeminiClient
from app.infrastructure.providers.gemini.parser import parse_diagnosis
from app.infrastructure.providers.gemini.prompt import (
    RESPONSE_SCHEMA,
    SYSTEM_RULES,
    build_prompt,
    describe_vehicle,
)

logger = get_logger()


class GeminiDiagnosticsProvider:
    """Реалізація `DiagnosticsProvider` на зовнішній генеративній моделі."""

    name = "gemini"

    def __init__(self, client: GeminiClient):
        self._client = client

    async def analyze(
        self,
        code: ObdCode,
        context: VehicleContext,
    ) -> Diagnosis | None:
        prompt = build_prompt(code, context)

        logger.info(
            "Запит до моделі %s: код=%s, контекст=%r",
            self._client.model,
            code.value,
            describe_vehicle(context) or "немає",
        )

        raw = await self._client.generate_json(
            prompt=prompt,
            system_rules=SYSTEM_RULES,
            schema=RESPONSE_SCHEMA,
        )

        diagnosis = parse_diagnosis(raw, code.value)

        if diagnosis is None:
            logger.info("Модель не дала придатного результату для коду %s", code.value)

        return diagnosis
