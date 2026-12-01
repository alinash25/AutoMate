package com.example.automate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.automate.AutoMateApplication
import com.example.automate.data.ActiveVehicleStore
import com.example.automate.data.GarageRepository
import com.example.automate.data.MaintenanceRepository
import com.example.automate.data.local.MaintenanceRecordEntity
import com.example.automate.data.local.VehicleEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MaintenanceUiState {
    data object Loading : MaintenanceUiState
    /** Активного авто немає: журнал не має до чого прив'язатися. */
    data object NoVehicle : MaintenanceUiState
    data class Ready(
        val vehicle: VehicleEntity,
        val records: List<MaintenanceRecordEntity>,
        val totalCost: Double,
    ) : MaintenanceUiState
}

/**
 * Журнал обслуговування активного авто.
 *
 * Перемикання активного авто в гаражі одразу перемикає і журнал: потік записів
 * перепідписується через `flatMapLatest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModel(
    private val repository: MaintenanceRepository,
    garageRepository: GarageRepository,
    activeVehicleStore: ActiveVehicleStore,
) : ViewModel() {

    val uiState: StateFlow<MaintenanceUiState> = activeVehicleStore.activeVehicleId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(MaintenanceUiState.NoVehicle)
            } else {
                combine(garageRepository.observeById(id), repository.observeForVehicle(id)) { vehicle, records ->
                    if (vehicle == null) {
                        MaintenanceUiState.NoVehicle
                    } else {
                        MaintenanceUiState.Ready(vehicle, records, records.sumOf { it.cost ?: 0.0 })
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MaintenanceUiState.Loading)

    fun add(record: MaintenanceRecordEntity) {
        viewModelScope.launch { repository.add(record) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    companion object {
        fun factory(application: AutoMateApplication): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    MaintenanceViewModel(
                        application.maintenanceRepository,
                        application.garageRepository,
                        application.activeVehicleStore,
                    )
                }
            }
    }
}
