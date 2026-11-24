package com.example.automate.feature.diagnostics.domain.model

/**
 * Результат діагностики у вигляді, незалежному від формату API.
 *
 * Модель екрана більше не є моделлю JSON: перейменування поля на backend
 * зачіпає лише mapper у шарі data.
 */
data class Diagnosis(
    val code: String,
    val problem: String,
    val possibleCauses: List<String>,
    val severity: Severity,
    val recommendations: List<String>,
    val needsService: Boolean,
    /** Звідки взявся розбір: довідник, структура коду або модель. */
    val source: DiagnosisSource = DiagnosisSource.UNKNOWN,
    /** Ідентифікатор запиту для звірки з логами backend; може бути відсутній. */
    val requestId: String? = null,
)
