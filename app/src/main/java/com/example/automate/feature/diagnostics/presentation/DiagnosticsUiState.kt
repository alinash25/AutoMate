package com.example.automate.feature.diagnostics.presentation

import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.garage.domain.model.Vehicle

/**
 * Стан результату сценарію діагностики.
 *
 * Чотири стани за вимогою лабораторної роботи 5: початковий, завантаження,
 * успіх і помилка. Повтор запиту це окрема дія
 * ([DiagnosticsViewModel.retry]), а не повторне натискання основної кнопки.
 */
sealed interface DiagnosticsUiState {

    data object Idle : DiagnosticsUiState

    data object Loading : DiagnosticsUiState

    data class Success(val diagnosis: Diagnosis) : DiagnosticsUiState

    data class Error(val error: DiagnosticError) : DiagnosticsUiState {
        /** Чи має сенс показувати кнопку «Повторити». */
        val canRetry: Boolean get() = error.recoverable
    }
}

/**
 * Повний стан екрана: введений код окремо від стану результату, щоб помилка
 * або повторний запит не стирали введене користувачем.
 */
data class DiagnosticsScreenState(
    /** Активне авто з гаража; його марка, модель і рік ідуть у запит. */
    val vehicle: Vehicle? = null,
    val code: String = "",
    val result: DiagnosticsUiState = DiagnosticsUiState.Idle,
) {
    val isLoading: Boolean get() = result is DiagnosticsUiState.Loading
}
