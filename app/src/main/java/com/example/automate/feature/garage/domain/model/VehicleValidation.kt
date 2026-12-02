package com.example.automate.feature.garage.domain.model

/**
 * Результат перевірки даних автомобіля перед збереженням.
 *
 * Валідація живе в домені, а не в екрані: ті самі правила потрібні і для форми
 * додавання, і для редагування, і для unit-тестів.
 */
sealed interface VehicleValidation {
    data object Valid : VehicleValidation
    data class Invalid(val errors: Map<VehicleField, String>) : VehicleValidation
}

enum class VehicleField { BRAND, MODEL, YEAR, MILEAGE, TANK }

/** Межі, за якими введене значення вважається помилкою введення. */
object VehicleLimits {
    const val MIN_YEAR = 1950
    const val MAX_YEAR = 2100
    const val MAX_MILEAGE_KM = 3_000_000
    const val MIN_TANK_LITERS = 10.0
    const val MAX_TANK_LITERS = 400.0
}

/**
 * Перевіряє дані форми автомобіля.
 *
 * Рік і пробіг приходять рядками, бо користувач може лишити поле порожнім або
 * ввести нецифровий символ, і ця функція має відрізнити «не заповнено» від
 * «заповнено неправильно».
 */
fun validateVehicleInput(
    brand: String,
    model: String,
    year: String,
    mileage: String,
    tankLiters: String,
    currentYear: Int,
): VehicleValidation {
    val errors = buildMap<VehicleField, String> {
        if (brand.isBlank()) put(VehicleField.BRAND, "Вкажіть марку автомобіля")
        if (model.isBlank()) put(VehicleField.MODEL, "Вкажіть модель автомобіля")

        if (year.isNotBlank()) {
            val parsed = year.toIntOrNull()
            when {
                parsed == null -> put(VehicleField.YEAR, "Рік має бути числом")
                parsed < VehicleLimits.MIN_YEAR ->
                    put(VehicleField.YEAR, "Рік не раніше ${VehicleLimits.MIN_YEAR}")
                parsed > currentYear + 1 ->
                    put(VehicleField.YEAR, "Рік не пізніше ${currentYear + 1}")
            }
        }

        if (mileage.isBlank()) {
            put(VehicleField.MILEAGE, "Вкажіть поточний пробіг")
        } else {
            val parsed = mileage.toIntOrNull()
            when {
                parsed == null -> put(VehicleField.MILEAGE, "Пробіг має бути числом")
                parsed < 0 -> put(VehicleField.MILEAGE, "Пробіг не може бути відʼємним")
                parsed > VehicleLimits.MAX_MILEAGE_KM ->
                    put(VehicleField.MILEAGE, "Перевірте пробіг: значення завелике")
            }
        }

        if (tankLiters.isNotBlank()) {
            val parsed = tankLiters.replace(',', '.').toDoubleOrNull()
            when {
                parsed == null -> put(VehicleField.TANK, "Обʼєм бака має бути числом")
                parsed < VehicleLimits.MIN_TANK_LITERS ||
                    parsed > VehicleLimits.MAX_TANK_LITERS ->
                    put(
                        VehicleField.TANK,
                        "Обʼєм бака від ${VehicleLimits.MIN_TANK_LITERS.toInt()} " +
                            "до ${VehicleLimits.MAX_TANK_LITERS.toInt()} л",
                    )
            }
        }
    }

    return if (errors.isEmpty()) VehicleValidation.Valid else VehicleValidation.Invalid(errors)
}
