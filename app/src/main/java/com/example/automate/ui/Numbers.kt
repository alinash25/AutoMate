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

/** Відсоток частки: «34 %». */
fun formatPercent(share: Double): String = "${(share * 100).roundToInt()} %"

/**
 * Залишок до обслуговування у словах.
 *
 * Відʼємні значення показуються як прострочення, бо «-500 км» водієві нічого
 * не каже, а «прострочено на 500 км» каже.
 */
fun formatKmLeft(kmLeft: Int): String = when {
    kmLeft < 0 -> "прострочено на ${groupDigits(abs(kmLeft))} км"
    else -> "ще ${groupDigits(kmLeft)} км"
}

fun formatDaysLeft(daysLeft: Int): String = when {
    daysLeft < 0 -> "прострочено на ${abs(daysLeft)} ${dayWord(abs(daysLeft))}"
    else -> "ще $daysLeft ${dayWord(daysLeft)}"
}

/** Українські форми слова «день» за правилом числівників. */
private fun dayWord(days: Int): String {
    val mod100 = days % 100
    val mod10 = days % 10
    return when {
        mod100 in 11..14 -> "днів"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дні"
        else -> "днів"
    }
}

/** Витрата пального: «7,4 л/100 км». */
fun formatConsumption(litersPer100Km: Double): String =
    "${formatDecimal(litersPer100Km, 1)} л/100 км"

/** Обʼєм пального: «48,2 л». */
fun formatLiters(liters: Double): String = "${formatDecimal(liters, 2)} л"

/**
 * Дробове число з комою як десятковим розділювачем.
 *
 * Кома, а не точка: в українському записі десятковий розділювач це кома, і
 * «7.4 л/100 км» на екрані читається як помилка форматування.
 */
fun formatDecimal(value: Double, digits: Int): String =
    String.format(ukraine, "%.${digits}f", value).replace('.', ',')
