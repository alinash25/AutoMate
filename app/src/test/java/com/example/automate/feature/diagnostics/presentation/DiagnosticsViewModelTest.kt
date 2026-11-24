package com.example.automate.feature.diagnostics.presentation

import com.example.automate.feature.diagnostics.data.repository.FakeDiagnosticsRepository
import com.example.automate.feature.diagnostics.domain.FakeDiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.diagnostics.domain.usecase.AnalyzeObdCodeUseCase
import com.example.automate.util.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DiagnosticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(repository: FakeDiagnosticsRepository) = DiagnosticsViewModel(
        AnalyzeObdCodeUseCase(repository, FakeDiagnosticHistoryWriter())
    )

    @Test
    fun `початковий стан - Idle`() {
        val model = viewModel(FakeDiagnosticsRepository())

        assertEquals(DiagnosticsUiState.Idle, model.state.value.result)
        assertEquals("", model.state.value.code)
    }

    @Test
    fun `введений код переводиться у верхній регістр`() {
        val model = viewModel(FakeDiagnosticsRepository())

        model.onCodeChange("p0301")

        assertEquals("P0301", model.state.value.code)
    }

    @Test
    fun `успішний сценарій - Loading потім Success`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository(delayMillis = 50))
        model.onCodeChange("P0301")

        model.analyze()
        assertEquals(DiagnosticsUiState.Loading, model.state.value.result)

        advanceUntilIdle()
        val result = model.state.value.result
        assertTrue(result is DiagnosticsUiState.Success)
        assertEquals("P0301", (result as DiagnosticsUiState.Success).diagnosis.code)
    }

    @Test
    fun `помилка переводить екран у стан Error з категорією`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository(error = DiagnosticError.NoConnection))
        model.onCodeChange("P0301")

        model.analyze()
        advanceUntilIdle()

        val result = model.state.value.result as DiagnosticsUiState.Error
        assertEquals(DiagnosticError.NoConnection, result.error)
        assertTrue(result.canRetry)
    }

    @Test
    fun `порожнє поле дає помилку без повтору`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository())

        model.analyze()
        advanceUntilIdle()

        val result = model.state.value.result as DiagnosticsUiState.Error
        assertEquals(DiagnosticError.EmptyCode, result.error)
        assertFalse(result.canRetry)
    }

    @Test
    fun `введений код не губиться після помилки`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository(error = DiagnosticError.Timeout))
        model.onCodeChange("P0301")

        model.analyze()
        advanceUntilIdle()

        assertEquals("P0301", model.state.value.code)
    }

    @Test
    fun `повтор надсилає той самий код і дає результат`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository(error = DiagnosticError.NoConnection)
        val model = viewModel(repository)
        model.onCodeChange("P0301")

        model.analyze()
        advanceUntilIdle()
        model.retry()
        advanceUntilIdle()

        assertEquals(listOf("P0301", "P0301"), repository.requestedCodes)
    }

    @Test
    fun `подвійне натискання під час запиту не дублює виклик`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository(delayMillis = 100)
        val model = viewModel(repository)
        model.onCodeChange("P0301")

        model.analyze()
        model.analyze()
        advanceUntilIdle()

        assertEquals(1, repository.requestedCodes.size)
    }

    @Test
    fun `зміна коду скидає попередній результат`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository())
        model.onCodeChange("P0301")
        model.analyze()
        advanceUntilIdle()

        model.onCodeChange("P0128")

        assertEquals(DiagnosticsUiState.Idle, model.state.value.result)
    }

    @Test
    fun `невідомий код дає окремий стан NoResult, а не помилку`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository(error = DiagnosticError.UnknownCode))
        model.onCodeChange("P9999")

        model.analyze()
        advanceUntilIdle()

        val result = model.state.value.result
        assertTrue(result is DiagnosticsUiState.NoResult)
        assertEquals("P9999", (result as DiagnosticsUiState.NoResult).code)
    }

    @Test
    fun `введений контекст автомобіля йде в запит`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository()
        val model = viewModel(repository)
        model.onCodeChange("P0301")
        model.onBrandChange("Skoda")
        model.onModelChange("Octavia")
        model.onYearChange("2014")

        model.analyze()
        advanceUntilIdle()

        val vehicle = repository.requestedVehicles.single()
        assertEquals("Skoda", vehicle.brand)
        assertEquals("Octavia", vehicle.model)
        assertEquals(2014, vehicle.year)
    }

    @Test
    fun `у полі року лишаються лише цифри`() {
        val model = viewModel(FakeDiagnosticsRepository())

        model.onYearChange("20a1b4567")

        assertEquals("2014", model.state.value.year)
    }

    @Test
    fun `повтор надсилає той самий контекст автомобіля`() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeDiagnosticsRepository(error = DiagnosticError.NoConnection)
        val model = viewModel(repository)
        model.onCodeChange("P0301")
        model.onBrandChange("Skoda")

        model.analyze()
        advanceUntilIdle()
        model.retry()
        advanceUntilIdle()

        assertEquals(2, repository.requestedVehicles.size)
        assertEquals("Skoda", repository.requestedVehicles[1].brand)
    }

    @Test
    fun `дані автомобіля не стираються після помилки`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository(error = DiagnosticError.Timeout))
        model.onCodeChange("P0301")
        model.onBrandChange("Skoda")

        model.analyze()
        advanceUntilIdle()

        assertEquals("Skoda", model.state.value.brand)
        assertEquals("P0301", model.state.value.code)
    }

    @Test
    fun `clearResult повертає екран у початковий стан`() = runTest(mainDispatcherRule.dispatcher) {
        val model = viewModel(FakeDiagnosticsRepository())
        model.onCodeChange("P0301")
        model.analyze()
        advanceUntilIdle()

        model.clearResult()

        assertEquals(DiagnosticsUiState.Idle, model.state.value.result)
        assertEquals("P0301", model.state.value.code)
    }
}
