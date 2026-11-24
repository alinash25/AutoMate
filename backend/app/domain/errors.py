"""Доменні помилки.

Прикладна логіка не знає про HTTP: вона підіймає ці помилки, а шар API
перетворює їх на відповіді зі статусами (див. `app/api/error_handlers.py`).
"""


class DomainError(Exception):
    """Базова помилка предметної області."""

    message = "Неочікувана помилка обробки запиту"

    def __init__(self, message: str | None = None):
        super().__init__(message or self.message)
        self.message = message or self.message


class InvalidCodeError(DomainError):
    """Код не відповідає формату OBD-II."""

    message = "Некоректний формат OBD-II коду"


class UnknownCodeError(DomainError):
    """Код коректний, але інтерпретувати його неможливо."""

    message = "Для цього коду поки немає пояснення"


class ProviderUnavailableError(DomainError):
    """Джерело розборів недоступне або повернуло помилку."""

    message = "Сервіс аналізу тимчасово недоступний, спробуйте пізніше"


class ProviderTimeoutError(ProviderUnavailableError):
    """Джерело розборів не відповіло за відведений час."""

    message = "Сервіс аналізу не відповів вчасно, спробуйте пізніше"


class ProviderConfigurationError(DomainError):
    """Джерело розборів налаштоване неправильно.

    Відрізняється від `ProviderUnavailableError` тим, що повторювати запит
    немає сенсу: без зміни конфігурації він знову завершиться так само.
    Саме тому fallback вимикає такий провайдер до перезапуску процесу,
    а не повторює заздалегідь безнадійний виклик.
    """

    message = "Сервіс аналізу налаштований неправильно, зверніться до адміністратора"
