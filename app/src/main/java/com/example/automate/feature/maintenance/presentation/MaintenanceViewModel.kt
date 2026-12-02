package com.example.automate.feature.maintenance.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.garage.domain.repository.ActiveVehicleStore
import com.example.automate.feature.garage.domain.repository.VehicleRepository
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.maintenance.domain.usecase.ComputeServiceRemindersUseCase
import com.example.automate.feature.maintenance.domain.usecase.ServiceReminder
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository
import com.example.automate.feature.maintenance.domain.model.MaintenanceDate
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Стан екрана обслуговування. */
sealed interface MaintenanceUiState {

    /** Гараж порожній: без авто журнал не має до чого привʼязатися. */
    data object NoVehicle : MaintenanceUiState

    data class Content(
        val vehicle: Vehicle,
        val reminders: List<ServiceReminder>,
        val records: List<MaintenanceRecord>,
    ) : MaintenanceUiState
}

/** Стан форми запису про виконану роботу. */
data class MaintenanceFormState(
    val type: MaintenanceType = MaintenanceType.OIL_CHANGE,
    val date: String = "",
    val dateError: String? = null,
    val mileage: String = "",
    val cost: String = "",
    val serviceName: String = "",
    val note: String = "",
    val mileageError: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

/**
 * ViewModel журналу обслуговування активного авто. Залежності приходять через
 * конструктор, тому перевіряється без Room. Нагадування обчислюються з записів
 * і пробігу, а не зберігаються: збережене застаріло б з кожним новим пробігом.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModel(
    private val repository: MaintenanceRepository,
    private val vehicleRepository: VehicleRepository,
    private val activeVehicleStore: ActiveVehicleStore,
    private val computeReminders: ComputeServiceRemindersUseCase,
) : ViewModel() {

    val uiState: StateFlow<MaintenanceUiState> =
        activeVehicleStore.activeVehicleId
            .flatMapLatest { vehicleId ->
                if (vehicleId == null) {
                    flowOf(MaintenanceUiState.NoVehicle)
                } else {
                    combine(
                        vehicleRepository.observeVehicle(vehicleId),
                        repository.observeForVehicle(vehicleId),
                    ) { vehicle, records ->
                        if (vehicle == null) {
                            MaintenanceUiState.NoVehicle
                        } else {
                            MaintenanceUiState.Content(
                                vehicle = vehicle,
                                reminders = computeReminders(
                                    records = records,
                                    currentMileageKm = vehicle.mileageKm,
                                    nowMillis = System.currentTimeMillis(),
                                ),
                                records = records,
                            )
                        }
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = MaintenanceUiState.NoVehicle,
            )

    private val _form = MutableStateFlow(MaintenanceFormState())
    val form: StateFlow<MaintenanceFormState> = _form.asStateFlow()

    /**
     * Готує форму.
     *
     * Пробіг підставляється поточний з гаража: у більшості випадків робота
     * виконана «сьогодні на цьому пробігу», і переписувати число вручну не
     * потрібно.
     */
    fun startAdding() {
        val current = (uiState.value as? MaintenanceUiState.Content)?.vehicle?.mileageKm
        _form.value = MaintenanceFormState(
            date = MaintenanceDate.format(System.currentTimeMillis()),
            mileage = current?.toString().orEmpty(),
        )
    }

    fun onTypeChange(type: MaintenanceType) {
        _form.value = _form.value.copy(type = type)
    }

    fun onDateChange(value: String) {
        _form.value = _form.value.copy(date = value.take(10), dateError = null)
    }

    fun onMileageChange(value: String) {
        _form.value = _form.value.copy(
            mileage = value.filter { it.isDigit() }.take(7),
            mileageError = null,
        )
    }

    fun onCostChange(value: String) {
        _form.value = _form.value.copy(
            cost = value.filter { it.isDigit() || it == '.' || it == ',' }.take(10)
        )
    }

    fun onServiceNameChange(value: String) {
        _form.value = _form.value.copy(serviceName = value)
    }

    fun onNoteChange(value: String) {
        _form.value = _form.value.copy(note = value)
    }

    fun save() {
        val state = _form.value
        val content = uiState.value as? MaintenanceUiState.Content ?: return
        val mileage = state.mileage.toIntOrNull()

        val dateError = MaintenanceDate.error(state.date, System.currentTimeMillis())
        val mileageError = if (mileage == null) "Вкажіть пробіг на момент роботи" else null

        if (mileage == null || dateError != null) {
            _form.value = state.copy(mileageError = mileageError, dateError = dateError)
            return
        }

        _form.value = state.copy(isSaving = true, mileageError = null, dateError = null)
        val performedAt = MaintenanceDate.parse(state.date) ?: return

        viewModelScope.launch {
            repository.add(
                MaintenanceRecord(
                    vehicleId = content.vehicle.id,
                    type = state.type,
                    performedAt = performedAt,
                    mileageKm = mileage,
                    cost = state.cost.replace(',', '.').toDoubleOrNull(),
                    serviceName = state.serviceName,
                    note = state.note,
                )
            )

            // Пробіг авто підтягується вперед: запис ТО це свіжі показання одометра.
            vehicleRepository.bumpMileage(content.vehicle.id, mileage)

            _form.value = _form.value.copy(isSaving = false, isSaved = true)
        }
    }

    fun delete(recordId: Long) {
        viewModelScope.launch { repository.delete(recordId) }
    }

    fun consumeSaved() {
        _form.value = _form.value.copy(isSaved = false)
    }
}
