package com.example.automate.feature.maintenance.domain

import com.example.automate.feature.maintenance.domain.model.MaintenanceDate
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Правила дати з лаб. 4, перенесені в домен. */
class MaintenanceDateTest {

    private val now = MaintenanceDate.parse("01.12.2026")!! + 1

    @Test
    fun `past and current dates are accepted`() {
        assertNull(MaintenanceDate.error("15.11.2026", now))
        assertNull(MaintenanceDate.error("01.12.2026", now))
    }

    @Test
    fun `future date is rejected`() =
        assertEquals("Дата не може бути в майбутньому", MaintenanceDate.error("02.12.2026", now))

    @Test
    fun `wrong format and impossible date are rejected`() {
        assertNotNull(MaintenanceDate.error("2026-11-15", now))
        assertNotNull(MaintenanceDate.error("31.02.2026", now))
        assertNotNull(MaintenanceDate.error("", now))
    }

    @Test
    fun `unknown type from database maps to OTHER`() =
        assertEquals(MaintenanceType.OTHER, MaintenanceType.fromStorage("TURBO"))
}
