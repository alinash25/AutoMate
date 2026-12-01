package com.example.automate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Модульні тести чистої логіки сценарію діагностики.
 *
 * Перевіряють найважливіше, що легко зіпсувати непомітно: нормалізацію введеного
 * коду та безпечні повідомлення про помилки, у яких не повинно бути технічних деталей.
 */
class DiagnosticsLogicTest {

    @Test
    fun normalizeCode_trimsAndUppercases() {
        assertEquals("P0301", DiagnosticsLogic.normalizeCode("  p0301 "))
        assertEquals("P0420", DiagnosticsLogic.normalizeCode("p0420"))
    }

    @Test
    fun isBlank_detectsEmptyInput() {
        assertTrue(DiagnosticsLogic.isBlank("   "))
        assertTrue(DiagnosticsLogic.isBlank(""))
        assertFalse(DiagnosticsLogic.isBlank("P0301"))
    }

    @Test
    fun httpMessage_mapsKnownStatuses() {
        assertTrue(DiagnosticsLogic.httpMessage(422).contains("OBD-II"))
        assertTrue(DiagnosticsLogic.httpMessage(404).contains("немає пояснення"))
        assertTrue(DiagnosticsLogic.httpMessage(500).contains("недоступний"))
        assertTrue(DiagnosticsLogic.httpMessage(418).contains("помилку"))
    }

    @Test
    fun friendlyError_neverLeaksTechnicalDetails() {
        val connection = DiagnosticsLogic.friendlyError(IOException("failed to connect to /10.0.2.2:8000"))
        assertTrue(connection.contains("звʼязатися із сервером"))
        assertFalse(connection.contains("10.0.2.2"))

        val generic = DiagnosticsLogic.friendlyError(IllegalStateException("NullPointerException at line 42"))
        assertTrue(generic.contains("Спробуйте ще раз"))
        assertFalse(generic.contains("NullPointerException"))
    }

    @Test
    fun severityLabel_translatesLevels() {
        assertEquals("низька", DiagnosticsLogic.severityLabel("low"))
        assertEquals("середня", DiagnosticsLogic.severityLabel("MEDIUM"))
        assertEquals("висока", DiagnosticsLogic.severityLabel("high"))
        assertEquals("невідома", DiagnosticsLogic.severityLabel("whatever"))
    }
}
