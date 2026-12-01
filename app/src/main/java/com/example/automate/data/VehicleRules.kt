package com.example.automate.data

import java.util.Calendar

/**
 * Дані форми автомобіля після перевірки.
 *
 * Модель з лаб. 3 (`VehicleInfo`) розширено: пробіг став обовʼязковим, бо від
 * нього відлічуються записи журналу обслуговування, і додано номерний знак та
 * тип пального.
 */
data class VehicleInfo(
    val brand: String,
    val model: String,
    val year: Int?,
    val mileageKm: Int,
    val plate: String? = null,
    val fuel: FuelKind = FuelKind.PETROL,
) {
    /** Короткий підпис для карток: «Mazda 3, 2015, 120 000 км». */
    fun label(): String = buildList {
        add("$brand $model")
        year?.let { add(it.toString()) }
        add("${formatKm(mileageKm)} км")
    }.joinToString(", ")
}

/** Тип пального; у базі зберігається назва константи. */
enum class FuelKind(val label: String) {
    PETROL("Бензин"),
    DIESEL("Дизель"),
    LPG("Газ"),
    HYBRID("Гібрид"),
    ELECTRIC("Електро");

    companion object {
        fun fromStorage(raw: String?): FuelKind = entries.firstOrNull { it.name == raw } ?: PETROL
    }
}

fun formatKm(km: Int): String =
    km.toString().reversed().chunked(3).joinToString(" ").reversed()

sealed interface VehicleValidation {
    data class Valid(val vehicle: VehicleInfo) : VehicleValidation
    data class Invalid(val errors: Map<VehicleField, String>) : VehicleValidation
}

enum class VehicleField { BRAND, MODEL, YEAR, MILEAGE }

object VehicleRules {
    const val MIN_YEAR = 1980
    const val MAX_TEXT = 40
    const val MAX_MILEAGE_KM = 2_000_000

    private fun maxYear(): Int = Calendar.getInstance().get(Calendar.YEAR) + 1

    /**
     * Перевіряє введення з форми. Рік необовʼязковий, пробіг з лаб. 4
     * обовʼязковий: без нього журнал обслуговування не має точки відліку.
     */
    fun validate(
        brand: String,
        model: String,
        year: String,
        mileage: String,
        plate: String = "",
        fuel: FuelKind = FuelKind.PETROL,
    ): VehicleValidation {
        val errors = mutableMapOf<VehicleField, String>()
        val b = brand.trim()
        val m = model.trim()
        if (b.isEmpty()) errors[VehicleField.BRAND] = "Вкажіть марку"
        else if (b.length > MAX_TEXT) errors[VehicleField.BRAND] = "Не довше $MAX_TEXT символів"
        if (m.isEmpty()) errors[VehicleField.MODEL] = "Вкажіть модель"
        else if (m.length > MAX_TEXT) errors[VehicleField.MODEL] = "Не довше $MAX_TEXT символів"

        val y = year.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            raw.toIntOrNull().also {
                if (it == null || it < MIN_YEAR || it > maxYear()) {
                    errors[VehicleField.YEAR] = "Рік від $MIN_YEAR до ${maxYear()}"
                }
            }
        }
        val km = parseKm(mileage)
        if (mileage.isBlank()) errors[VehicleField.MILEAGE] = "Вкажіть поточний пробіг"
        else if (km == null || km < 0 || km > MAX_MILEAGE_KM) {
            errors[VehicleField.MILEAGE] = "Пробіг від 0 до ${formatKm(MAX_MILEAGE_KM)} км"
        }
        return if (errors.isEmpty()) {
            VehicleValidation.Valid(
                VehicleInfo(b, m, y, km!!, plate.trim().uppercase().ifEmpty { null }, fuel)
            )
        } else {
            VehicleValidation.Invalid(errors)
        }
    }

    fun parseKm(raw: String): Int? = raw.trim().replace(" ", "").toIntOrNull()
}
