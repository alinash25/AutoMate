package com.example.automate.feature.garage

import com.example.automate.data.FakeDiagnosticRecordDao
import com.example.automate.feature.garage.data.RoomVehicleRepository
import com.example.automate.feature.garage.presentation.GarageViewModel
import com.example.automate.util.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Правила вибору активного авто з лаб. 4, перевірені на фінальному GarageViewModel. */
class GarageViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val active = InMemoryActiveVehicleStore()
    private val repo = RoomVehicleRepository(FakeVehicleDao(), FakeDiagnosticRecordDao())

    private fun GarageViewModel.addVehicle(brand: String, mileage: String = "1000") {
        startAdding()
        onBrandChange(brand)
        onModelChange("X")
        onMileageChange(mileage)
        save()
    }

    @Test
    fun `first added vehicle becomes active`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = GarageViewModel(repo, active)
        backgroundScope.launch { vm.uiState.collect {} }
        vm.addVehicle("Mazda")
        advanceUntilIdle()
        vm.addVehicle("Skoda")
        advanceUntilIdle()
        assertEquals("Mazda", repo.find(active.activeVehicleId.value!!)!!.brand)
    }

    @Test
    fun `invalid form is not saved and shows field errors`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = GarageViewModel(repo, active)
        vm.addVehicle("", mileage = "")
        advanceUntilIdle()
        assertTrue(vm.form.value.errors.isNotEmpty())
        assertEquals(0, repo.count())
    }

    @Test
    fun `deleting active vehicle makes the oldest remaining one active`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = GarageViewModel(repo, active)
        backgroundScope.launch { vm.uiState.collect {} }
        vm.addVehicle("Mazda")
        advanceUntilIdle()
        vm.addVehicle("Skoda")
        advanceUntilIdle()
        val mazdaId = active.activeVehicleId.value!!

        vm.delete(mazdaId)
        advanceUntilIdle()

        assertEquals("Skoda", repo.find(active.activeVehicleId.value!!)!!.brand)
    }
}
