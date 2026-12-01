package com.example.automate.feature.diagnostics.presentation

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.garage.domain.model.Vehicle

/**
 * Стан результату сценарію діагностики.
 *
 * [NoResult] свідомо відокремлений від [Error]: «система опрацювала запит, але
 * придатного результату немає» не є збоєм. Користувач у цьому стані бачить
 * чесне обмеження і наступний крок, а не повідомлення про помилку.
 */
sealed interface DiagnosticsUiState {

    data object Idle : DiagnosticsUiState

    data object Loading : DiagnosticsUiState

    data class Success(val diagnosis: Diagnosis) : DiagnosticsUiState

    /** Запит опрацьовано, але придатного розбору немає. */
    data class NoResult(val code: String) : DiagnosticsUiState

    data class Error(val error: DiagnosticError) : DiagnosticsUiState {
        /** Чи має сенс показувати кнопку «Повторити». */
        val canRetry: Boolean get() = error.recoverable
    }
}

/**
 * Повний стан екрана: введені дані окремо від стану результату, щоб помилка
 * або повторний запит не стирали введене користувачем.
 */
data class DiagnosticsScreenState(
    /** Активне авто з гаража; його марка, модель і рік ідуть у запит. */
    val vehicle: Vehicle? = null,
    val code: String = "",
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val vehicleSectionExpanded: Boolean = false,
    val result: DiagnosticsUiState = DiagnosticsUiState.Idle,
) {
    val isLoading: Boolean get() = result is DiagnosticsUiState.Loading

    val hasVehicleInput: Boolean
        get() = brand.isNotBlank() || model.isNotBlank() || year.isNotBlank()

    /** Поля контексту збігаються з активним авто, тобто користувач їх не змінював. */
    val usesActiveVehicle: Boolean
        get() = vehicle != null && brand == vehicle.brand && model == vehicle.model &&
            year == (vehicle.year?.toString() ?: "")
}
