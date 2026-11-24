"""Pydantic-схеми відповідей HTTP-шару."""

from pydantic import BaseModel, Field

from app.domain.models import Diagnosis


class HealthResponse(BaseModel):
    status: str
    message: str
    provider: str


class AnalyzeResponse(BaseModel):
    code: str
    problem: str
    possible_causes: list[str]
    severity: str
    recommendations: list[str]
    needs_service: bool
    source: str = Field(
        "knowledge_base",
        description="Джерело розбору: knowledge_base | code_structure | ai_model | mock",
    )
    request_id: str | None = Field(
        None, description="Ідентифікатор запиту для звірки з логами"
    )

    @staticmethod
    def from_domain(diagnosis: Diagnosis, request_id: str | None = None) -> "AnalyzeResponse":
        return AnalyzeResponse(
            code=diagnosis.code,
            problem=diagnosis.problem,
            possible_causes=diagnosis.possible_causes,
            severity=diagnosis.severity.value,
            recommendations=diagnosis.recommendations,
            needs_service=diagnosis.needs_service,
            source=diagnosis.source,
            request_id=request_id,
        )


class ErrorResponse(BaseModel):
    detail: str
    request_id: str | None = None
