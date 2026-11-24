"""Контракти зовнішніх залежностей прикладного шару."""

from typing import Protocol, runtime_checkable

from app.domain.models import Diagnosis, ObdCode, VehicleContext


@runtime_checkable
class DiagnosticsProvider(Protocol):
    """Джерело розбору OBD-II коду.

    Реалізації: локальний довідник, mock для тестів, зовнішня модель.
    Прикладний сервіс працює лише з цим контрактом і не знає, яка саме
    реалізація підставлена.
    """

    name: str

    async def analyze(
        self,
        code: ObdCode,
        context: VehicleContext,
    ) -> Diagnosis | None:
        """Повертає розбір коду або None, якщо код не піддається інтерпретації.

        Підіймає `ProviderUnavailableError`, якщо джерело недоступне.
        """
        ...
