from fastapi import APIRouter, Depends

from app.api.dependencies import get_provider
from app.domain.interfaces import DiagnosticsProvider
from app.schemas.responses import HealthResponse

router = APIRouter(tags=["service"])


@router.get("/health", response_model=HealthResponse)
async def health(
    provider: DiagnosticsProvider = Depends(get_provider),
) -> HealthResponse:
    """Перевірка доступності сервісу та імені активного провайдера."""
    return HealthResponse(
        status="ok",
        message="AutoMate backend is running",
        provider=provider.name,
    )
