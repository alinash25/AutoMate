"""Backend застосунку AutoMate: аналіз OBD-II кодів помилок."""

import logging
import os
import re

from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from ai_service import analyze_error

load_dotenv()

LOG_LEVEL = os.getenv("AUTOMATE_LOG_LEVEL", "INFO").upper()
logging.basicConfig(level=LOG_LEVEL, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger("automate")

# Формат коду OBD-II: літера підсистеми + чотири цифри.
OBD_CODE_PATTERN = re.compile(r"[PCBU][0-9]{4}")

app = FastAPI(
    title="AutoMate API",
    description="Backend для аналізу OBD-II кодів помилок",
    version="1.0.0",
)


class AnalyzeRequest(BaseModel):
    code: str = Field(..., description="OBD-II код помилки, наприклад P0301")
    brand: str | None = None
    model: str | None = None
    year: int | None = None


class AnalyzeResponse(BaseModel):
    code: str
    problem: str
    possible_causes: list[str]
    severity: str
    recommendations: list[str]
    needs_service: bool


@app.get("/health")
def health():
    """Перевірка доступності сервісу з мобільного застосунку."""
    return {"status": "ok", "message": "AutoMate backend is running"}


@app.post("/analyze", response_model=AnalyzeResponse)
def analyze(request: AnalyzeRequest):
    code = request.code.strip().upper()

    if not OBD_CODE_PATTERN.fullmatch(code):
        logger.info("Відхилено запит з некоректним кодом: %r", request.code)
        raise HTTPException(status_code=422, detail="Некоректний формат OBD-II коду")

    result = analyze_error(code)

    if result is None:
        logger.info("Код %s не вдалося інтерпретувати", code)
        raise HTTPException(
            status_code=404, detail="Для цього коду поки немає пояснення"
        )

    logger.info("Оброблено код %s (severity=%s)", code, result["severity"])
    return {"code": code, **result}
