"""Централізована конфігурація backend.

Усі параметри читаються з environment variables (у локальній розробці
з файлу `.env`). У коді немає жодного захардкодженого ключа чи адреси.
"""

from __future__ import annotations

import os
from dataclasses import dataclass
from functools import lru_cache

from dotenv import load_dotenv

load_dotenv()


@dataclass(frozen=True)
class Settings:
    """Налаштування застосунку."""

    # Яке джерело розборів використовувати: local | gemini | mock
    provider: str = "local"

    # Обмеження часу очікування від джерела розборів, секунди
    provider_timeout_seconds: float = 10.0

    # Параметри зовнішньої моделі. Ключ читається лише з середовища
    # і ніколи не потрапляє ні в код, ні в репозиторій, ні в логи.
    gemini_api_key: str = ""
    gemini_model: str = "gemini-2.5-flash"
    gemini_temperature: float = 0.2

    log_level: str = "INFO"

    app_title: str = "AutoMate API"
    app_version: str = "3.0.0"

    @property
    def gemini_configured(self) -> bool:
        return bool(self.gemini_api_key)

    @staticmethod
    def from_env() -> "Settings":
        return Settings(
            provider=os.getenv("AUTOMATE_PROVIDER", "local").strip().lower(),
            provider_timeout_seconds=float(
                os.getenv("AUTOMATE_PROVIDER_TIMEOUT_SECONDS", "10")
            ),
            gemini_api_key=os.getenv("AUTOMATE_GEMINI_API_KEY", "").strip(),
            gemini_model=os.getenv(
                "AUTOMATE_GEMINI_MODEL", "gemini-2.5-flash"
            ).strip(),
            gemini_temperature=float(os.getenv("AUTOMATE_GEMINI_TEMPERATURE", "0.2")),
            log_level=os.getenv("AUTOMATE_LOG_LEVEL", "INFO").strip().upper(),
        )


@lru_cache
def get_settings() -> Settings:
    """Налаштування читаються один раз за час життя процесу."""
    return Settings.from_env()
