package com.example.automate.feature.diagnostics.presentation

import com.example.automate.feature.diagnostics.data.repository.FakeDiagnosticsRepository
import com.example.automate.feature.diagnostics.domain.FakeDiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.usecase.AnalyzeObdCodeUseCase
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.util.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Активне авто з гаража доходить до запиту і до історії без участі екрана. */
class ActiveVehicleContextTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mazda = Vehicle(1, "Mazda", "3", 2015, 120_000, null, null, FuelType.PETROL, null, 0)

    @Test
    fun `active vehicle is sent with the request and saved to history`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository()
        val writer = FakeDiagnosticHistoryWriter()
        val vm = DiagnosticsViewModel(
            AnalyzeObdCodeUseCase(repository, writer),
            activeVehicle = MutableStateFlow(mazda),
        )
        advanceUntilIdle()
        vm.onCodeChange("P0301")
        vm.analyze()
        advanceUntilIdle()

        val expected = VehicleContext("Mazda", "3", 2015)
        assertEquals(listOf(expected), repository.requestedVehicles)
        assertEquals(listOf(expected), writer.savedVehicles)
    }

    @Test
    fun `without active vehicle the request has empty context`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository()
        val vm = DiagnosticsViewModel(
            AnalyzeObdCodeUseCase(repository, FakeDiagnosticHistoryWriter()),
            activeVehicle = MutableStateFlow(null),
        )
        vm.onCodeChange("P0301")
        vm.analyze()
        advanceUntilIdle()
        assertEquals(listOf(VehicleContext.EMPTY), repository.requestedVehicles)
    }

    @Test
    fun `typing a new code keeps the active vehicle on screen`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = DiagnosticsViewModel(
            AnalyzeObdCodeUseCase(FakeDiagnosticsRepository(), FakeDiagnosticHistoryWriter()),
            activeVehicle = MutableStateFlow(mazda),
        )
        advanceUntilIdle()
        vm.onCodeChange("p0171")
        assertEquals("Mazda", vm.state.value.vehicle?.brand)
    }
}
