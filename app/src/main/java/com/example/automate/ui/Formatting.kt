package com.example.automate.ui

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
