package com.example.automate.feature.maintenance.domain.model

/**
 * Тип роботи з технічного обслуговування.
 *
 * Інтервали взято як типові сервісні рекомендації і вони свідомо прив'язані до
 * типу роботи, а не до конкретної моделі авто: застосунок не має бази
 * регламентів виробників, тому показує орієнтир, а не припис. Це зафіксовано як
 * обмеження в `docs/known-limitations.md`.
 */
enum class MaintenanceType(
    val label: String,
    val intervalKm: Int?,
    val intervalMonths: Int?,
) {
    OIL_CHANGE("Заміна масла і фільтра", 10_000, 12),
    AIR_FILTER("Повітряний фільтр", 20_000, 24),
    CABIN_FILTER("Салонний фільтр", 15_000, 12),
    FUEL_FILTER("Паливний фільтр", 30_000, 36),
    BRAKE_PADS("Гальмівні колодки", 40_000, null),
    BRAKE_FLUID("Гальмівна рідина", 60_000, 24),
    TIMING_BELT("Ремінь ГРМ", 90_000, 72),
    SPARK_PLUGS("Свічки запалювання", 40_000, 48),
    COOLANT("Охолоджувальна рідина", 80_000, 48),
    TRANSMISSION_OIL("Масло АКП або МКП", 60_000, 48),
    TIRES_SEASONAL("Сезонна заміна шин", null, 6),
    TECH_INSPECTION("Технічний огляд", null, 12),
    REPAIR("Ремонт", null, null),
    OTHER("Інше", null, null),
    ;

    /** Чи має сенс нагадування для цього типу роботи. */
    val isTracked: Boolean
        get() = intervalKm != null || intervalMonths != null

    companion object {
        fun fromStorage(raw: String?): MaintenanceType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

/**
 * Виконана робота з обслуговування або ремонту.
 *
 * `mileageKm` це пробіг на момент виконання роботи, а не поточний пробіг авто:
 * саме від нього відлічується наступний інтервал.
 */
data class MaintenanceRecord(
    val id: Long = 0,
    val vehicleId: Long,
    val type: MaintenanceType,
    val performedAt: Long,
    val mileageKm: Int,
    val cost: Double?,
    val serviceName: String?,
    val note: String?,
)
