package com.example.automate.feature.garage.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.garage.domain.repository.ActiveVehicleStore
import com.example.automate.feature.garage.domain.repository.VehicleRepository
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.model.VehicleField
import com.example.automate.feature.garage.domain.model.VehicleValidation
import com.example.automate.feature.garage.domain.model.validateVehicleInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/** Стан списку авто. */
data class GarageUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicleId: Long? = null,
    val isLoading: Boolean = true,
)

/** Стан форми додавання або редагування авто. */
data class VehicleFormState(
    val editingId: Long? = null,
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val mileage: String = "",
    val plate: String = "",
    val vin: String = "",
    val fuel: FuelType = FuelType.PETROL,
    val tankLiters: String = "",
    val errors: Map<VehicleField, String> = emptyMap(),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null
}

/**
 * ViewModel гаража.
 *
 * Тримає і список авто, і стан форми: обидва екрани працюють з одними даними,
 * а розділення на два ViewModel вимагало б передавати заповнену форму між ними
 * під час повороту екрана.
 */
class GarageViewModel(
    private val repository: VehicleRepository,
    private val activeVehicleStore: ActiveVehicleStore,
) : ViewModel() {

    val uiState: StateFlow<GarageUiState> =
        combine(
            repository.observeVehicles(),
            activeVehicleStore.activeVehicleId,
        ) { vehicles, activeId ->
            // Якщо вибраного авто немає (перший запуск або видалення), активним
            // стає перше у списку: екрани витрат і ТО завжди мають контекст.
            val resolvedId = activeId?.takeIf { id -> vehicles.any { it.id == id } }
                ?: vehicles.firstOrNull()?.id

            if (resolvedId != activeId) activeVehicleStore.setActive(resolvedId)

            GarageUiState(
                vehicles = vehicles,
                activeVehicleId = resolvedId,
                isLoading = false,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GarageUiState(),
        )

    private val _form = MutableStateFlow(VehicleFormState())
    val form: StateFlow<VehicleFormState> = _form.asStateFlow()

    fun selectVehicle(vehicleId: Long) = activeVehicleStore.setActive(vehicleId)

    fun startAdding() {
        _form.value = VehicleFormState()
    }

    fun startEditing(vehicle: Vehicle) {
        _form.value = VehicleFormState(
            editingId = vehicle.id,
            brand = vehicle.brand,
            model = vehicle.model,
            year = vehicle.year?.toString().orEmpty(),
            mileage = vehicle.mileageKm.toString(),
            plate = vehicle.plate.orEmpty(),
            vin = vehicle.vin.orEmpty(),
            fuel = vehicle.fuel,
            tankLiters = vehicle.tankLiters?.toString().orEmpty(),
        )
    }

    fun loadForEditing(vehicleId: Long) {
        viewModelScope.launch {
            repository.find(vehicleId)?.let { startEditing(it) }
        }
    }

    fun onBrandChange(value: String) = updateForm { copy(brand = value) }
    fun onModelChange(value: String) = updateForm { copy(model = value) }
    fun onYearChange(value: String) = updateForm { copy(year = value.filter { it.isDigit() }.take(4)) }
    fun onMileageChange(value: String) =
        updateForm { copy(mileage = value.filter { it.isDigit() }.take(7)) }

    fun onPlateChange(value: String) = updateForm { copy(plate = value.uppercase().take(12)) }
    fun onVinChange(value: String) = updateForm { copy(vin = value.uppercase().take(17)) }
    fun onFuelChange(value: FuelType) = updateForm { copy(fuel = value) }
    fun onTankChange(value: String) =
        updateForm { copy(tankLiters = value.filter { it.isDigit() || it == '.' || it == ',' }.take(5)) }

    /**
     * Перевіряє форму і зберігає авто.
     *
     * Валідація викликається тут, а не на кожне натискання клавіші: підсвічувати
     * помилку в полі, яке користувач ще заповнює, означає сварити його за
     * незакінчене введення.
     */
    fun save() {
        val state = _form.value
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        when (
            val result = validateVehicleInput(
                brand = state.brand,
                model = state.model,
                year = state.year,
                mileage = state.mileage,
                tankLiters = state.tankLiters,
                currentYear = currentYear,
            )
        ) {
            is VehicleValidation.Invalid -> {
                _form.value = state.copy(errors = result.errors)
                return
            }

            VehicleValidation.Valid -> Unit
        }

        _form.value = state.copy(errors = emptyMap(), isSaving = true)

        viewModelScope.launch {
            val vehicle = Vehicle(
                id = state.editingId ?: 0,
                brand = state.brand.trim(),
                model = state.model.trim(),
                year = state.year.toIntOrNull(),
                mileageKm = state.mileage.toIntOrNull() ?: 0,
                plate = state.plate.trim().takeIf { it.isNotEmpty() },
                vin = state.vin.trim().takeIf { it.isNotEmpty() },
                fuel = state.fuel,
                tankLiters = state.tankLiters.replace(',', '.').toDoubleOrNull(),
                createdAt = System.currentTimeMillis(),
            )

            if (state.editingId == null) {
                val newId = repository.add(vehicle)
                // Перше додане авто одразу стає активним, інакше користувач
                // побачив би порожні екрани витрат і ТО після додавання.
                if (uiState.value.activeVehicleId == null) {
                    activeVehicleStore.setActive(newId)
                }
            } else {
                repository.update(vehicle)
            }

            _form.value = _form.value.copy(isSaving = false, isSaved = true)
        }
    }

    fun delete(vehicleId: Long) {
        viewModelScope.launch {
            repository.delete(vehicleId)
            activeVehicleStore.clearIfMatches(vehicleId)
            // Як і з лаб. 4: якщо видалено активне авто, активним стає
            // найстаріше з тих, що лишились, а не «жодне».
            if (activeVehicleStore.activeVehicleId.value == null) {
                repository.findFirst()?.let { activeVehicleStore.setActive(it.id) }
            }
        }
    }

    fun consumeSaved() {
        _form.value = _form.value.copy(isSaved = false)
    }

    private inline fun updateForm(block: VehicleFormState.() -> VehicleFormState) {
        _form.value = _form.value.block()
    }
}
