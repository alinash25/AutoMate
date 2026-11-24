"""Точка входу backend застосунку AutoMate.

Запуск: `uvicorn main:app --reload --host 0.0.0.0 --port 8000`
"""

from app.api.app_factory import create_app

app = create_app()
