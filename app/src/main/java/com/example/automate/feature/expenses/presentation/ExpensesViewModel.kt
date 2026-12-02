package com.example.automate.feature.expenses.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automate.feature.expenses.domain.repository.ExpenseRepository
import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import com.example.automate.feature.expenses.domain.usecase.CalculateFuelConsumptionUseCase
import com.example.automate.feature.expenses.domain.usecase.ExpensePeriod
import com.example.automate.feature.expenses.domain.usecase.ExpenseSummary
import com.example.automate.feature.expenses.domain.usecase.FuelConsumption
import com.example.automate.feature.expenses.domain.usecase.SummarizeExpensesUseCase
import com.example.automate.feature.garage.domain.repository.ActiveVehicleStore
import com.example.automate.feature.garage.domain.repository.VehicleRepository
import com.example.automate.feature.garage.domain.model.Vehicle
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

/** Стан екрана витрат. */
sealed interface ExpensesUiState {

    data object NoVehicle : ExpensesUiState

    data class Content(
        val vehicle: Vehicle,
        val expenses: List<Expense>,
        val summary: ExpenseSummary,
        val fuelConsumption: FuelConsumption,
    ) : ExpensesUiState
}

/** Стан форми витрати. */
data class ExpenseFormState(
    val category: ExpenseCategory = ExpenseCategory.FUEL,
    val amount: String = "",
    val liters: String = "",
    val mileage: String = "",
    val isFullTank: Boolean = true,
    val note: String = "",
    val amountError: String? = null,
    val litersError: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

/**
 * ViewModel витрат.
 *
 * Період зведення тримається окремим потоком, тому зміна періоду не перечитує
 * базу: витрати вже в памʼяті, і перерахунок зведення це операція над списком.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesViewModel(
    private val repository: ExpenseRepository,
    private val vehicleRepository: VehicleRepository,
    private val activeVehicleStore: ActiveVehicleStore,
    private val summarize: SummarizeExpensesUseCase,
    private val calculateFuel: CalculateFuelConsumptionUseCase,
) : ViewModel() {

    private val _period = MutableStateFlow(ExpensePeriod.MONTH)
    val period: StateFlow<ExpensePeriod> = _period.asStateFlow()

    val uiState: StateFlow<ExpensesUiState> =
        activeVehicleStore.activeVehicleId
            .flatMapLatest { vehicleId ->
                if (vehicleId == null) {
                    flowOf(ExpensesUiState.NoVehicle)
                } else {
                    combine(
                        vehicleRepository.observeVehicle(vehicleId),
                        repository.observeForVehicle(vehicleId),
                        _period,
                    ) { vehicle, expenses, period ->
                        if (vehicle == null) {
                            ExpensesUiState.NoVehicle
                        } else {
                            ExpensesUiState.Content(
                                vehicle = vehicle,
                                expenses = expenses,
                                summary = summarize(
                                    expenses = expenses,
                                    period = period,
                                    nowMillis = System.currentTimeMillis(),
                                ),
                                fuelConsumption = calculateFuel(expenses),
                            )
                        }
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ExpensesUiState.NoVehicle,
            )

    private val _form = MutableStateFlow(ExpenseFormState())
    val form: StateFlow<ExpenseFormState> = _form.asStateFlow()

    fun onPeriodChange(value: ExpensePeriod) {
        _period.value = value
    }

    fun startAdding() {
        val current = (uiState.value as? ExpensesUiState.Content)?.vehicle?.mileageKm
        _form.value = ExpenseFormState(mileage = current?.toString().orEmpty())
    }

    fun onCategoryChange(value: ExpenseCategory) {
        _form.value = _form.value.copy(category = value, litersError = null)
    }

    fun onAmountChange(value: String) {
        _form.value = _form.value.copy(
            amount = value.filter { it.isDigit() || it == '.' || it == ',' }.take(10),
            amountError = null,
        )
    }

    fun onLitersChange(value: String) {
        _form.value = _form.value.copy(
            liters = value.filter { it.isDigit() || it == '.' || it == ',' }.take(7),
            litersError = null,
        )
    }

    fun onMileageChange(value: String) {
        _form.value = _form.value.copy(mileage = value.filter { it.isDigit() }.take(7))
    }

    fun onFullTankChange(value: Boolean) {
        _form.value = _form.value.copy(isFullTank = value)
    }

    fun onNoteChange(value: String) {
        _form.value = _form.value.copy(note = value)
    }

    /**
     * Зберігає витрату.
     *
     * Для заправки літри обовʼязкові: без них запис не дасть нічого для
     * розрахунку витрати пального, а користувач вважав би, що дані враховано.
     */
    fun save() {
        val state = _form.value
        val content = uiState.value as? ExpensesUiState.Content ?: return

        val amount = state.amount.replace(',', '.').toDoubleOrNull()
        val liters = state.liters.replace(',', '.').toDoubleOrNull()

        var amountError: String? = null
        var litersError: String? = null

        if (amount == null || amount <= 0) {
            amountError = "Вкажіть суму більшу за нуль"
        }
        if (state.category.requiresLiters && (liters == null || liters <= 0)) {
            litersError = "Для заправки вкажіть кількість літрів"
        }

        if (amountError != null || litersError != null) {
            _form.value = state.copy(amountError = amountError, litersError = litersError)
            return
        }

        _form.value = state.copy(isSaving = true, amountError = null, litersError = null)

        viewModelScope.launch {
            val mileage = state.mileage.toIntOrNull()

            repository.add(
                Expense(
                    vehicleId = content.vehicle.id,
                    category = state.category,
                    amount = amount ?: 0.0,
                    spentAt = System.currentTimeMillis(),
                    mileageKm = mileage,
                    liters = liters.takeIf { state.category.requiresLiters },
                    isFullTank = state.category.requiresLiters && state.isFullTank,
                    note = state.note,
                )
            )

            if (mileage != null) {
                vehicleRepository.bumpMileage(content.vehicle.id, mileage)
            }

            _form.value = _form.value.copy(isSaving = false, isSaved = true)
        }
    }

    fun delete(expenseId: Long) {
        viewModelScope.launch { repository.delete(expenseId) }
    }

    fun consumeSaved() {
        _form.value = _form.value.copy(isSaved = false)
    }
}
