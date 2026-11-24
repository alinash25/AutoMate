package com.example.automate.feature.diagnostics.data

import com.example.automate.feature.diagnostics.data.history.RoomDiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.domain.model.Diagnosis
import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
import com.example.automate.feature.diagnostics.domain.model.Severity
import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryWriterFormattingTest {

    private val diagnosis = Diagnosis(
        code = "P0301",
        problem = "Пропуски запалювання",
        possibleCauses = listOf("Свічка", "Котушка"),
        severity = Severity.MEDIUM,
        recommendations = listOf("Перевірити свічку"),
        needsService = true,
        source = DiagnosisSource.AI_MODEL,
    )

    @Test
    fun `текст для історії містить усі розділи`() {
        val text = RoomDiagnosticHistoryWriter.formatDetails(diagnosis)

        assertTrue(text.contains("Код: P0301"))
        assertTrue(text.contains("Проблема: Пропуски запалювання"))
        assertTrue(text.contains("Серйозність: medium"))
        assertTrue(text.contains("• Свічка"))
        assertTrue(text.contains("• Перевірити свічку"))
        assertTrue(text.contains("Потрібен сервіс: Так"))
        assertTrue(text.contains("Джерело розбору: модель Gemini"))
    }

    @Test
    fun `джерело з довідника підписується інакше`() {
        val text = RoomDiagnosticHistoryWriter.formatDetails(
            diagnosis.copy(source = DiagnosisSource.KNOWLEDGE_BASE)
        )

        assertTrue(text.contains("Джерело розбору: довідник несправностей"))
    }

    @Test
    fun `порожні списки не додають заголовків`() {
        val text = RoomDiagnosticHistoryWriter.formatDetails(
            diagnosis.copy(possibleCauses = emptyList(), recommendations = emptyList())
        )

        assertFalse(text.contains("Можливі причини"))
        assertFalse(text.contains("Рекомендації"))
    }

    @Test
    fun `контекст автомобіля збирається в один рядок`() {
        assertEquals(
            "Skoda Octavia 2014",
            RoomDiagnosticHistoryWriter.formatVehicle(
                VehicleContext(brand = "Skoda", model = "Octavia", year = 2014)
            )
        )
    }

    @Test
    fun `частково заповнений контекст не містить зайвих пробілів`() {
        assertEquals(
            "Skoda 2014",
            RoomDiagnosticHistoryWriter.formatVehicle(
                VehicleContext(brand = "Skoda", year = 2014)
            )
        )
    }

    @Test
    fun `порожній контекст автомобіля дає null`() {
        assertNull(RoomDiagnosticHistoryWriter.formatVehicle(VehicleContext.EMPTY))
        assertNull(RoomDiagnosticHistoryWriter.formatVehicle(VehicleContext(brand = "  ")))
    }

    @Test
    fun `відсутність потреби у сервісі відображається коректно`() {
        val text = RoomDiagnosticHistoryWriter.formatDetails(diagnosis.copy(needsService = false))

        assertTrue(text.contains("Потрібен сервіс: Ні"))
    }
}
