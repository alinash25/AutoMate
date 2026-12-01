package com.example.automate.feature.diagnostics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.diagnostics.data.mapper.toDiagnosticError
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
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
 * Отримує готовий use case через конструктор і не знає ні про HTTP,
 * ні про базу даних, ні про формат JSON.
 */
class DiagnosticsViewModel(
    private val analyzeObdCode: AnalyzeObdCodeUseCase,
    activeVehicle: Flow<Vehicle?> = emptyFlow(),
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosticsScreenState())
    val state: StateFlow<DiagnosticsScreenState> = _state.asStateFlow()

    /** Параметри останнього надісланого запиту, для повтору після помилки. */
    private var lastRequest: Pair<String, VehicleContext>? = null

    init {
        // Активне авто з гаража заповнює поля контексту для AI. Користувач може
        // їх змінити для одного запиту; перемикання авто в гаражі підставляє
        // дані нового авто знову.
        activeVehicle
            .onEach { vehicle -> _state.value = prefillFrom(_state.value, vehicle) }
            .launchIn(viewModelScope)
    }

    fun onCodeChange(value: String) {
        _state.value = _state.value.copy(
            code = value.uppercase(),
            result = DiagnosticsUiState.Idle,
        )
    }

    fun onBrandChange(value: String) {
        _state.value = _state.value.copy(brand = value)
    }

    fun onModelChange(value: String) {
        _state.value = _state.value.copy(model = value)
    }

    fun onYearChange(value: String) {
        // У полі року лишаються лише цифри, щоб не надсилати сміття у промпт.
        _state.value = _state.value.copy(year = value.filter { it.isDigit() }.take(4))
    }

    fun toggleVehicleSection() {
        _state.value = _state.value.copy(
            vehicleSectionExpanded = !_state.value.vehicleSectionExpanded
        )
    }

    fun analyze() {
        val current = _state.value
        submit(
            code = current.code,
            vehicle = VehicleContext.fromInput(
                brand = current.brand,
                model = current.model,
                year = current.year,
            ),
        )
    }

    /** Повторює останній запит, не чіпаючи введені дані. */
    fun retry() {
        val previous = lastRequest
        if (previous != null) {
            submit(previous.first, previous.second)
        } else {
            analyze()
        }
    }

    /** Скидає результат, залишаючи екран готовим до нового запиту. */
    fun clearResult() {
        _state.value = _state.value.copy(result = DiagnosticsUiState.Idle)
    }

    private fun submit(code: String, vehicle: VehicleContext) {
        if (_state.value.isLoading) {
            // Захист від подвійного натискання: активний запит не дублюється.
            return
        }

        lastRequest = code to vehicle
        _state.value = _state.value.copy(result = DiagnosticsUiState.Loading)

        viewModelScope.launch {
            val result = analyzeObdCode(code, vehicle)

            _state.value = _state.value.copy(
                result = result.fold(
                    onSuccess = { DiagnosticsUiState.Success(it) },
                    onFailure = { toResultState(it, code) },
                )
            )
        }
    }

    /**
     * «Код коректний, але пояснення немає» не є технічною помилкою,
     * а відсутність придатного результату, тому для нього окремий стан.
     */
    private fun toResultState(throwable: Throwable, code: String): DiagnosticsUiState =
        when (val error = throwable.toDiagnosticError()) {
            DiagnosticError.UnknownCode -> DiagnosticsUiState.NoResult(code)
            else -> DiagnosticsUiState.Error(error)
        }

    companion object {
        /**
         * Підставляє марку, модель і рік активного авто в поля контексту.
         * Без авто поля не чіпаються: те, що користувач увів вручну, лишається.
         */
        fun prefillFrom(state: DiagnosticsScreenState, vehicle: Vehicle?): DiagnosticsScreenState =
            if (vehicle == null) {
                state.copy(vehicle = null)
            } else {
                state.copy(
                    vehicle = vehicle,
                    brand = vehicle.brand,
                    model = vehicle.model,
                    year = vehicle.year?.toString().orEmpty(),
                )
            }
    }
}
