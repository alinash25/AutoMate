package com.example.automate.feature.diagnostics.domain.repository

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.VehicleContext

/**
 * Запис готового результату в історію.
 *
 * Сценарій діагностики знає лише про цей контракт, а не про Room:
 * завдяки цьому use case тестується без бази даних.
 */
interface DiagnosticHistoryWriter {
    suspend fun save(diagnosis: Diagnosis, vehicle: VehicleContext = VehicleContext.EMPTY)
}
