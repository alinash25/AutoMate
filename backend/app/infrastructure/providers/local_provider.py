"""Реальна реалізація провайдера: локальний довідник + евристика."""

from app.core.logging import get_logger
from app.domain.models import (
    Diagnosis,
    DiagnosisSource,
    ObdCode,
    Severity,
    VehicleContext,
)
from app.infrastructure.providers.knowledge_base import (
    KNOWN_ERRORS,
    POWERTRAIN_GROUPS,
    SUBSYSTEMS,
)

logger = get_logger()


class LocalKnowledgeBaseProvider:
    """Розбирає код за довідником, а невідомі коди за структурою коду."""

    name = "local"

    async def analyze(
        self,
        code: ObdCode,
        context: VehicleContext,
    ) -> Diagnosis | None:
        known = KNOWN_ERRORS.get(code.value)
        if known is not None:
            logger.debug("Код %s знайдено у довіднику", code.value)
            return Diagnosis(
                code=code.value,
                problem=known["problem"],
                possible_causes=list(known["possible_causes"]),
                severity=known["severity"],
                recommendations=list(known["recommendations"]),
                needs_service=known["needs_service"],
                source=DiagnosisSource.KNOWLEDGE_BASE.value,
            )

        return self._analyze_by_structure(code)

    def _analyze_by_structure(self, code: ObdCode) -> Diagnosis | None:
        subsystem = SUBSYSTEMS.get(code.subsystem)
        if subsystem is None:
            return None

        if code.subsystem == "P":
            group = POWERTRAIN_GROUPS.get(
                code.group, "загальна група несправностей двигуна"
            )
            problem = f"Несправність у підсистемі: {group}"
        else:
            problem = f"Несправність у підсистемі: {subsystem}"

        logger.debug("Код %s розібрано евристично", code.value)
        return Diagnosis(
            code=code.value,
            problem=problem,
            possible_causes=[
                "Точну причину за цим кодом визначити без приладової "
                "діагностики неможливо",
                "Можливі несправності датчика, виконавчого механізму "
                "або електричного ланцюга",
            ],
            severity=Severity.UNKNOWN,
            recommendations=[
                "Виконати повну діагностику сканером у автосервісі",
                "Зафіксувати, за яких умов з'являється помилка "
                "(холодний двигун, навантаження, швидкість)",
            ],
            needs_service=True,
            source=DiagnosisSource.CODE_STRUCTURE.value,
        )
