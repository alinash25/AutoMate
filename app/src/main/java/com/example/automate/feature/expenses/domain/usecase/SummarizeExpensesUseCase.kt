package com.example.automate.feature.expenses.domain.usecase

import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory

/** Період, за який показується зведення витрат. */
enum class ExpensePeriod(val label: String, val days: Int?) {
    MONTH("30 днів", 30),
    QUARTER("90 днів", 90),
    YEAR("Рік", 365),
    ALL("Весь час", null),
}

/** Сума витрат за однією категорією разом з часткою від загальної суми. */
data class CategoryTotal(
    val category: ExpenseCategory,
    val amount: Double,
    val share: Double,
    val count: Int,
)

/** Зведення витрат за вибраний період. */
data class ExpenseSummary(
    val period: ExpensePeriod,
    val total: Double,
    val byCategory: List<CategoryTotal>,
    val distanceKm: Int?,
    val costPerKm: Double?,
    val recordCount: Int,
)

/**
 * Будує зведення витрат за період.
 *
 * Вартість кілометра рахується лише тоді, коли в періоді є щонайменше дві
 * витрати з указаним пробігом: без відомої пройденої відстані така цифра була б
 * вигадкою.
 */
class SummarizeExpensesUseCase {

    operator fun invoke(
        expenses: List<Expense>,
        period: ExpensePeriod,
        nowMillis: Long,
    ): ExpenseSummary {
        val from = period.days?.let { nowMillis - it * MILLIS_PER_DAY }
        val inPeriod = expenses.filter { from == null || it.spentAt >= from }

        val total = inPeriod.sumOf { it.amount }

        val byCategory = inPeriod
            .groupBy { it.category }
            .map { (category, items) ->
                val amount = items.sumOf { it.amount }
                CategoryTotal(
                    category = category,
                    amount = amount,
                    share = if (total > 0) amount / total else 0.0,
                    count = items.size,
                )
            }
            .sortedByDescending { it.amount }

        val mileages = inPeriod.mapNotNull { it.mileageKm }.sorted()
        val distance = if (mileages.size >= 2) {
            (mileages.last() - mileages.first()).takeIf { it > 0 }
        } else {
            null
        }

        return ExpenseSummary(
            period = period,
            total = total,
            byCategory = byCategory,
            distanceKm = distance,
            costPerKm = distance?.let { total / it },
            recordCount = inPeriod.size,
        )
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
