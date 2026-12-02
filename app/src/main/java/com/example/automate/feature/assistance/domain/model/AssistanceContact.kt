package com.example.automate.feature.assistance.domain.model

/** Вид допомоги на дорозі. */
enum class AssistanceKind(val label: String) {
    SERVICE("Автосервіс"),
    TOWING("Евакуатор"),
    TIRE("Шиномонтаж"),
    EMERGENCY("Екстрені служби"),
    ;

    companion object {
        /** Безпечне читання з бази: невідоме значення не має валити екран. */
        fun fromStorage(raw: String?): AssistanceKind =
            entries.firstOrNull { it.name == raw } ?: SERVICE
    }
}

/**
 * Контакт допомоги на дорозі.
 *
 * [phone] зберігається у форматі E.164 без пробілів, бо саме такий рядок
 * коректно приймає `Intent.ACTION_DIAL`.
 */
data class AssistanceContact(
    val id: String,
    val name: String,
    val kind: AssistanceKind,
    val city: String,
    val phone: String,
    val description: String,
    val isNationwide: Boolean,
)
