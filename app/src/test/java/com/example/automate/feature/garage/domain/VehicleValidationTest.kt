package com.example.automate.feature.garage.domain

import com.example.automate.feature.garage.domain.model.VehicleField
import com.example.automate.feature.garage.domain.model.VehicleValidation
import com.example.automate.feature.garage.domain.model.validateVehicleInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тести валідації форми автомобіля. */
class VehicleValidationTest {

    private val currentYear = 2026

    private fun validate(
        brand: String = "Volkswagen",
        model: String = "Passat",
        year: String = "2014",
        mileage: String = "172000",
        tank: String = "",
    ) = validateVehicleInput(brand, model, year, mileage, tank, currentYear)

    @Test
    fun `коректні дані проходять`() {
        assertEquals(VehicleValidation.Valid, validate())
    }

    @Test
    fun `порожня марка і модель дають помилки`() {
        val result = validate(brand = "", model = "") as VehicleValidation.Invalid

        assertTrue(result.errors.containsKey(VehicleField.BRAND))
        assertTrue(result.errors.containsKey(VehicleField.MODEL))
    }

    @Test
    fun `пробіг обовʼязковий`() {
        val result = validate(mileage = "") as VehicleValidation.Invalid
        assertTrue(result.errors.containsKey(VehicleField.MILEAGE))
    }

    @Test
    fun `рік у майбутньому відхиляється`() {
        val result = validate(year = "2030") as VehicleValidation.Invalid
        assertTrue(result.errors.containsKey(VehicleField.YEAR))
    }

    @Test
    fun `рік можна не вказувати`() {
        assertEquals(VehicleValidation.Valid, validate(year = ""))
    }

    @Test
    fun `нечисловий пробіг відхиляється`() {
        val result = validate(mileage = "багато") as VehicleValidation.Invalid
        assertTrue(result.errors.containsKey(VehicleField.MILEAGE))
    }

    @Test
    fun `обсяг бака поза межами відхиляється`() {
        val result = validate(tank = "5") as VehicleValidation.Invalid
        assertTrue(result.errors.containsKey(VehicleField.TANK))
    }

    @Test
    fun `обсяг бака з комою приймається`() {
        assertEquals(VehicleValidation.Valid, validate(tank = "55,5"))
    }
}
