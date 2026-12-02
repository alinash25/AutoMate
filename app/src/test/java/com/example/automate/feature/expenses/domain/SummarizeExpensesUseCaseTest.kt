package com.example.automate.feature.expenses.domain

import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import com.example.automate.feature.expenses.domain.usecase.ExpensePeriod
import com.example.automate.feature.expenses.domain.usecase.SummarizeExpensesUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тести зведення витрат за період. */
class SummarizeExpensesUseCaseTest {

    private val useCase = SummarizeExpensesUseCase()
    private val day = 86_400_000L
    private val now = 1_000_000_000_000L

    private fun expense(
        category: ExpenseCategory,
        amount: Double,
        ageDays: Int = 0,
        mileage: Int? = null,
    ) = Expense(
        vehicleId = 1,
        category = category,
        amount = amount,
        spentAt = now - ageDays * day,
        mileageKm = mileage,
        liters = null,
        isFullTank = false,
        note = null,
    )

    @Test
    fun `сума за період не включає старіші витрати`() {
        val expenses = listOf(
            expense(ExpenseCategory.FUEL, 1000.0, ageDays = 5),
            expense(ExpenseCategory.REPAIR, 2000.0, ageDays = 10),
            expense(ExpenseCategory.FUEL, 5000.0, ageDays = 40), // поза 30 днями
        )

        val summary = useCase(expenses, ExpensePeriod.MONTH, now)

        assertEquals(3000.0, summary.total, 0.001)
        assertEquals(2, summary.recordCount)
    }

    @Test
    fun `весь час включає всі витрати`() {
        val expenses = listOf(
            expense(ExpenseCategory.FUEL, 1000.0, ageDays = 5),
            expense(ExpenseCategory.FUEL, 5000.0, ageDays = 400),
        )

        val summary = useCase(expenses, ExpensePeriod.ALL, now)

        assertEquals(6000.0, summary.total, 0.001)
    }

    @Test
    fun `частки категорій рахуються від суми періоду`() {
        val expenses = listOf(
            expense(ExpenseCategory.FUEL, 3000.0),
            expense(ExpenseCategory.REPAIR, 1000.0),
        )

        val summary = useCase(expenses, ExpensePeriod.MONTH, now)
        val fuel = summary.byCategory.first { it.category == ExpenseCategory.FUEL }

        assertEquals(0.75, fuel.share, 0.001)
        // Категорії відсортовані за спаданням суми: пальне першим.
        assertEquals(ExpenseCategory.FUEL, summary.byCategory.first().category)
    }

    @Test
    fun `вартість кілометра рахується за двома показаннями пробігу`() {
        val expenses = listOf(
            expense(ExpenseCategory.FUEL, 1000.0, mileage = 1000),
            expense(ExpenseCategory.FUEL, 1000.0, mileage = 2000),
        )

        val summary = useCase(expenses, ExpensePeriod.MONTH, now)

        assertEquals(1000, summary.distanceKm)
        assertEquals(2.0, summary.costPerKm!!, 0.001)
    }

    @Test
    fun `без пробігу вартість кілометра не рахується`() {
        val expenses = listOf(expense(ExpenseCategory.FUEL, 1000.0))

        val summary = useCase(expenses, ExpensePeriod.MONTH, now)

        assertNull(summary.costPerKm)
        assertNull(summary.distanceKm)
    }

    @Test
    fun `порожній список дає нульову суму без падіння`() {
        val summary = useCase(emptyList(), ExpensePeriod.MONTH, now)

        assertEquals(0.0, summary.total, 0.001)
        assertTrue(summary.byCategory.isEmpty())
    }
}
