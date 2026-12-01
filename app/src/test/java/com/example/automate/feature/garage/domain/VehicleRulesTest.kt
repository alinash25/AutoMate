package com.example.automate.feature.garage.domain

import com.example.automate.feature.garage.domain.model.FuelKind
import com.example.automate.feature.garage.domain.model.VehicleField
import com.example.automate.feature.garage.domain.model.VehicleInfo
import com.example.automate.feature.garage.domain.model.VehicleRules
import com.example.automate.feature.garage.domain.model.VehicleValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleRulesTest {

    @Test
    fun `valid form produces trimmed vehicle with plate in upper case`() {
        val r = VehicleRules.validate(" Mazda ", "3", "2015", "120 000", " ka1234ab ", FuelKind.DIESEL)
        assertEquals(
            VehicleValidation.Valid(VehicleInfo("Mazda", "3", 2015, 120_000, "KA1234AB", FuelKind.DIESEL)),
            r,
        )
    }

    @Test
    fun `year is optional but mileage is required since lab 4`() {
        val ok = VehicleRules.validate("Skoda", "Octavia", "", "0")
        assertEquals(VehicleValidation.Valid(VehicleInfo("Skoda", "Octavia", null, 0)), ok)

        val noMileage = VehicleRules.validate("Skoda", "Octavia", "", "") as VehicleValidation.Invalid
        assertEquals(setOf(VehicleField.MILEAGE), noMileage.errors.keys)
    }

    @Test
    fun `empty brand and model are reported per field`() {
        val r = VehicleRules.validate("", "  ", "", "1000") as VehicleValidation.Invalid
        assertEquals(setOf(VehicleField.BRAND, VehicleField.MODEL), r.errors.keys)
    }

    @Test
    fun `year outside range and text year are rejected`() {
        val tooOld = VehicleRules.validate("VW", "Golf", "1970", "1") as VehicleValidation.Invalid
        val text = VehicleRules.validate("VW", "Golf", "abc", "1") as VehicleValidation.Invalid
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
    fun `unknown fuel name from database falls back to petrol`() {
        assertEquals(FuelKind.PETROL, FuelKind.fromStorage("STEAM"))
        assertEquals(FuelKind.LPG, FuelKind.fromStorage("LPG"))
    }
}
