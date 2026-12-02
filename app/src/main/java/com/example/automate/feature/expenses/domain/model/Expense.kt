package com.example.automate.feature.expenses.domain.model

/**
 * Категорія витрати.
 *
 * Пальне відокремлене від решти, бо лише для нього мають сенс літри, ціна за
 * літр і розрахунок середньої витрати.
 */
enum class ExpenseCategory(val label: String) {
    FUEL("Пальне"),
    SERVICE("Обслуговування"),
    REPAIR("Ремонт"),
    INSURANCE("Страхування"),
    TAX("Податки і збори"),
    PARKING("Паркування і мийка"),
    OTHER("Інше"),
    ;

    val requiresLiters: Boolean
        get() = this == FUEL

    companion object {
        fun fromStorage(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

/**
 * Одна витрата на автомобіль.
 *
 * Для заправок заповнюються [liters] і [mileageKm], бо без них неможливо
 * порахувати витрату пального. [isFullTank] відрізняє повну заправку від
 * часткової: метод розрахунку працює лише на повних (див.
 * `CalculateFuelConsumptionUseCase`).
 */
data class Expense(
    val id: Long = 0,
    val vehicleId: Long,
    val category: ExpenseCategory,
    val amount: Double,
    val spentAt: Long,
    val mileageKm: Int?,
    val liters: Double?,
    val isFullTank: Boolean,
    val note: String?,
) {
    /** Ціна за літр, якщо її можна обчислити з суми та обʼєму. */
    val pricePerLiter: Double?
        get() = liters?.takeIf { it > 0 }?.let { amount / it }
}
