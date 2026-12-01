package com.example.automate.ui

import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val listFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("uk", "UA"))

fun formatTimestamp(millis: Long): String = listFormat.format(Date(millis))

/** Людиночитна назва рівня серйозності. */
fun severityLabel(severity: String): String = when (severity) {
    "low" -> "низька"
    "medium" -> "середня"
    "high" -> "висока"
    else -> "невизначена"
}

/**
 * Безпечне повідомлення про помилку для показу користувачеві.
 *
 * Навмисно не містить назви виключення, адреси сервера чи stack trace: технічні
 * деталі не повинні потрапляти ні в інтерфейс, ні в локальну історію.
 */
fun friendlyError(error: Throwable): String = when (error) {
    is HttpException -> when (error.code()) {
        422 -> "Це не схоже на OBD-II код. Перевірте формат, наприклад P0301."
        404 -> "Для цього коду поки немає пояснення у довіднику."
        in 500..599 -> "Сервер тимчасово недоступний. Спробуйте ще раз трохи згодом."
        else -> "Сервер повернув помилку. Спробуйте ще раз."
    }
    is IOException ->
        "Не вдалося звʼязатися із сервером. Перевірте, що backend запущено, і повторіть спробу."
    else -> "Не вдалося проаналізувати код. Спробуйте ще раз."
}
