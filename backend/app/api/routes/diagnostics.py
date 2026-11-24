from fastapi import APIRouter, Depends

from app.api.dependencies import get_diagnostics_service, get_request_id
from app.schemas.requests import AnalyzeRequest
from app.schemas.responses import AnalyzeResponse, ErrorResponse
from app.services.diagnostics_service import DiagnosticsService

router = APIRouter(tags=["diagnostics"])


@router.post(
    "/analyze",
    response_model=AnalyzeResponse,
    responses={
        404: {"model": ErrorResponse, "description": "Код не піддається інтерпретації"},
        422: {"model": ErrorResponse, "description": "Некоректний формат коду"},
        503: {"model": ErrorResponse, "description": "Джерело розборів недоступне"},
        504: {"model": ErrorResponse, "description": "Джерело розборів не відповіло вчасно"},
    },
)
async def analyze(
    request: AnalyzeRequest,
    service: DiagnosticsService = Depends(get_diagnostics_service),
    request_id: str | None = Depends(get_request_id),
) -> AnalyzeResponse:
    """Розбирає OBD-II код і повертає зрозуміле пояснення несправності.

    Router приймає запит, викликає сервіс і повертає response model.
    Бізнес-логіки тут немає.
    """
    diagnosis = await service.analyze(
        raw_code=request.code,
        context=request.to_vehicle_context(),
    )
    return AnalyzeResponse.from_domain(diagnosis, request_id=request_id)
