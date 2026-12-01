package com.example.automate.feature.diagnostics.domain.repository

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.VehicleContext

/**
 * Джерело розбору OBD-II кодів.
 *
 * Інтерфейс живе у domain і не знає ні про Retrofit, ні про JSON.
 * Реалізації: [com.example.automate.feature.diagnostics.data.repository.RemoteDiagnosticsRepository]
 * і [com.example.automate.feature.diagnostics.data.repository.FakeDiagnosticsRepository].
 */
interface DiagnosticsRepository {

    /**
     * Повертає розбір коду або помилку категорії
     * [com.example.automate.feature.diagnostics.domain.model.DiagnosticError].
     *
     * @param vehicle необов'язковий контекст автомобіля (активне авто з гаража)
     */
    suspend fun analyze(
        code: String,
        vehicle: VehicleContext = VehicleContext.EMPTY,
    ): Result<Diagnosis>
}
