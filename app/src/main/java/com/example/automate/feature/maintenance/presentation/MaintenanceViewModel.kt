package com.example.automate.feature.maintenance.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.repository.GarageRepository
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MaintenanceUiState {
    data object Loading : MaintenanceUiState
    /** Активного авто немає: журнал не має до чого прив'язатися. */
    data object NoVehicle : MaintenanceUiState
    data class Ready(
        val vehicle: Vehicle,
        val records: List<MaintenanceRecord>,
        val totalCost: Double,
    ) : MaintenanceUiState
}

/**
 * Журнал ТО активного авто. Обидва репозиторії приходять через конструктор,
 * тому перемикання авто і підсумок витрат перевіряються JVM-тестом.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModel(
    private val repository: MaintenanceRepository,
    garageRepository: GarageRepository,
) : ViewModel() {

    val uiState: StateFlow<MaintenanceUiState> = garageRepository.observeActive()
        .flatMapLatest { vehicle ->
            if (vehicle == null) {
                flowOf(MaintenanceUiState.NoVehicle)
            } else {
                repository.observeForVehicle(vehicle.id).map { records ->
                    MaintenanceUiState.Ready(vehicle, records, totalCost(records))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MaintenanceUiState.Loading)

    fun add(record: MaintenanceRecord) {
        viewModelScope.launch { repository.add(record) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    companion object {
        fun totalCost(records: List<MaintenanceRecord>): Double = records.sumOf { it.cost ?: 0.0 }
    }
}
