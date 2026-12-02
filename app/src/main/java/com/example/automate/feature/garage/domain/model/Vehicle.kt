package com.example.automate.feature.garage.domain.model

/**
 * Автомобіль користувача.
 *
 * Пробіг зберігається в кілометрах цілим числом: дробові кілометри водій не
 * вводить, а ціле значення не дає похибки накопичення під час розрахунку
 * інтервалів обслуговування.
 */
data class Vehicle(
    val id: Long = 0,
    val brand: String,
    val model: String,
    val year: Int?,
    val mileageKm: Int,
    val plate: String?,
    val vin: String?,
    val fuel: FuelType,
    val tankLiters: Double?,
    val createdAt: Long,
) {
    /** Коротка назва для заголовків і списків: «Volkswagen Passat». */
    val displayName: String
        get() = listOf(brand, model).filter { it.isNotBlank() }.joinToString(" ")

    /** Повна назва з роком для контексту запиту до AI. */
    val fullName: String
        get() = listOfNotNull(
            brand.takeIf { it.isNotBlank() },
            model.takeIf { it.isNotBlank() },
            year?.toString(),
        ).joinToString(" ")
}

enum class FuelType(val label: String) {
    PETROL("Бензин"),
    DIESEL("Дизель"),
    LPG("Газ (LPG)"),
    HYBRID("Гібрид"),
    ELECTRIC("Електро"),
    ;

    /** Для електромобіля розрахунок витрати палива в літрах не має сенсу. */
    val consumesLiquidFuel: Boolean
        get() = this != ELECTRIC

    companion object {
        fun fromStorage(raw: String?): FuelType =
            entries.firstOrNull { it.name == raw } ?: PETROL
    }
}
