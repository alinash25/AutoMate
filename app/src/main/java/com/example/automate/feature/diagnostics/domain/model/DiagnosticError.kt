package com.example.automate.feature.diagnostics.domain.model

/**
 * Категорії помилок сценарію діагностики.
 *
 * Замість довільних рядків із текстом виключення сценарій повертає одну з
 * визначених категорій. [userMessage] призначений для показу користувачу,
 * [recoverable] означає, що має сенс повторити той самий запит.
 */
sealed class DiagnosticError(
    val userMessage: String,
    val recoverable: Boolean,
) : Exception(userMessage) {

    /** Поле коду порожнє, запит навіть не надсилався. */
    data object EmptyCode : DiagnosticError(
        userMessage = "Введіть OBD-II код",
        recoverable = false,
    )

    /** Код не відповідає формату (422 від backend). */
    data object InvalidCode : DiagnosticError(
        userMessage = "Код має виглядати як P0301: літера P, C, B або U і чотири цифри",
        recoverable = false,
    )

    /** Код коректний, але пояснення немає (404 від backend). */
    data object UnknownCode : DiagnosticError(
        userMessage = "Для цього коду поки немає пояснення",
        recoverable = false,
    )

    /** Backend недосяжний: не запущено, інша мережа, немає інтернету. */
    data object NoConnection : DiagnosticError(
        userMessage = "Немає з'єднання з сервером діагностики. " +
            "Перевірте, що backend запущено і пристрій у тій самій мережі",
        recoverable = true,
    )

    /** Запит не завершився за відведений час. */
    data object Timeout : DiagnosticError(
        userMessage = "Сервер не відповів вчасно. Спробуйте ще раз",
        recoverable = true,
    )

    /** Джерело розборів недоступне (503 / 504 від backend). */
    data object ServiceUnavailable : DiagnosticError(
        userMessage = "Сервіс аналізу тимчасово недоступний. Спробуйте пізніше",
        recoverable = true,
    )

    /** Відповідь не розібралася: несподіваний формат або порожнє тіло. */
    data object InvalidResponse : DiagnosticError(
        userMessage = "Сервер повернув відповідь у несподіваному форматі",
        recoverable = true,
    )

    /** Решта випадків. */
    data object Unknown : DiagnosticError(
        userMessage = "Не вдалося виконати діагностику. Спробуйте ще раз",
        recoverable = true,
    )
}
