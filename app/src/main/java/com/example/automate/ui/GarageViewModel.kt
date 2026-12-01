package com.example.automate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.automate.AutoMateApplication
import com.example.automate.data.ActiveVehicleStore
import com.example.automate.data.GarageRepository
import com.example.automate.data.VehicleInfo
import com.example.automate.data.local.VehicleEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GarageUiState {
    data object Loading : GarageUiState
    data object Empty : GarageUiState
    data class Vehicles(val items: List<VehicleEntity>, val activeId: Long?) : GarageUiState
}

/**
 * ViewModel гаража і форми авто.
 *
 * Список приходить потоком з Room, тому після додавання, редагування чи
 * видалення екран оновлюється сам, без ручного перезавантаження.
 */
class GarageViewModel(
    private val repository: GarageRepository,
    activeVehicleStore: ActiveVehicleStore,
) : ViewModel() {

    val uiState: StateFlow<GarageUiState> =
        combine(repository.observeAll(), activeVehicleStore.activeVehicleId) { list, activeId ->
            if (list.isEmpty()) GarageUiState.Empty else GarageUiState.Vehicles(list, activeId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GarageUiState.Loading)

    fun select(id: Long) = repository.setActive(id)

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    /** Зберігає авто з форми: нове, якщо [id] == null, інакше оновлює наявне. */
    fun save(id: Long?, info: VehicleInfo, onDone: () -> Unit) {
        viewModelScope.launch {
            if (id == null) repository.add(info) else repository.update(id, info)
            onDone()
        }
    }

    suspend fun load(id: Long): VehicleEntity? = repository.findById(id)

    companion object {
        fun factory(application: AutoMateApplication): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    GarageViewModel(application.garageRepository, application.activeVehicleStore)
                }
            }
    }
}
