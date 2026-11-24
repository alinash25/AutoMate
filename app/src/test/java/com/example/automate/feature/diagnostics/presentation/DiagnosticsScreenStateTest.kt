package com.example.automate.feature.diagnostics.presentation

import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Поведінка станів екрана: що вважається завантаженням і коли має сенс
 * показувати кнопку «Повторити».
 */
class DiagnosticsScreenStateTest {

    @Test
    fun `завантаження визначається станом результату`() {
        assertTrue(
            DiagnosticsScreenState(result = DiagnosticsUiState.Loading).isLoading
        )
        assertFalse(DiagnosticsScreenState().isLoading)
    }

    @Test
    fun `наявність даних автомобіля визначається будь-яким заповненим полем`() {
        assertFalse(DiagnosticsScreenState().hasVehicleInput)
        assertTrue(DiagnosticsScreenState(brand = "Skoda").hasVehicleInput)
        assertTrue(DiagnosticsScreenState(year = "2014").hasVehicleInput)
        assertFalse(DiagnosticsScreenState(brand = "   ").hasVehicleInput)
    }

    @Test
    fun `повтор пропонується лише для відновлюваних помилок`() {
        val recoverable = listOf(
            DiagnosticError.NoConnection,
            DiagnosticError.Timeout,
            DiagnosticError.ServiceUnavailable,
            DiagnosticError.InvalidResponse,
            DiagnosticError.Unknown,
        )
        val notRecoverable = listOf(
            DiagnosticError.EmptyCode,
            DiagnosticError.InvalidCode,
            DiagnosticError.UnknownCode,
        )

        recoverable.forEach { assertTrue(it.toString(), DiagnosticsUiState.Error(it).canRetry) }
        notRecoverable.forEach { assertFalse(it.toString(), DiagnosticsUiState.Error(it).canRetry) }
    }

    @Test
    fun `повідомлення помилок не містять технічних деталей`() {
        val errors = listOf(
            DiagnosticError.EmptyCode,
            DiagnosticError.InvalidCode,
            DiagnosticError.UnknownCode,
            DiagnosticError.NoConnection,
            DiagnosticError.Timeout,
            DiagnosticError.ServiceUnavailable,
            DiagnosticError.InvalidResponse,
            DiagnosticError.Unknown,
        )

        errors.forEach { error ->
            val message = error.userMessage
            assertTrue("порожнє повідомлення для $error", message.isNotBlank())
            assertFalse(message, message.contains("Exception"))
            assertFalse(message, message.contains("http", ignoreCase = true))
            assertFalse(message, message.contains("null"))
        }
    }
}
