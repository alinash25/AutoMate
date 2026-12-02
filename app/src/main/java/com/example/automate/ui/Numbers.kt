package com.example.automate.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val ukraine: Locale = Locale.forLanguageTag("uk-UA")
private val dateOnlyFormat = SimpleDateFormat("dd.MM.yyyy", ukraine)

/** Дата без часу: для записів ТО година не має значення. */
fun formatDate(millis: Long): String = dateOnlyFormat.format(Date(millis))

/** Пробіг з розділювачем тисяч: «172 400 км». */
fun formatMileage(km: Int): String = "${groupDigits(km)} км"

fun formatKm(km: Int): String = "${groupDigits(km)} км"

/** Сума у гривнях: «1 240 ₴», «1 240,50 ₴». Копійки лише тоді, коли вони є. */
fun formatMoney(amount: Double): String {
    val cents = (amount * 100).roundToInt()
    val whole = abs(cents) / 100
    val fraction = abs(cents) % 100
    val body = if (fraction == 0) {
        groupDigits(whole)
    } else {
        "${groupDigits(whole)},${fraction.toString().padStart(2, '0')}"
    }
    return if (cents < 0) "-$body ₴" else "$body ₴"
}

internal fun groupDigits(value: Int): String {
    val digits = abs(value).toString().reversed().chunked(3).joinToString("\u202F").reversed()
    return if (value < 0) "-$digits" else digits
}
