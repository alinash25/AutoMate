package com.example.automate.ui

import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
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

/** Людиночитна назва джерела розбору. */
fun sourceLabel(source: DiagnosisSource): String = when (source) {
    DiagnosisSource.KNOWLEDGE_BASE -> "довідник несправностей"
    DiagnosisSource.CODE_STRUCTURE -> "структура коду (без приладової діагностики)"
    DiagnosisSource.AI_MODEL -> "модель Gemini"
    DiagnosisSource.MOCK -> "тестове джерело"
    DiagnosisSource.UNKNOWN -> "не вказано"
}
