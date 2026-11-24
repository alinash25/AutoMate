"""Fake-реалізації для тестів AI-функції: без мережі, без ключа, без квоти."""

from app.domain.errors import ProviderConfigurationError, ProviderUnavailableError


class FakeGeminiClient:
    """Підставляється замість `GoogleGenAiClient` у тестах провайдера."""

    def __init__(
        self,
        response: str = "",
        error: Exception | None = None,
        model: str = "fake-model",
    ):
        self.response = response
        self.error = error
        self.model = model
        self.calls: list[dict] = []

    async def generate_json(self, prompt: str, system_rules: str, schema: dict) -> str:
        self.calls.append({"prompt": prompt, "schema": schema})
        if self.error is not None:
            raise self.error
        return self.response


def unavailable_client() -> FakeGeminiClient:
    return FakeGeminiClient(error=ProviderUnavailableError())


def misconfigured_client() -> FakeGeminiClient:
    return FakeGeminiClient(
        error=ProviderConfigurationError("Доступ до моделі відхилено")
    )
