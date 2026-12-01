package com.example.automate.feature.diagnostics.data.history

import com.example.automate.data.HistoryRepository
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.ui.sourceLabel
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticHistoryWriter

/**
 * Адаптер між сценарієм діагностики та локальним сховищем історії.
 *
 * Тут і тільки тут доменна модель перетворюється на текст для збереження,
 * тому ViewModel більше не займається форматуванням.
 */
class RoomDiagnosticHistoryWriter(
    private val historyRepository: HistoryRepository,
) : DiagnosticHistoryWriter {

    override suspend fun save(diagnosis: Diagnosis, vehicle: VehicleContext) {
        historyRepository.save(
            code = diagnosis.code,
            problem = diagnosis.problem,
            severity = diagnosis.severity.name.lowercase(),
            needsService = diagnosis.needsService,
            details = formatDetails(diagnosis),
            vehicle = formatVehicle(vehicle),
        )
    }

    companion object {

        /** Марка, модель і рік одним рядком, або null, якщо авто не вибрано. */
        fun formatVehicle(vehicle: VehicleContext): String? = listOfNotNull(
            vehicle.brand?.takeIf { it.isNotBlank() },
            vehicle.model?.takeIf { it.isNotBlank() },
            vehicle.year?.toString(),
        ).joinToString(" ").ifBlank { null }

        fun formatDetails(diagnosis: Diagnosis): String = buildString {
            appendLine("Код: ${diagnosis.code}")
            appendLine("Проблема: ${diagnosis.problem}")
            appendLine("Серйозність: ${diagnosis.severity.name.lowercase()}")
            if (diagnosis.possibleCauses.isNotEmpty()) {
                appendLine("Можливі причини:")
                diagnosis.possibleCauses.forEach { appendLine("• $it") }
            }
            if (diagnosis.recommendations.isNotEmpty()) {
                appendLine("Рекомендації:")
                diagnosis.recommendations.forEach { appendLine("• $it") }
            }
            appendLine("Потрібен сервіс: ${if (diagnosis.needsService) "Так" else "Ні"}")
            append("Джерело розбору: ${sourceLabel(diagnosis.source)}")
        }
    }
}
