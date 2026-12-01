package com.example.automate.feature.diagnostics.domain

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticHistoryWriter

/** Запам'ятовує збережені результати замість звернення до Room. */
class FakeDiagnosticHistoryWriter : DiagnosticHistoryWriter {

    val saved = mutableListOf<Diagnosis>()
    val savedVehicles = mutableListOf<VehicleContext>()

    override suspend fun save(diagnosis: Diagnosis, vehicle: VehicleContext) {
        saved += diagnosis
        savedVehicles += vehicle
    }
}
