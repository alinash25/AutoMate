package com.example.automate.feature.diagnostics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.diagnostics.data.mapper.toDiagnosticError
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.usecase.AnalyzeObdCodeUseCase
import com.example.automate.feature.garage.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel екрана діагностики.
 *
 * Отримує готовий use case через конструктор і більше не знає ні про HTTP,
 * ні про базу даних, ні про формат JSON.
 */
class DiagnosticsViewModel(
    private val analyzeObdCode: AnalyzeObdCodeUseCase,
    activeVehicle: Flow<Vehicle?> = emptyFlow(),
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosticsScreenState())
    val state: StateFlow<DiagnosticsScreenState> = _state.asStateFlow()

    init {
        // Активне авто приходить потоком з гаража (через AppContainer);
        // ViewModel не знає, що за ним стоять Room і SharedPreferences.
        activeVehicle
            .onEach { _state.value = _state.value.copy(vehicle = it) }
            .launchIn(viewModelScope)
    }

    /** Код останнього надісланого запиту, для повтору після помилки. */
    private var lastSubmittedCode: String? = null

    fun onCodeChange(value: String) {
        _state.value = DiagnosticsScreenState(code = value.uppercase(), vehicle = _state.value.vehicle)
    }

    fun analyze() {
        submit(_state.value.code)
    }

    /** Повторює останній невдалий запит, не чіпаючи введені дані. */
    fun retry() {
        submit(lastSubmittedCode ?: _state.value.code)
    }

    /** Скидає результат, залишаючи екран готовим до нового запиту. */
    fun clearResult() {
        _state.value = _state.value.copy(result = DiagnosticsUiState.Idle)
    }

    private fun submit(code: String) {
        if (_state.value.isLoading) {
            // Захист від подвійного натискання: активний запит не дублюється.
            return
        }

        lastSubmittedCode = code
        _state.value = _state.value.copy(result = DiagnosticsUiState.Loading)

        viewModelScope.launch {
            val vehicle = _state.value.vehicle
            val context = vehicle?.let {
                VehicleContext(brand = it.brand, model = it.model, year = it.year)
            } ?: VehicleContext.EMPTY
            val result = analyzeObdCode(code, context)

            _state.value = _state.value.copy(
                result = result.fold(
                    onSuccess = { DiagnosticsUiState.Success(it) },
                    onFailure = { DiagnosticsUiState.Error(it.toDiagnosticError()) },
                )
            )
        }
    }
}
