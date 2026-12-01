package com.example.automate

import com.example.automate.data.VehicleField
import com.example.automate.data.VehicleInfo
import com.example.automate.data.VehicleRules
import com.example.automate.data.VehicleStore
import com.example.automate.data.VehicleValidation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleRulesTest {

    @After
    fun reset() = VehicleStore.clear()

    @Test
    fun `valid form produces trimmed vehicle`() {
        val r = VehicleRules.validate(" Mazda ", "3", "2015", "120 000")
        assertEquals(
            VehicleValidation.Valid(VehicleInfo("Mazda", "3", 2015, 120_000)),
            r,
        )
    }

    @Test
    fun `year and mileage are optional`() {
        val r = VehicleRules.validate("Skoda", "Octavia", "", "")
        assertEquals(VehicleValidation.Valid(VehicleInfo("Skoda", "Octavia")), r)
    }

    @Test
    fun `empty brand and model are reported per field`() {
        val r = VehicleRules.validate("", "  ", "", "") as VehicleValidation.Invalid
        assertEquals(setOf(VehicleField.BRAND, VehicleField.MODEL), r.errors.keys)
    }

    @Test
    fun `year outside range and text year are rejected`() {
        val tooOld = VehicleRules.validate("VW", "Golf", "1970", "") as VehicleValidation.Invalid
        val text = VehicleRules.validate("VW", "Golf", "abc", "") as VehicleValidation.Invalid
        assertTrue(VehicleField.YEAR in tooOld.errors)
        assertTrue(VehicleField.YEAR in text.errors)
    }

    @Test
    fun `negative mileage is rejected`() {
        val r = VehicleRules.validate("VW", "Golf", "", "-5") as VehicleValidation.Invalid
        assertEquals(setOf(VehicleField.MILEAGE), r.errors.keys)
    }

    @Test
    fun `label formats mileage with spaces`() {
        assertEquals("Mazda 3, 2015, 120 000 км", VehicleInfo("Mazda", "3", 2015, 120_000).label())
    }

    @Test
    fun `store keeps last saved vehicle and can be cleared`() {
        VehicleStore.save(VehicleInfo("Mazda", "3"))
        VehicleStore.save(VehicleInfo("Skoda", "Octavia"))
        assertEquals("Skoda", VehicleStore.vehicle.value?.brand)
        VehicleStore.clear()
        assertNull(VehicleStore.vehicle.value)
    }
}
