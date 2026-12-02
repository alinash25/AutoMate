package com.example.automate.feature.maintenance.domain

import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import com.example.automate.feature.maintenance.domain.usecase.ComputeServiceRemindersUseCase
import com.example.automate.feature.maintenance.domain.usecase.ReminderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Тести обчислення нагадувань про обслуговування.
 *
 * Перевіряють три стани (за регламентом, скоро, прострочено), пріоритет
 * найгіршого з обмежень за пробігом і часом та стан «немає даних» для роботи,
 * яку ще не виконували.
 */
class ComputeServiceRemindersUseCaseTest {

    private val useCase = ComputeServiceRemindersUseCase()

    private val day = 86_400_000L
    private val now = 1_000_000_000_000L

    private fun record(
        type: MaintenanceType,
        mileage: Int,
        ageDays: Int = 0,
    ) = MaintenanceRecord(
        vehicleId = 1,
        type = type,
        performedAt = now - ageDays * day,
        mileageKm = mileage,
        cost = null,
        serviceName = null,
        note = null,
    )

    private fun reminderFor(
        records: List<MaintenanceRecord>,
        type: MaintenanceType,
        currentMileage: Int,
    ) = useCase(records, currentMileage, now).first { it.type == type }

    @Test
    fun `свіжа заміна масла за регламентом`() {
        // Інтервал масла 10000 км. Проїхано 2000 — ще далеко.
        val reminder = reminderFor(
            records = listOf(record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 10)),
            type = MaintenanceType.OIL_CHANGE,
            currentMileage = 102_000,
        )

        assertEquals(ReminderStatus.OK, reminder.status)
        assertEquals(8_000, reminder.kmLeft)
    }

    @Test
    fun `наближення до інтервалу дає стан скоро`() {
        // Лишилось 500 км до 10000 — менше порогу 1000.
        val reminder = reminderFor(
            records = listOf(record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 10)),
            type = MaintenanceType.OIL_CHANGE,
            currentMileage = 109_500,
        )

        assertEquals(ReminderStatus.DUE_SOON, reminder.status)
        assertEquals(500, reminder.kmLeft)
    }

    @Test
    fun `перевищення інтервалу за пробігом дає прострочено`() {
        val reminder = reminderFor(
            records = listOf(record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 10)),
            type = MaintenanceType.OIL_CHANGE,
            currentMileage = 111_000,
        )

        assertEquals(ReminderStatus.OVERDUE, reminder.status)
        assertEquals(-1_000, reminder.kmLeft)
    }

    @Test
    fun `прострочення за часом при малому пробігу`() {
        // Масло замінене давно (400 днів тому, інтервал 12 міс = 360 днів), але
        // проїхано мало. За пробігом усе добре, за часом прострочено — підсумок
        // береться за найгіршим.
        val reminder = reminderFor(
            records = listOf(record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 400)),
            type = MaintenanceType.OIL_CHANGE,
            currentMileage = 101_000,
        )

        assertEquals(ReminderStatus.OVERDUE, reminder.status)
    }

    @Test
    fun `робота без жодного запису має стан немає даних`() {
        val reminder = reminderFor(
            records = emptyList(),
            type = MaintenanceType.TIMING_BELT,
            currentMileage = 100_000,
        )

        assertEquals(ReminderStatus.UNKNOWN, reminder.status)
        assertNull(reminder.kmLeft)
    }

    @Test
    fun `зменшення пробігу не рахує відʼємний залишок за пробігом`() {
        // Поточний пробіг менший за пробіг на момент роботи (помилка введення
        // або зміна власника): залишок за пробігом не рахується.
        val reminder = reminderFor(
            records = listOf(record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 10)),
            type = MaintenanceType.OIL_CHANGE,
            currentMileage = 90_000,
        )

        assertNull(reminder.kmLeft)
    }

    @Test
    fun `прострочені нагадування йдуть першими у списку`() {
        val records = listOf(
            record(MaintenanceType.OIL_CHANGE, mileage = 100_000, ageDays = 10),
            record(MaintenanceType.AIR_FILTER, mileage = 50_000, ageDays = 10),
        )

        // Повітряний фільтр прострочений (проїхано 70000 при інтервалі 20000),
        // масло свіже. Прострочене має бути вище.
        val reminders = useCase(records, 120_000, now)
        val firstTracked = reminders.first()

        assertEquals(ReminderStatus.OVERDUE, firstTracked.status)
    }
}
