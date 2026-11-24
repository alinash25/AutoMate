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

    # Яке джерело розборів використовувати: local | mock
    provider: str = "local"

    # Обмеження часу очікування від джерела розборів, секунди
    provider_timeout_seconds: float = 10.0

    log_level: str = "INFO"

    app_title: str = "AutoMate API"
    app_version: str = "2.0.0"

    @staticmethod
    def from_env() -> "Settings":
        return Settings(
            provider=os.getenv("AUTOMATE_PROVIDER", "local").strip().lower(),
            provider_timeout_seconds=float(
                os.getenv("AUTOMATE_PROVIDER_TIMEOUT_SECONDS", "10")
            ),
            log_level=os.getenv("AUTOMATE_LOG_LEVEL", "INFO").strip().upper(),
        )


@lru_cache
def get_settings() -> Settings:
    """Налаштування читаються один раз за час життя процесу."""
    return Settings.from_env()
