package com.example.automate.feature.diagnostics.domain.usecase

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticsRepository

/**
 * Прикладний сценарій: перевірити введений код, отримати розбір і зберегти
 * готовий результат в історію.
 *
 * Залежності приходять через конструктор, тому сценарій перевіряється
 * без мережі й без бази даних.
 */
class AnalyzeObdCodeUseCase(
    private val repository: DiagnosticsRepository,
    private val historyWriter: DiagnosticHistoryWriter,
) {

    suspend operator fun invoke(
        rawCode: String,
        vehicle: VehicleContext = VehicleContext.EMPTY,
    ): Result<Diagnosis> {
        val code = rawCode.trim().uppercase()

        if (code.isEmpty()) {
            return Result.failure(DiagnosticError.EmptyCode)
        }

        val result = repository.analyze(code, vehicle)

        // Історія поповнюється лише готовим результатом.
        result.getOrNull()?.let { diagnosis ->
            historyWriter.save(diagnosis, vehicle)
        }

        return result
    }
}
