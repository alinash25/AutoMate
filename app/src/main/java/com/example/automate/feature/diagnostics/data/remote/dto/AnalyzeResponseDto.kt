package com.example.automate.feature.diagnostics.data.remote.dto

/**
 * Тіло відповіді `POST /analyze`.
 *
 * Імена полів повторюють JSON (snake_case). Усі поля nullable: якщо backend
 * повернув неповну відповідь, mapper перетворить це на
 * `DiagnosticError.InvalidResponse`, а не на падіння застосунку.
 */
data class AnalyzeResponseDto(
    val code: String? = null,
    val problem: String? = null,
    val possible_causes: List<String>? = null,
    val severity: String? = null,
    val recommendations: List<String>? = null,
    val needs_service: Boolean? = null,
    val source: String? = null,
    val request_id: String? = null,
)
