package com.example.automate.feature.diagnostics.domain.model

/**
 * Необов'язковий контекст автомобіля.
 *
 * Передається у запит, щоб модель могла врахувати відомі особливості саме
 * цієї марки чи моделі. Нічого, крім марки, моделі та року, застосунок у
 * зовнішній сервіс не надсилає.
 */
data class VehicleContext(
    val brand: String? = null,
    val model: String? = null,
    val year: Int? = null,
) {
    val isEmpty: Boolean get() = brand == null && model == null && year == null

    companion object {
        val EMPTY = VehicleContext()

        /**
         * Збирає контекст з полів форми. Порожні поля стають null,
         * некоректний рік відкидається без помилки, бо він необов'язковий.
         */
        fun fromInput(brand: String, model: String, year: String): VehicleContext =
            VehicleContext(
                brand = brand.trim().ifEmpty { null },
                model = model.trim().ifEmpty { null },
                year = year.trim().toIntOrNull()?.takeIf { it in 1950..2100 },
            )
    }
}
