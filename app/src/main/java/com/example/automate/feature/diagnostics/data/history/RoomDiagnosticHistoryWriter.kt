package com.example.automate.feature.diagnostics.data.history

import com.example.automate.data.HistoryRepository
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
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

        /** Марка, модель і рік одним рядком, або null, якщо їх не вказали. */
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
            append("Джерело розбору: ${storedSourceLabel(diagnosis.source)}")
        }

        /**
         * Назва джерела для збереженого тексту.
         *
         * Свідомо не використовує `sourceLabel()` з шару UI: шар data не має
         * залежати від presentation, а текст у базі не повинен змінюватися
         * разом з формулюваннями на екрані.
         */
        private fun storedSourceLabel(source: DiagnosisSource): String = when (source) {
            DiagnosisSource.KNOWLEDGE_BASE -> "довідник несправностей"
            DiagnosisSource.CODE_STRUCTURE -> "структура коду"
            DiagnosisSource.AI_MODEL -> "модель Gemini"
            DiagnosisSource.MOCK -> "тестове джерело"
            DiagnosisSource.UNKNOWN -> "не вказано"
        }
    }
}
