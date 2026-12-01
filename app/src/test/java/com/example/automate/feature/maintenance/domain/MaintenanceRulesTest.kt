package com.example.automate.feature.maintenance.domain

import com.example.automate.feature.maintenance.domain.model.MaintenanceField
import com.example.automate.feature.maintenance.domain.model.MaintenanceKind
import com.example.automate.feature.maintenance.domain.model.MaintenanceRules
import com.example.automate.feature.maintenance.domain.model.MaintenanceValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceValidationTest {

    private val now = MaintenanceRules.parseDate("01.12.2026")!! + 1

    private fun validate(
        date: String = "15.11.2026",
        mileage: String = "120500",
        cost: String = "",
    ) = MaintenanceRules.validate(
        vehicleId = 7,
        kind = MaintenanceKind.OIL_CHANGE,
        date = date,
        mileage = mileage,
        cost = cost,
        serviceName = "  ",
        note = "Castrol 5W-30",
        now = now,
    )

    @Test
    fun `valid record keeps vehicle, type and parsed values`() {
        val r = validate(cost = "1 850".replace(" ", "")) as MaintenanceValidation.Valid
        assertEquals(7L, r.record.vehicleId)
        assertEquals("OIL_CHANGE", r.record.kind.name)
        assertEquals(120_500, r.record.mileageKm)
        assertEquals(1850.0, r.record.cost!!, 0.001)
        assertNull("порожня назва СТО не зберігається", r.record.serviceName)
        assertEquals("Castrol 5W-30", r.record.note)
    }

    @Test
    fun `cost with comma is accepted`() {
        val r = validate(cost = "99,5") as MaintenanceValidation.Valid
        assertEquals(99.5, r.record.cost!!, 0.001)
    }

    @Test
    fun `wrong date format and future date are rejected`() {
        val bad = validate(date = "2026-11-15") as MaintenanceValidation.Invalid
        val future = validate(date = "02.01.2027") as MaintenanceValidation.Invalid
        assertTrue(MaintenanceField.DATE in bad.errors)
        assertTrue(MaintenanceField.DATE in future.errors)
    }

    @Test
    fun `impossible calendar date is rejected`() {
        val r = validate(date = "31.02.2026") as MaintenanceValidation.Invalid
        assertTrue(MaintenanceField.DATE in r.errors)
    }

    @Test
    fun `missing mileage and negative cost are reported together`() {
        val r = validate(mileage = "", cost = "-1") as MaintenanceValidation.Invalid
        assertEquals(setOf(MaintenanceField.MILEAGE, MaintenanceField.COST), r.errors.keys)
    }

    @Test
    fun `unknown type from database maps to OTHER`() {
        assertEquals(MaintenanceKind.OTHER, MaintenanceKind.fromStorage("TURBO"))
    }
}
