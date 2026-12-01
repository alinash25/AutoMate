package com.example.automate.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Тести чистого форматування та безпечних повідомлень про помилки.
 */
class FormattingTest {

    @Test
    fun severityLabel_translatesLevels() {
        assertEquals("низька", severityLabel("low"))
        assertEquals("середня", severityLabel("medium"))
        assertEquals("висока", severityLabel("high"))
        assertEquals("невизначена", severityLabel("unknown"))
    }

    @Test
    fun friendlyError_networkMessageHasNoTechnicalDetails() {
        val msg = friendlyError(IOException("failed to connect to /10.0.2.2:8000"))
        assertTrue(msg.contains("звʼязатися із сервером"))
        assertFalse(msg.contains("10.0.2.2"))
        assertFalse(msg.contains("IOException"))
    }

    @Test
    fun friendlyError_genericMessageIsSafe() {
        val msg = friendlyError(IllegalStateException("NullPointerException at X"))
        assertTrue(msg.contains("Спробуйте ще раз"))
        assertFalse(msg.contains("NullPointerException"))
    }

    @Test
    fun formatTimestamp_isNotEmpty() {
        assertTrue(formatTimestamp(1_700_000_000_000L).isNotBlank())
    }
}
