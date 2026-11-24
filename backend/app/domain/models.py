"""Доменні моделі аналізу OBD-II кодів.

Ці класи не залежать ні від FastAPI, ні від Pydantic, ні від конкретного
джерела даних. Вони описують предметну область: код помилки, контекст
автомобіля і результат розбору.
"""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from enum import Enum

# Формат коду OBD-II за SAE J2012: літера підсистеми + чотири цифри.
OBD_CODE_PATTERN = re.compile(r"[PCBU][0-9]{4}")


class Severity(str, Enum):
    LOW = "low"
    MEDIUM = "medium"
    HIGH = "high"
    UNKNOWN = "unknown"


@dataclass(frozen=True)
class ObdCode:
    """Перевірений код OBD-II у нормалізованому вигляді."""

    value: str

    @staticmethod
    def is_valid(raw: str) -> bool:
        return bool(OBD_CODE_PATTERN.fullmatch(ObdCode.normalise(raw)))

    @staticmethod
    def normalise(raw: str) -> str:
        return (raw or "").strip().upper()

    @property
    def subsystem(self) -> str:
        return self.value[0]

    @property
    def group(self) -> str:
        return self.value[2]


@dataclass(frozen=True)
class VehicleContext:
    """Необов'язковий контекст автомобіля."""

    brand: str | None = None
    model: str | None = None
    year: int | None = None

    @property
    def is_empty(self) -> bool:
        return self.brand is None and self.model is None and self.year is None


class DiagnosisSource(str, Enum):
    """Звідки взявся розбір; показується користувачу замість confidence."""

    KNOWLEDGE_BASE = "knowledge_base"
    CODE_STRUCTURE = "code_structure"
    AI_MODEL = "ai_model"
    MOCK = "mock"


@dataclass(frozen=True)
class Diagnosis:
    """Результат розбору коду."""

    code: str
    problem: str
    possible_causes: list[str] = field(default_factory=list)
    severity: Severity = Severity.UNKNOWN
    recommendations: list[str] = field(default_factory=list)
    needs_service: bool = True
    source: str = DiagnosisSource.KNOWLEDGE_BASE.value
