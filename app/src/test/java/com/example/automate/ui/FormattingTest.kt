package com.example.automate.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тести чистого форматування. Безпечні повідомлення про помилки з лаб. 6
 * перевіряє `ErrorMapperTest` (категорії `DiagnosticError`).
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
    fun formatTimestamp_isNotEmpty() {
        assertTrue(formatTimestamp(1_700_000_000_000L).isNotBlank())
    }
}
