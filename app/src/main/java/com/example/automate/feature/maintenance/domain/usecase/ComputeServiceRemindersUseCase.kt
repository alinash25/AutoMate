package com.example.automate.feature.maintenance.domain.usecase

import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import kotlin.math.roundToInt

/** Стан нагадування про одну роботу з обслуговування. */
enum class ReminderStatus { OK, DUE_SOON, OVERDUE, UNKNOWN }

/**
 * Нагадування про планову роботу.
 *
 * [kmLeft] і [daysLeft] можуть бути відʼємними: це означає прострочення, і
 * екран показує, наскільки саме регламент перевищено.
 */
data class ServiceReminder(
    val type: MaintenanceType,
    val status: ReminderStatus,
    val lastPerformedAt: Long?,
    val lastMileageKm: Int?,
    val kmLeft: Int?,
    val daysLeft: Int?,
)

/**
 * Обчислює нагадування про обслуговування для одного автомобіля.
 *
 * Розрахунок тримається в домені без залежності від Room і Android, тому його
 * можна перевірити звичайними unit-тестами.
 *
 * Правила:
 * 1. Якщо для типу роботи немає інтервалу, нагадування не будується.
 * 2. Якщо робота ніколи не виконувалась, статус `UNKNOWN`: застосунок не знає
 *    історію авто до встановлення і не має права лякати водія «простроченням».
 * 3. Перевіряються обидва обмеження, за пробігом і за часом, а підсумковий
 *    статус беруть за найгіршим з них. Авто, яке стоїть у гаражі, все одно
 *    потребує заміни масла за строком.
 * 4. Прострочення має пріоритет над «скоро» навіть за одним з обмежень.
 */
class ComputeServiceRemindersUseCase(
    private val dueSoonKmThreshold: Int = DEFAULT_DUE_SOON_KM,
    private val dueSoonDaysThreshold: Int = DEFAULT_DUE_SOON_DAYS,
) {

    operator fun invoke(
        records: List<MaintenanceRecord>,
        currentMileageKm: Int,
        nowMillis: Long,
    ): List<ServiceReminder> {
        val latestByType = records
            .groupBy { it.type }
            .mapValues { (_, items) -> items.maxBy { it.performedAt } }

        return MaintenanceType.entries
            .filter { it.isTracked }
            .map { type -> buildReminder(type, latestByType[type], currentMileageKm, nowMillis) }
            .sortedWith(
                compareBy(
                    { statusOrder(it.status) },
                    { it.kmLeft ?: Int.MAX_VALUE },
                    { it.daysLeft ?: Int.MAX_VALUE },
                )
            )
    }

    private fun buildReminder(
        type: MaintenanceType,
        last: MaintenanceRecord?,
        currentMileageKm: Int,
        nowMillis: Long,
    ): ServiceReminder {
        if (last == null) {
            return ServiceReminder(
                type = type,
                status = ReminderStatus.UNKNOWN,
                lastPerformedAt = null,
                lastMileageKm = null,
                kmLeft = null,
                daysLeft = null,
            )
        }

        // Пробіг міг бути введений з помилкою або авто змінило власника:
        // відʼємний залишок за пробігом тоді не рахуємо, а показуємо null.
        val kmLeft = type.intervalKm?.let { interval ->
            val driven = currentMileageKm - last.mileageKm
            if (driven < 0) null else interval - driven
        }

        val daysLeft = type.intervalMonths?.let { months ->
            val elapsedDays = ((nowMillis - last.performedAt).toDouble() / MILLIS_PER_DAY)
                .roundToInt()
            (months * DAYS_PER_MONTH) - elapsedDays
        }

        val statuses = listOfNotNull(
            kmLeft?.let { statusForKm(it) },
            daysLeft?.let { statusForDays(it) },
        )

        val status = when {
            statuses.isEmpty() -> ReminderStatus.UNKNOWN
            statuses.contains(ReminderStatus.OVERDUE) -> ReminderStatus.OVERDUE
            statuses.contains(ReminderStatus.DUE_SOON) -> ReminderStatus.DUE_SOON
            else -> ReminderStatus.OK
        }

        return ServiceReminder(
            type = type,
            status = status,
            lastPerformedAt = last.performedAt,
            lastMileageKm = last.mileageKm,
            kmLeft = kmLeft,
            daysLeft = daysLeft,
        )
    }

    private fun statusForKm(kmLeft: Int): ReminderStatus = when {
        kmLeft < 0 -> ReminderStatus.OVERDUE
        kmLeft <= dueSoonKmThreshold -> ReminderStatus.DUE_SOON
        else -> ReminderStatus.OK
    }

    private fun statusForDays(daysLeft: Int): ReminderStatus = when {
        daysLeft < 0 -> ReminderStatus.OVERDUE
        daysLeft <= dueSoonDaysThreshold -> ReminderStatus.DUE_SOON
        else -> ReminderStatus.OK
    }

    private fun statusOrder(status: ReminderStatus): Int = when (status) {
        ReminderStatus.OVERDUE -> 0
        ReminderStatus.DUE_SOON -> 1
        ReminderStatus.OK -> 2
        ReminderStatus.UNKNOWN -> 3
    }

    companion object {
        const val DEFAULT_DUE_SOON_KM = 1_000
        const val DEFAULT_DUE_SOON_DAYS = 30
        private const val MILLIS_PER_DAY = 86_400_000.0
        private const val DAYS_PER_MONTH = 30
    }
}
