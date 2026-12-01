package com.example.automate

import com.example.automate.network.AnalyzeResponse
import retrofit2.HttpException
import java.io.IOException

/**
 * Стан екрана діагностики.
 *
 * Чотири явні стани сценарію з методички: початковий, завантаження, успіх і помилка.
 * Тримаємо їх одним sealed-типом, щоб інтерфейс не плутав, наприклад, «показуємо
 * результат і водночас індикатор завантаження».
 */
sealed interface DiagnosisState {
    data object Idle : DiagnosisState
    data object Loading : DiagnosisState
    data class Success(val result: AnalyzeResponse) : DiagnosisState
    data class Error(val message: String) : DiagnosisState
}

/**
 * Чиста логіка сценарію діагностики без Android і без мережі.
 *
 * Винесена окремо, щоб її можна було покрити звичайними модульними тестами, а також
 * щоб безпечні повідомлення про помилки формувалися в одному місці. Користувач ніколи
 * не повинен бачити технічні деталі (клас винятку, stack trace, адресу сервера).
 */
object DiagnosticsLogic {

    /** Приводить введений код до канонічного вигляду: верхній регістр без пробілів. */
    fun normalizeCode(raw: String): String = raw.trim().uppercase()

    /** Чи порожній код після нормалізації. */
    fun isBlank(code: String): Boolean = normalizeCode(code).isEmpty()

    /**
     * Безпечне повідомлення для користувача за кодом HTTP-відповіді сервера.
     * Текст не містить технічних деталей і підказує, що робити далі.
     */
    fun httpMessage(status: Int): String = when (status) {
        422 -> "Це не схоже на OBD-II код. Перевірте формат, наприклад P0301."
        404 -> "Для цього коду поки немає пояснення у довіднику."
        in 500..599 -> "Сервер тимчасово недоступний. Спробуйте ще раз трохи згодом."
        else -> "Сервер повернув помилку. Спробуйте ще раз."
    }

    /**
     * Перетворює будь-який виняток мережевого виклику на коротке зрозуміле
     * повідомлення. Жодних технічних секретів назовні не виходить.
     */
    fun friendlyError(error: Throwable): String = when (error) {
        is HttpException -> httpMessage(error.code())
        is IOException ->
            "Не вдалося звʼязатися із сервером. Перевірте, що backend запущено, і повторіть спробу."
        else -> "Не вдалося проаналізувати код. Спробуйте ще раз."
    }

    /** Людська назва рівня серйозності для інтерфейсу. */
    fun severityLabel(severity: String): String = when (severity.lowercase()) {
        "low" -> "низька"
        "medium" -> "середня"
        "high" -> "висока"
        else -> "невідома"
    }
}
