"""Mock-провайдер для тестів і локальної розробки без реального джерела.

Має два режими: «успіх» і «помилка». Увімкнути його можна без зміни коду:
через `AUTOMATE_PROVIDER=mock` або `app.dependency_overrides` у тестах.
"""

from app.domain.errors import ProviderUnavailableError
from app.domain.models import (
    Diagnosis,
    DiagnosisSource,
    ObdCode,
    Severity,
    VehicleContext,
)


class MockDiagnosticsProvider:
    """Повертає заздалегідь визначений результат або підіймає помилку."""

    name = "mock"

    def __init__(
        self,
        fail: bool = False,
        unknown: bool = False,
        diagnosis: Diagnosis | None = None,
    ):
        self.fail = fail
        self.unknown = unknown
        self.diagnosis = diagnosis
        self.calls: list[tuple[str, VehicleContext]] = []

    async def analyze(
        self,
        code: ObdCode,
        context: VehicleContext,
    ) -> Diagnosis | None:
        self.calls.append((code.value, context))

        if self.fail:
            raise ProviderUnavailableError()

        if self.unknown:
            return None

        if self.diagnosis is not None:
            return self.diagnosis

        return Diagnosis(
            code=code.value,
            problem="Тестовий розбір коду",
            possible_causes=["Тестова причина"],
            severity=Severity.MEDIUM,
            recommendations=["Тестова рекомендація"],
            needs_service=True,
            source=DiagnosisSource.MOCK.value,
        )
