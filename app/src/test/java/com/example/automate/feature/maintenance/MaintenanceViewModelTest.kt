package com.example.automate.feature.maintenance

import com.example.automate.feature.garage.FakeVehicleDao
import com.example.automate.feature.garage.InMemoryActiveVehicleStore
import com.example.automate.feature.garage.data.RoomGarageRepository
import com.example.automate.feature.garage.domain.model.VehicleInfo
import com.example.automate.feature.maintenance.domain.model.MaintenanceKind
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Друга реалізація контракту журналу: памʼять замість Room. */
class FakeMaintenanceRepository : MaintenanceRepository {
    private var nextId = 1L
    val rows = MutableStateFlow<List<MaintenanceRecord>>(emptyList())

    override fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        rows.map { list -> list.filter { it.vehicleId == vehicleId }.sortedByDescending { it.performedAt } }

    override suspend fun add(record: MaintenanceRecord): Long {
        val id = nextId++
        rows.value = rows.value + record.copy(id = id)
        return id
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

class MaintenanceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val garage = RoomGarageRepository(FakeVehicleDao(), InMemoryActiveVehicleStore())
    private val journal = FakeMaintenanceRepository()

    private fun record(vehicleId: Long, at: Long, cost: Double?) = MaintenanceRecord(
        vehicleId = vehicleId, kind = MaintenanceKind.OIL_CHANGE, performedAt = at,
        mileageKm = 1000, cost = cost, serviceName = null, note = null,
    )

    @Test
    fun `without vehicles the journal asks to add a car`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MaintenanceViewModel(journal, garage)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(MaintenanceUiState.NoVehicle, vm.uiState.value)
    }

    @Test
    fun `ready state shows records of active vehicle and their total cost`() = runTest(mainDispatcherRule.dispatcher) {
        val a = garage.add(VehicleInfo("Mazda", "3", null, 1000))
        journal.add(record(a, 1, 1500.0))
        journal.add(record(a, 2, null))
        journal.add(record(a + 100, 3, 9999.0))
        val vm = MaintenanceViewModel(journal, garage)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value as MaintenanceUiState.Ready
        assertEquals(2, state.records.size)
        assertEquals(1500.0, state.totalCost, 0.001)
        assertEquals(2L, state.records.first().performedAt)
    }

    @Test
    fun `switching active vehicle switches the journal`() = runTest(mainDispatcherRule.dispatcher) {
        val a = garage.add(VehicleInfo("Mazda", "3", null, 1000))
        val b = garage.add(VehicleInfo("Skoda", "Octavia", null, 2000))
        journal.add(record(a, 1, 100.0))
        val vm = MaintenanceViewModel(journal, garage)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(1, (vm.uiState.value as MaintenanceUiState.Ready).records.size)

        garage.setActive(b)
        advanceUntilIdle()
        val state = vm.uiState.value as MaintenanceUiState.Ready
        assertEquals("Skoda", state.vehicle.brand)
        assertTrue(state.records.isEmpty())
    }

    @Test
    fun `add and delete go through the repository`() = runTest(mainDispatcherRule.dispatcher) {
        val a = garage.add(VehicleInfo("Mazda", "3", null, 1000))
        val vm = MaintenanceViewModel(journal, garage)
        vm.add(record(a, 5, 200.0))
        advanceUntilIdle()
        assertEquals(1, journal.rows.value.size)
        vm.delete(journal.rows.value.single().id)
        advanceUntilIdle()
        assertTrue(journal.rows.value.isEmpty())
    }
}
