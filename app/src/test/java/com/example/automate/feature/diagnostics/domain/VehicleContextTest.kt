package com.example.automate.feature.diagnostics.domain

import com.example.automate.feature.diagnostics.domain.model.VehicleContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleContextTest {

    @Test
    fun `порожня форма дає порожній контекст`() {
        val context = VehicleContext.fromInput("", "  ", "")

        assertTrue(context.isEmpty)
        assertNull(context.brand)
        assertNull(context.year)
    }

    @Test
    fun `пробіли обрізаються`() {
        val context = VehicleContext.fromInput("  Skoda ", " Octavia", "2014")

        assertEquals("Skoda", context.brand)
        assertEquals("Octavia", context.model)
        assertEquals(2014, context.year)
    }

    @Test
    fun `нечисловий рік відкидається без помилки`() {
        assertNull(VehicleContext.fromInput("Skoda", "", "дві тисячі").year)
    }

    @Test
    fun `рік поза розумними межами відкидається`() {
        assertNull(VehicleContext.fromInput("", "", "1800").year)
        assertNull(VehicleContext.fromInput("", "", "3000").year)
        assertEquals(1990, VehicleContext.fromInput("", "", "1990").year)
    }

    @Test
    fun `частково заповнена форма не вважається порожньою`() {
        assertEquals(false, VehicleContext.fromInput("Skoda", "", "").isEmpty)
    }
}
