package com.example.automate.feature.maintenance

import com.example.automate.data.FakeDiagnosticRecordDao
import com.example.automate.feature.garage.FakeVehicleDao
import com.example.automate.feature.garage.InMemoryActiveVehicleStore
import com.example.automate.feature.garage.data.RoomVehicleRepository
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import com.example.automate.feature.maintenance.domain.usecase.ComputeServiceRemindersUseCase
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository
import com.example.automate.feature.maintenance.presentation.MaintenanceUiState
import com.example.automate.feature.maintenance.presentation.MaintenanceViewModel
import com.example.automate.util.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Друга реалізація контракту журналу: памʼять замість Room. */
class FakeMaintenanceRepository : MaintenanceRepository {
    private var nextId = 1L
    val rows = MutableStateFlow<List<MaintenanceRecord>>(emptyList())

    override fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        rows.map { list -> list.filter { it.vehicleId == vehicleId }.sortedByDescending { it.performedAt } }

    override fun observeRecord(id: Long): Flow<MaintenanceRecord?> =
        rows.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun add(record: MaintenanceRecord): Long {
        val id = nextId++
        rows.value = rows.value + record.copy(id = id)
        return id
    }

    override suspend fun update(record: MaintenanceRecord) {
        rows.value = rows.value.map { if (it.id == record.id) record else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun countForVehicle(vehicleId: Long): Int = rows.value.count { it.vehicleId == vehicleId }
}

class MaintenanceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val garage = RoomVehicleRepository(FakeVehicleDao(), FakeDiagnosticRecordDao())
    private val active = InMemoryActiveVehicleStore()
    private val journal = FakeMaintenanceRepository()

    private fun viewModel() = MaintenanceViewModel(journal, garage, active, ComputeServiceRemindersUseCase())

    private suspend fun addCar(brand: String, km: Int = 1000): Long = garage.add(
        Vehicle(
            brand = brand, model = "X", year = null, mileageKm = km, plate = null, vin = null,
            fuel = FuelType.PETROL, tankLiters = null, createdAt = 0,
        )
    )

    private fun record(vehicleId: Long, at: Long) = MaintenanceRecord(
        vehicleId = vehicleId, type = MaintenanceType.OIL_CHANGE, performedAt = at,
        mileageKm = 1000, cost = null, serviceName = null, note = null,
    )

    @Test
    fun `without vehicles the journal asks to add a car`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(MaintenanceUiState.NoVehicle, vm.uiState.value)
    }

    @Test
    fun `switching active vehicle switches the journal`() = runTest(mainDispatcherRule.dispatcher) {
        val a = addCar("Mazda")
        val b = addCar("Skoda")
        journal.add(record(a, 1))
        active.setActive(a)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(1, (vm.uiState.value as MaintenanceUiState.Content).records.size)

        active.setActive(b)
        advanceUntilIdle()
        val state = vm.uiState.value as MaintenanceUiState.Content
        assertEquals("Skoda", state.vehicle.brand)
        assertTrue(state.records.isEmpty())
    }

    @Test
    fun `future date and empty mileage are not saved`() = runTest(mainDispatcherRule.dispatcher) {
        active.setActive(addCar("Mazda"))
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        vm.startAdding()
        vm.onDateChange("01.01.2100")
        vm.onMileageChange("")
        vm.save()
        advanceUntilIdle()
        assertNotNull(vm.form.value.dateError)
        assertNotNull(vm.form.value.mileageError)
        assertTrue(journal.rows.value.isEmpty())
    }

    @Test
    fun `saved record keeps the entered date and moves mileage forward`() = runTest(mainDispatcherRule.dispatcher) {
        val id = addCar("Mazda", km = 1000)
        active.setActive(id)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        vm.startAdding()
        vm.onDateChange("15.11.2025")
        vm.onMileageChange("1500")
        vm.save()
        advanceUntilIdle()
        assertEquals(1500, journal.rows.value.single().mileageKm)
        assertEquals(1500, garage.find(id)!!.mileageKm)
    }

    @Test
    fun `delete goes through the repository`() = runTest(mainDispatcherRule.dispatcher) {
        val id = journal.add(record(addCar("Mazda"), 1))
        val vm = viewModel()
        vm.delete(id)
        advanceUntilIdle()
        assertTrue(journal.rows.value.isEmpty())
    }
}
