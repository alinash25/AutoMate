"""Виклик моделі.

Другий з трьох кроків AI-функції. Конкретний SDK існує лише в цьому файлі:
провайдер працює з протоколом [GeminiClient], тому в тестах підставляється
fake без мережі й без ключа.
"""

from __future__ import annotations

from typing import Protocol

from app.core.logging import get_logger
from app.domain.errors import ProviderConfigurationError, ProviderUnavailableError

logger = get_logger()


class GeminiClient(Protocol):
    """Мінімальний контракт: промпт і схема на вхід, текст JSON на вихід."""

    model: str

    async def generate_json(self, prompt: str, system_rules: str, schema: dict) -> str:
        ...


class GoogleGenAiClient:
    """Реальний клієнт Gemini Developer API через пакет `google-genai`."""

    def __init__(self, api_key: str, model: str, temperature: float = 0.2):
        if not api_key:
            # Помилка конфігурації, а не збій сервісу: повторювати запит немає сенсу.
            raise ProviderConfigurationError(
                "Не задано AUTOMATE_GEMINI_API_KEY, провайдер Gemini недоступний"
            )

        try:
            from google import genai
        except ImportError as error:
            raise ProviderConfigurationError(
                "Пакет google-genai не встановлено: pip install -r requirements.txt"
            ) from error

        self._genai = genai
        self._client = genai.Client(api_key=api_key)
        self.model = model
        self._temperature = temperature

    async def generate_json(self, prompt: str, system_rules: str, schema: dict) -> str:
        from google.genai import types

        config = types.GenerateContentConfig(
            system_instruction=system_rules,
            response_mime_type="application/json",
            response_schema=schema,
            temperature=self._temperature,
        )

        try:
            response = await self._client.aio.models.generate_content(
                model=self.model,
                contents=prompt,
                config=config,
            )
        except Exception as error:
            message = str(error).lower()
            # Помилки доступу й конфігурації відрізняються від тимчасового збою:
            # їх не має сенсу повторювати, інакше кожен запит витрачає квоту
            # на заздалегідь безнадійний виклик.
            if any(marker in message for marker in ("api key", "permission", "unauthenticated", "403", "401")):
                raise ProviderConfigurationError(
                    "Доступ до моделі відхилено: перевірте ключ і тариф проєкту"
                ) from error
            raise ProviderUnavailableError() from error

        text = getattr(response, "text", None)
        if not text:
            logger.warning("Модель %s повернула порожню відповідь", self.model)
            return ""
        return text
