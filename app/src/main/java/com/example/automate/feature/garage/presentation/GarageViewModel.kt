package com.example.automate.feature.garage.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.model.VehicleInfo
import com.example.automate.feature.garage.domain.repository.GarageRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GarageUiState {
    data object Loading : GarageUiState
    data object Empty : GarageUiState
    data class Vehicles(val items: List<Vehicle>, val activeId: Long?) : GarageUiState
}

/**
 * ViewModel гаража і форми авто.
 *
 * Отримує [GarageRepository] через конструктор (з `AppContainer`), а не
 * дістає його з `Application`, як у лаб. 4. Тому перевіряється з fake-гаражем.
 */
class GarageViewModel(
    private val repository: GarageRepository,
) : ViewModel() {

    val uiState: StateFlow<GarageUiState> =
        combine(repository.observeVehicles(), repository.activeVehicleId) { list, activeId ->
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

    suspend fun load(id: Long): Vehicle? = repository.find(id)
}
