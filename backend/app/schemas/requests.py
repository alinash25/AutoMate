"""Pydantic-схеми вхідних даних HTTP-шару.

Схеми описують формат запиту і відокремлені від доменних моделей:
зміна формату JSON не має змінювати предметну область.
"""

from pydantic import BaseModel, Field

from app.domain.models import VehicleContext


class AnalyzeRequest(BaseModel):
    code: str = Field(..., description="OBD-II код помилки, наприклад P0301")
    brand: str | None = Field(None, description="Марка автомобіля")
    model: str | None = Field(None, description="Модель автомобіля")
    year: int | None = Field(None, description="Рік випуску")

    def to_vehicle_context(self) -> VehicleContext:
        return VehicleContext(brand=self.brand, model=self.model, year=self.year)
