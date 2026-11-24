package com.example.automate.feature.diagnostics.data.repository

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
import com.example.automate.feature.diagnostics.domain.model.Severity
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticsRepository
import kotlinx.coroutines.delay

/**
 * Друга реалізація того самого контракту: працює без мережі й без backend.
 *
 * Використовується у тестах і в режимі локальної розробки
 * (`AppContainer.USE_FAKE_DIAGNOSTICS = false`). Має два режими: «успіх» і
 * «помилка», тому поведінку інтерфейсу при збої можна показати без вимикання
 * сервера.
 */
class FakeDiagnosticsRepository(
    private val error: DiagnosticError? = null,
    private val delayMillis: Long = 0,
    private val diagnosis: Diagnosis? = null,
) : DiagnosticsRepository {

    val requestedCodes = mutableListOf<String>()
    val requestedVehicles = mutableListOf<VehicleContext>()

    override suspend fun analyze(
        code: String,
        vehicle: VehicleContext,
    ): Result<Diagnosis> {
        requestedCodes += code
        requestedVehicles += vehicle

        if (delayMillis > 0) {
            delay(delayMillis)
        }

        error?.let { return Result.failure(it) }

        return Result.success(diagnosis ?: defaultDiagnosis(code))
    }

    private fun defaultDiagnosis(code: String) = Diagnosis(
        code = code,
        problem = "Ефективність каталітичного нейтралізатора нижча за поріг (банк 1).",
        possibleCauses = listOf(
            "Зношений каталітичний нейтралізатор",
            "Несправний лямбда-зонд після каталізатора",
            "Витік у випускній системі перед датчиком",
            "Пропуски запалювання, що перегрівають каталізатор",
        ),
        severity = Severity.MEDIUM,
        recommendations = listOf(
            "Перевірити показання лямбда-зондів до і після каталізатора",
            "Оглянути випускну систему на предмет витоків",
            "Виключити пропуски запалювання перед заміною каталізатора",
        ),
        needsService = true,
        source = DiagnosisSource.MOCK,
        requestId = "fake-request",
    )
}
