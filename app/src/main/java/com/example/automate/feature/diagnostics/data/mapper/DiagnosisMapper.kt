package com.example.automate.feature.diagnostics.data.mapper

import com.example.automate.feature.diagnostics.data.remote.dto.AnalyzeResponseDto
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
import com.example.automate.feature.diagnostics.domain.model.Severity

/**
 * Перетворення DTO у доменну модель.
 *
 * Якщо обов'язкових полів немає, повертається null, і викликач трактує це як
 * [com.example.automate.feature.diagnostics.domain.model.DiagnosticError.InvalidResponse].
 */
fun AnalyzeResponseDto.toDomainOrNull(): Diagnosis? {
    val code = code?.takeIf { it.isNotBlank() } ?: return null
    val problem = problem?.takeIf { it.isNotBlank() } ?: return null

    return Diagnosis(
        code = code,
        problem = problem,
        possibleCauses = possible_causes.orEmpty().filter { it.isNotBlank() },
        severity = Severity.fromApi(severity),
        recommendations = recommendations.orEmpty().filter { it.isNotBlank() },
        needsService = needs_service ?: true,
        source = DiagnosisSource.fromApi(source),
        requestId = request_id,
    )
}
