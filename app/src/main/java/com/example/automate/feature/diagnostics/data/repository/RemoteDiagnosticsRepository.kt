package com.example.automate.feature.diagnostics.data.repository

import com.example.automate.feature.diagnostics.data.mapper.toDiagnosticError
import com.example.automate.feature.diagnostics.data.mapper.toDomainOrNull
import com.example.automate.feature.diagnostics.data.remote.DiagnosticsApi
import com.example.automate.feature.diagnostics.data.remote.dto.AnalyzeRequestDto
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Реальна реалізація: розбір приходить від backend через HTTP. */
class RemoteDiagnosticsRepository(
    private val api: DiagnosticsApi,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DiagnosticsRepository {

    override suspend fun analyze(
        code: String,
        vehicle: VehicleContext,
    ): Result<Diagnosis> =
        withContext(dispatcher) {
            try {
                val dto = api.analyze(
                    AnalyzeRequestDto(
                        code = code,
                        brand = vehicle.brand,
                        model = vehicle.model,
                        year = vehicle.year,
                    )
                )
                val diagnosis = dto.toDomainOrNull()
                    ?: return@withContext Result.failure(DiagnosticError.InvalidResponse)
                Result.success(diagnosis)
            } catch (error: Throwable) {
                Result.failure(error.toDiagnosticError())
            }
        }
}
