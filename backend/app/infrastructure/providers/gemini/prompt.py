"""Підготовка даних для моделі.

Перший з трьох відокремлених кроків AI-функції:
підготовка даних → виклик моделі → перетворення результату.

У модель передається лише те, що потрібно для задачі: код помилки та,
якщо користувач їх вказав, марка, модель і рік автомобіля. Жодних
персональних даних, VIN, номерних знаків чи історії запитів.
"""

from app.domain.models import ObdCode, VehicleContext

SYSTEM_RULES = """Ти автомобільний діагност. Тобі дають код помилки OBD-II.
Поясни українською, що означає цей код, простою мовою для водія без технічної підготовки.

Правила:
- Не вигадуй причину, якщо код не дає для неї підстав. Краще написати, що потрібна приладова діагностика.
- Не став діагноз конкретній деталі, якщо код указує лише на підсистему.
- severity: "low" поїздка можлива, "medium" треба перевірити найближчим часом,
  "high" є ризик пошкодити автомобіль, "unknown" за кодом визначити неможливо.
- needs_service: true, якщо без автосервісу не обійтися.
- Від 2 до 4 можливих причин, від 1 до 3 рекомендацій.
- Якщо код тобі невідомий або безглуздий, поверни порожній problem.
- Жодного тексту поза JSON."""

# Схема структурованої відповіді. Передається моделі разом з промптом,
# щоб відповідь приходила як JSON, а не як вільний текст.
RESPONSE_SCHEMA: dict = {
    "type": "object",
    "properties": {
        "problem": {"type": "string"},
        "possible_causes": {"type": "array", "items": {"type": "string"}},
        "severity": {
            "type": "string",
            "enum": ["low", "medium", "high", "unknown"],
        },
        "recommendations": {"type": "array", "items": {"type": "string"}},
        "needs_service": {"type": "boolean"},
    },
    "required": [
        "problem",
        "possible_causes",
        "severity",
        "recommendations",
        "needs_service",
    ],
}


def build_prompt(code: ObdCode, context: VehicleContext) -> str:
    """Збирає текст запиту до моделі з коду і необов'язкового контексту."""
    lines = [f"Код помилки: {code.value}"]

    vehicle = describe_vehicle(context)
    if vehicle:
        lines.append(f"Автомобіль: {vehicle}")
        lines.append(
            "Якщо для цього автомобіля цей код має відому особливість, згадай її. "
            "Якщо ні, не вигадуй."
        )
    else:
        lines.append("Автомобіль: не вказано. Відповідай узагальнено.")

    return "\n".join(lines)


def describe_vehicle(context: VehicleContext) -> str:
    """Безпечний короткий опис автомобіля або порожній рядок."""
    parts = [
        str(part).strip()
        for part in (context.brand, context.model, context.year)
        if part is not None and str(part).strip() != ""
    ]
    return " ".join(parts)
