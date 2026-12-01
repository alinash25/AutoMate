package com.example.automate.feature.garage

import com.example.automate.feature.garage.data.RoomGarageRepository
import com.example.automate.feature.garage.domain.model.FuelKind
import com.example.automate.feature.garage.domain.model.VehicleInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Логіка гаража перевіряється без Room і без SharedPreferences. */
class RoomGarageRepositoryTest {

    private var now = 1_000L
    private val dao = FakeVehicleDao()
    private val active = InMemoryActiveVehicleStore()
    private val repo = RoomGarageRepository(dao, active) { now++ }

    private val mazda = VehicleInfo("Mazda", "3", 2015, 120_000, "KA1234AB", FuelKind.PETROL)
    private val skoda = VehicleInfo("Skoda", "Octavia", 2018, 80_000)

    @Test
    fun `first added vehicle becomes active, second does not`() = runTest {
        val first = repo.add(mazda)
        repo.add(skoda)
        assertEquals(first, active.activeVehicleId.value)
    }

    @Test
    fun `entity is mapped to domain model without Room types`() = runTest {
        val id = repo.add(mazda)
        val vehicle = repo.find(id)!!
        assertEquals("Mazda 3", vehicle.displayName)
        assertEquals(FuelKind.PETROL, vehicle.fuel)
        assertEquals("Mazda 3, 2015, 120 000 км", vehicle.label())
    }

    @Test
    fun `deleting active vehicle makes the oldest remaining one active`() = runTest {
        val a = repo.add(mazda)
        val b = repo.add(skoda)
        val c = repo.add(skoda.copy(model = "Fabia"))
        repo.setActive(c)

        repo.delete(c)

        assertEquals(a, active.activeVehicleId.value)
        repo.delete(a)
        assertEquals(b, active.activeVehicleId.value)
    }

    @Test
    fun `deleting last vehicle clears active selection`() = runTest {
        val id = repo.add(mazda)
        repo.delete(id)
        assertNull(active.activeVehicleId.value)
        assertNull(repo.observeActive().first())
    }

    @Test
    fun `update keeps creation time and id`() = runTest {
        val id = repo.add(mazda)
        val created = repo.find(id)!!.createdAt
        repo.update(id, mazda.copy(mileageKm = 125_000))
        val updated = repo.find(id)!!
        assertEquals(125_000, updated.mileageKm)
        assertEquals(created, updated.createdAt)
    }

    @Test
    fun `observeActive follows switching between vehicles`() = runTest {
        repo.add(mazda)
        val b = repo.add(skoda)
        assertEquals("Mazda", repo.observeActive().first()?.brand)
        repo.setActive(b)
        assertEquals("Skoda", repo.observeActive().first()?.brand)
    }
}
