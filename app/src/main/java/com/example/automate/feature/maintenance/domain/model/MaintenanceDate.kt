package com.example.automate.feature.maintenance.domain.model

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** Дата виконаної роботи у формі: «дд.мм.рррр», не в майбутньому (правило лаб. 4). */
object MaintenanceDate {

    private fun format() = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("uk-UA"))
        .apply { isLenient = false }

    fun format(millis: Long): String = format().format(millis)

    fun parse(raw: String): Long? = try {
        format().parse(raw.trim())?.time
    } catch (e: ParseException) {
        null
    }

    /** Текст помилки або null, якщо дата коректна. */
    fun error(raw: String, now: Long): String? {
        val parsed = parse(raw) ?: return "Дата у форматі дд.мм.рррр"
        return if (parsed > now) "Дата не може бути в майбутньому" else null
    }
}
