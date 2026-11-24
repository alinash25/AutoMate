package com.example.automate.feature.diagnostics.data.remote.dto

/** Тіло запиту `POST /analyze`. Формат JSON, не доменна модель. */
data class AnalyzeRequestDto(
    val code: String,
    val brand: String? = null,
    val model: String? = null,
    val year: Int? = null,
)
