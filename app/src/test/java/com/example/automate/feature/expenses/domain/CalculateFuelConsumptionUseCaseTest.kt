package com.example.automate.feature.expenses.domain

import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import com.example.automate.feature.expenses.domain.usecase.CalculateFuelConsumptionUseCase
import com.example.automate.feature.expenses.domain.usecase.FuelConsumption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тести методу повних заправок (full-to-full).
 *
 * Перевіряють не лише щасливий шлях, а й усі «немає даних» стани: саме вони
 * були джерелом неправильних цифр у ручних розрахунках витрати пального.
 */
class CalculateFuelConsumptionUseCaseTest {

    private val useCase = CalculateFuelConsumptionUseCase()

    private fun fuel(
        mileage: Int?,
        liters: Double?,
        amount: Double = 1000.0,
        isFullTank: Boolean = true,
    ) = Expense(
        vehicleId = 1,
        category = ExpenseCategory.FUEL,
        amount = amount,
        spentAt = mileage?.toLong() ?: 0L,
        mileageKm = mileage,
        liters = liters,
        isFullTank = isFullTank,
        note = null,
    )

    @Test
    fun `дві повні заправки дають витрату за обʼємом другої`() {
        // 40 л на 500 км = 8 л/100 км. Перша заправка лише задає точку відліку.
        val expenses = listOf(
            fuel(mileage = 1000, liters = 45.0),
            fuel(mileage = 1500, liters = 40.0),
        )

        val result = useCase(expenses)

        assertTrue(result is FuelConsumption.Calculated)
        result as FuelConsumption.Calculated
        assertEquals(8.0, result.litersPer100Km, 0.001)
        assertEquals(500, result.totalDistanceKm)
        assertEquals(40.0, result.totalLiters, 0.001)
        assertEquals(1, result.intervalsUsed)
    }

    @Test
    fun `три повні заправки усереднюють по двох інтервалах`() {
        // Інтервал 1: 40 л / 500 км. Інтервал 2: 30 л / 500 км.
        // Разом 70 л / 1000 км = 7 л/100 км.
        val expenses = listOf(
            fuel(mileage = 1000, liters = 50.0),
            fuel(mileage = 1500, liters = 40.0),
            fuel(mileage = 2000, liters = 30.0),
        )

        val result = useCase(expenses) as FuelConsumption.Calculated

        assertEquals(7.0, result.litersPer100Km, 0.001)
        assertEquals(1000, result.totalDistanceKm)
        assertEquals(2, result.intervalsUsed)
    }

    @Test
    fun `одна заправка просить другу повну заправку`() {
        val result = useCase(listOf(fuel(mileage = 1000, liters = 45.0)))

        assertTrue(result is FuelConsumption.NotEnoughData)
        assertEquals(
            FuelConsumption.NotEnoughData.Reason.NEED_SECOND_FULL_TANK,
            (result as FuelConsumption.NotEnoughData).reason,
        )
    }

    @Test
    fun `без заправок повертається відповідний стан`() {
        val result = useCase(emptyList())

        assertEquals(
            FuelConsumption.NotEnoughData.Reason.NO_FUEL_RECORDS,
            (result as FuelConsumption.NotEnoughData).reason,
        )
    }

    @Test
    fun `заправки без пробігу не дають розрахунку`() {
        val expenses = listOf(
            fuel(mileage = null, liters = 45.0),
            fuel(mileage = null, liters = 40.0),
        )

        val result = useCase(expenses)

        assertEquals(
            FuelConsumption.NotEnoughData.Reason.NO_MILEAGE,
            (result as FuelConsumption.NotEnoughData).reason,
        )
    }

    @Test
    fun `часткові заправки не створюють інтервалу`() {
        // Між двома повними лежить часткова: вона додає вартість, але окремого
        // розрахункового інтервалу не створює. Результат рахується по повних.
        val expenses = listOf(
            fuel(mileage = 1000, liters = 45.0),
            fuel(mileage = 1250, liters = 20.0, isFullTank = false),
            fuel(mileage = 1500, liters = 40.0),
        )

        val result = useCase(expenses) as FuelConsumption.Calculated

        assertEquals(8.0, result.litersPer100Km, 0.001)
        assertEquals(1, result.intervalsUsed)
    }

    @Test
    fun `однаковий пробіг двох заправок не ділить на нуль`() {
        val expenses = listOf(
            fuel(mileage = 1000, liters = 45.0),
            fuel(mileage = 1000, liters = 40.0),
        )

        val result = useCase(expenses)

        assertEquals(
            FuelConsumption.NotEnoughData.Reason.ZERO_DISTANCE,
            (result as FuelConsumption.NotEnoughData).reason,
        )
    }

    @Test
    fun `заправки сортуються за пробігом незалежно від порядку введення`() {
        val expenses = listOf(
            fuel(mileage = 2000, liters = 30.0),
            fuel(mileage = 1000, liters = 50.0),
            fuel(mileage = 1500, liters = 40.0),
        )

        val result = useCase(expenses) as FuelConsumption.Calculated

        assertEquals(7.0, result.litersPer100Km, 0.001)
    }
}
