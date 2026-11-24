"""Наскрізний ідентифікатор запиту (request_id).

Кожен запит отримує ідентифікатор: або з заголовка `X-Request-ID`, якщо його
надіслав клієнт, або згенерований. Ідентифікатор потрапляє у логи, у заголовок
відповіді та в тіло відповіді, тому скаргу користувача «не працює, ось що
показав застосунок» можна знайти у логах за одним рядком.
"""

import uuid

from starlette.types import ASGIApp, Message, Receive, Scope, Send

from app.core.logging import get_logger

REQUEST_ID_HEADER = "x-request-id"

logger = get_logger()


class RequestIdMiddleware:
    """Чистий ASGI-middleware: дешевший за BaseHTTPMiddleware і не ламає потік."""

    def __init__(self, app: ASGIApp):
        self.app = app

    async def __call__(self, scope: Scope, receive: Receive, send: Send) -> None:
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return

        incoming = self._header_value(scope, REQUEST_ID_HEADER)
        request_id = incoming or uuid.uuid4().hex[:12]

        scope.setdefault("state", {})
        scope["state"]["request_id"] = request_id

        async def send_with_header(message: Message) -> None:
            if message["type"] == "http.response.start":
                headers = message.setdefault("headers", [])
                headers.append(
                    (REQUEST_ID_HEADER.encode("latin-1"), request_id.encode("latin-1"))
                )
            await send(message)

        logger.debug("%s %s request_id=%s", scope.get("method"), scope.get("path"), request_id)
        await self.app(scope, receive, send_with_header)

    @staticmethod
    def _header_value(scope: Scope, name: str) -> str | None:
        target = name.encode("latin-1")
        for key, value in scope.get("headers", []):
            if key.lower() == target:
                return value.decode("latin-1")
        return None
