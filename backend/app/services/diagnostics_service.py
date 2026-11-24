"""Прикладний сценарій аналізу OBD-II коду.

Сервіс не знає про HTTP і не залежить від конкретного джерела розборів:
він отримує реалізацію `DiagnosticsProvider` ззовні, через конструктор.
"""

from __future__ import annotations

import asyncio

from app.core.logging import get_logger
from app.domain.errors import (
    InvalidCodeError,
    ProviderTimeoutError,
    ProviderUnavailableError,
    UnknownCodeError,
)
from app.domain.interfaces import DiagnosticsProvider
from app.domain.models import Diagnosis, ObdCode, VehicleContext

logger = get_logger()


class DiagnosticsService:
    def __init__(
        self,
        provider: DiagnosticsProvider,
        timeout_seconds: float = 10.0,
    ):
        self._provider = provider
        self._timeout_seconds = timeout_seconds

    async def analyze(
        self,
        raw_code: str,
        context: VehicleContext | None = None,
    ) -> Diagnosis:
        """Виконує сценарій: нормалізація → валідація → розбір.

        Підіймає `InvalidCodeError`, `UnknownCodeError`,
        `ProviderUnavailableError` або `ProviderTimeoutError`.
        """
        normalised = ObdCode.normalise(raw_code)

        if not ObdCode.is_valid(normalised):
            logger.info("Відхилено запит з некоректним кодом: %r", raw_code)
            raise InvalidCodeError()

        code = ObdCode(normalised)
        vehicle = context or VehicleContext()

        try:
            diagnosis = await asyncio.wait_for(
                self._provider.analyze(code, vehicle),
                timeout=self._timeout_seconds,
            )
        except asyncio.TimeoutError as error:
            logger.warning(
                "Провайдер %s не відповів за %s с",
                self._provider.name,
                self._timeout_seconds,
            )
            raise ProviderTimeoutError() from error
        except ProviderUnavailableError:
            raise
        except Exception as error:
            # Технічна помилка провайдера не повинна виходити за межі сервісу
            # у вигляді внутрішнього виключення.
            logger.exception("Провайдер %s завершився помилкою", self._provider.name)
            raise ProviderUnavailableError() from error

        if diagnosis is None:
            logger.info("Код %s не вдалося інтерпретувати", code.value)
            raise UnknownCodeError()

        logger.info(
            "Оброблено код %s провайдером %s (severity=%s)",
            code.value,
            self._provider.name,
            diagnosis.severity.value,
        )
        return diagnosis
