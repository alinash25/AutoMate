package com.example.automate.feature.maintenance.domain.model

import com.example.automate.feature.garage.domain.model.VehicleRules
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** Виконана робота з обслуговування або ремонту (доменна модель). */
data class MaintenanceRecord(
    val id: Long = 0,
    val vehicleId: Long,
    val kind: MaintenanceKind,
    val performedAt: Long,
    val mileageKm: Int,
    val cost: Double?,
    val serviceName: String?,
    val note: String?,
)

/** Вид виконаної роботи. Назва константи зберігається в колонці `type`. */
enum class MaintenanceKind(val label: String) {
    OIL_CHANGE("Заміна масла і фільтра"),
    AIR_FILTER("Повітряний фільтр"),
    CABIN_FILTER("Салонний фільтр"),
    BRAKE_PADS("Гальмівні колодки"),
    TIMING_BELT("Ремінь ГРМ"),
    SPARK_PLUGS("Свічки запалювання"),
    TIRES_SEASONAL("Сезонна заміна шин"),
    REPAIR("Ремонт"),
    OTHER("Інше");

    companion object {
        fun fromStorage(raw: String?): MaintenanceKind = entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class MaintenanceField { DATE, MILEAGE, COST }

sealed interface MaintenanceValidation {
    data class Valid(val record: MaintenanceRecord) : MaintenanceValidation
    data class Invalid(val errors: Map<MaintenanceField, String>) : MaintenanceValidation
}

/**
 * Правила форми запису ТО.
 *
 * У лаб. 4 жили в companion `MaintenanceRepository` (шар data); винесені в домен,
 * бо це прикладна логіка, а не робота зі сховищем.
 */
object MaintenanceRules {
    private const val DATE_PATTERN = "dd.MM.yyyy"
    const val MAX_COST = 1_000_000.0

    fun formatDate(millis: Long): String =
        SimpleDateFormat(DATE_PATTERN, Locale("uk", "UA")).format(millis)

    fun parseDate(raw: String): Long? = try {
        SimpleDateFormat(DATE_PATTERN, Locale("uk", "UA")).apply { isLenient = false }
            .parse(raw.trim())?.time
    } catch (e: ParseException) {
        null
    }

    fun validate(
        vehicleId: Long,
        kind: MaintenanceKind,
        date: String,
        mileage: String,
        cost: String,
        serviceName: String,
        note: String,
        now: Long = System.currentTimeMillis(),
    ): MaintenanceValidation {
        val errors = mutableMapOf<MaintenanceField, String>()
        val performedAt = parseDate(date)
        if (performedAt == null) errors[MaintenanceField.DATE] = "Дата у форматі дд.мм.рррр"
        else if (performedAt > now) errors[MaintenanceField.DATE] = "Дата не може бути в майбутньому"

        val km = VehicleRules.parseKm(mileage)
        if (km == null || km < 0 || km > VehicleRules.MAX_MILEAGE_KM) {
            errors[MaintenanceField.MILEAGE] = "Вкажіть пробіг на момент роботи"
        }

        val price = cost.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if (cost.isNotBlank() && (price == null || price < 0 || price > MAX_COST)) {
            errors[MaintenanceField.COST] = "Сума від 0 до 1 000 000 грн"
        }

        if (errors.isNotEmpty()) return MaintenanceValidation.Invalid(errors)
        return MaintenanceValidation.Valid(
            MaintenanceRecord(
                vehicleId = vehicleId,
                kind = kind,
                performedAt = performedAt!!,
                mileageKm = km!!,
                cost = price,
                serviceName = serviceName.trim().ifEmpty { null },
                note = note.trim().ifEmpty { null },
            )
        )
    }
}
