"""Провайдер з резервним джерелом.

Спочатку питає основне джерело (генеративну модель), а якщо воно недоступне, звертається до
локальний довідник. Користувач отримує відповідь навіть тоді, коли зовнішній
сервіс не працює; поле `source` у відповіді показує, звідки вона взялася.

Окремо обробляється помилка конфігурації. Якщо ключ неправильний або тариф
не дозволяє виклик, повторювати запит немає сенсу: кожен такий виклик це
затримка для користувача і витрачена квота. Тому після першої
`ProviderConfigurationError` основне джерело вимикається до перезапуску
процесу, а в лог пишеться окреме попередження.
"""

from __future__ import annotations

from app.core.logging import get_logger
from app.domain.errors import ProviderConfigurationError, ProviderUnavailableError
from app.domain.interfaces import DiagnosticsProvider
from app.domain.models import Diagnosis, ObdCode, VehicleContext

logger = get_logger()


class FallbackDiagnosticsProvider:

    def __init__(
        self,
        primary: DiagnosticsProvider,
        fallback: DiagnosticsProvider,
    ):
        self._primary = primary
        self._fallback = fallback
        self._primary_disabled = False

    @property
    def name(self) -> str:
        if self._primary_disabled:
            return f"{self._fallback.name} (основне джерело {self._primary.name} вимкнено)"
        return f"{self._primary.name}+{self._fallback.name}"

    @property
    def primary_disabled(self) -> bool:
        return self._primary_disabled

    async def analyze(
        self,
        code: ObdCode,
        context: VehicleContext,
    ) -> Diagnosis | None:
        if self._primary_disabled:
            return await self._fallback.analyze(code, context)

        try:
            diagnosis = await self._primary.analyze(code, context)
        except ProviderConfigurationError as error:
            self._primary_disabled = True
            logger.error(
                "Провайдер %s вимкнено через помилку налаштування: %s. "
                "Подальші запити йдуть у %s без повторних спроб.",
                self._primary.name,
                error.message,
                self._fallback.name,
            )
            return await self._fallback.analyze(code, context)
        except ProviderUnavailableError as error:
            logger.warning(
                "Провайдер %s недоступний (%s), перехід на %s",
                self._primary.name,
                type(error).__name__,
                self._fallback.name,
            )
            return await self._fallback.analyze(code, context)

        if diagnosis is None:
            # Модель не дала придатного результату, тому пробуємо довідник,
            # бо для відомих кодів він точно має відповідь.
            logger.info(
                "Провайдер %s не дав результату для %s, перехід на %s",
                self._primary.name,
                code.value,
                self._fallback.name,
            )
            return await self._fallback.analyze(code, context)

        return diagnosis
