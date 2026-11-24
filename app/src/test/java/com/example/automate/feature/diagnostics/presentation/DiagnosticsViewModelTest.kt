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
