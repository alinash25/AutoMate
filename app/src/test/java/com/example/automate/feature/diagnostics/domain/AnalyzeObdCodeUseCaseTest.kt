package com.example.automate.feature.diagnostics.domain

import com.example.automate.feature.diagnostics.data.repository.FakeDiagnosticsRepository
import com.example.automate.feature.diagnostics.domain.model.DiagnosticError
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import com.example.automate.feature.diagnostics.domain.usecase.AnalyzeObdCodeUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeObdCodeUseCaseTest {

    private val historyWriter = FakeDiagnosticHistoryWriter()

    private fun useCase(repository: FakeDiagnosticsRepository) =
        AnalyzeObdCodeUseCase(repository, historyWriter)

    @Test
    fun `порожній код не доходить до репозиторію`() = runTest {
        val repository = FakeDiagnosticsRepository()

        val result = useCase(repository)("   ")

        assertEquals(DiagnosticError.EmptyCode, result.exceptionOrNull())
        assertTrue(repository.requestedCodes.isEmpty())
        assertTrue(historyWriter.saved.isEmpty())
    }

    @Test
    fun `код нормалізується перед запитом`() = runTest {
        val repository = FakeDiagnosticsRepository()

        useCase(repository)("  p0301 ")

        assertEquals(listOf("P0301"), repository.requestedCodes)
    }

    @Test
    fun `успішний результат зберігається в історію`() = runTest {
        val repository = FakeDiagnosticsRepository()

        val result = useCase(repository)("P0301")

        assertTrue(result.isSuccess)
        assertEquals(1, historyWriter.saved.size)
        assertEquals("P0301", historyWriter.saved.single().code)
    }

    @Test
    fun `помилка репозиторію не створює запис в історії`() = runTest {
        val repository = FakeDiagnosticsRepository(error = DiagnosticError.NoConnection)

        val result = useCase(repository)("P0301")

        assertEquals(DiagnosticError.NoConnection, result.exceptionOrNull())
        assertTrue(historyWriter.saved.isEmpty())
    }

    @Test
    fun `повторний запит того самого коду створює другий запис`() = runTest {
        val repository = FakeDiagnosticsRepository()
        val case = useCase(repository)

        case("P0301")
        case("P0301")

        assertEquals(2, historyWriter.saved.size)
    }

    @Test
    fun `контекст автомобіля доходить до репозиторію`() = runTest {
        val repository = FakeDiagnosticsRepository()

        useCase(repository)("P0301", VehicleContext(brand = "Skoda", model = "Octavia", year = 2014))

        val vehicle = repository.requestedVehicles.single()
        assertEquals("Skoda", vehicle.brand)
        assertEquals(2014, vehicle.year)
    }

    @Test
    fun `контекст автомобіля зберігається разом з результатом`() = runTest {
        val repository = FakeDiagnosticsRepository()

        useCase(repository)("P0301", VehicleContext(brand = "Skoda", year = 2014))

        val vehicle = historyWriter.savedVehicles.single()
        assertEquals("Skoda", vehicle.brand)
        assertEquals(2014, vehicle.year)
    }

    @Test
    fun `без контексту автомобіля надсилається порожній контекст`() = runTest {
        val repository = FakeDiagnosticsRepository()

        useCase(repository)("P0301")

        assertTrue(repository.requestedVehicles.single().isEmpty)
    }

    @Test
    fun `категорія помилки доходить до викликача без змін`() = runTest {
        val repository = FakeDiagnosticsRepository(error = DiagnosticError.UnknownCode)

        val result = useCase(repository)("P9999")

        assertEquals(DiagnosticError.UnknownCode, result.exceptionOrNull())
    }
}
