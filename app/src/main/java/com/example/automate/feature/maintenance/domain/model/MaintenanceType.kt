package com.example.automate.feature.maintenance.domain.model

/**
 * Тип роботи з технічного обслуговування. Інтервали для нагадувань
 * додаються разом із самими нагадуваннями.
 */
enum class MaintenanceType(val label: String) {
    OIL_CHANGE("Заміна масла і фільтра"),
    AIR_FILTER("Повітряний фільтр"),
    CABIN_FILTER("Салонний фільтр"),
    FUEL_FILTER("Паливний фільтр"),
    BRAKE_PADS("Гальмівні колодки"),
    BRAKE_FLUID("Гальмівна рідина"),
    TIMING_BELT("Ремінь ГРМ"),
    SPARK_PLUGS("Свічки запалювання"),
    COOLANT("Охолоджувальна рідина"),
    TRANSMISSION_OIL("Масло АКП або МКП"),
    TIRES_SEASONAL("Сезонна заміна шин"),
    TECH_INSPECTION("Технічний огляд"),
    REPAIR("Ремонт"),
    OTHER("Інше"),
    ;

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
