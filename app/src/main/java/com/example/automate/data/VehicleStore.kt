package com.example.automate.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

/**
 * Автомобіль користувача: перший пункт концепції з лаб. 1
 * («додавання автомобіля та перегляд його характеристик»).
 *
 * На цьому етапі зберігається один автомобіль і лише в памʼяті процесу.
 * Постійне збереження й кілька авто зʼявляться в лаб. 4 разом з Room.
 */
data class VehicleInfo(
    val brand: String,
    val model: String,
    val year: Int? = null,
    val mileageKm: Int? = null,
) {
    /** Короткий підпис для картки: «Mazda 3, 2015, 120 000 км». */
    fun label(): String = buildList {
        add("$brand $model")
        year?.let { add(it.toString()) }
        mileageKm?.let { add("${formatKm(it)} км") }
    }.joinToString(", ")

    private fun formatKm(km: Int): String =
        km.toString().reversed().chunked(3).joinToString(" ").reversed()
}

/** Результат перевірки форми: або готовий автомобіль, або перелік помилок по полях. */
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
     * Перевіряє введення з форми. Рік і пробіг необовʼязкові, але якщо введені,
     * мають бути числами в розумних межах: так у запит до backend не потрапить
     * «рік 20150» чи відʼємний пробіг.
     */
    fun validate(brand: String, model: String, year: String, mileage: String): VehicleValidation {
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
        val km = mileage.trim().replace(" ", "").takeIf { it.isNotEmpty() }?.let { raw ->
            raw.toIntOrNull().also {
                if (it == null || it < 0 || it > MAX_MILEAGE_KM) {
                    errors[VehicleField.MILEAGE] = "Пробіг від 0 до $MAX_MILEAGE_KM км"
                }
            }
        }
        return if (errors.isEmpty()) VehicleValidation.Valid(VehicleInfo(b, m, y, km))
        else VehicleValidation.Invalid(errors)
    }
}

/**
 * Поточний автомобіль у межах сесії. Той самий підхід, що й [SessionHistoryStore]:
 * один StateFlow, на який підписується екран.
 */
object VehicleStore {
    private val _vehicle = MutableStateFlow<VehicleInfo?>(null)
    val vehicle: StateFlow<VehicleInfo?> = _vehicle.asStateFlow()

    fun save(vehicle: VehicleInfo) {
        _vehicle.value = vehicle
    }

    fun clear() {
        _vehicle.value = null
    }
}
