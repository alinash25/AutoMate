package com.example.automate.feature.garage

import com.example.automate.data.FakeDiagnosticRecordDao
import com.example.automate.data.local.DiagnosticRecordEntity
import com.example.automate.feature.garage.data.RoomVehicleRepository
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.Vehicle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Логіка гаража без Room: перенесено з лаб. 5 на розширену модель авто. */
class RoomVehicleRepositoryTest {

    private val vehicleDao = FakeVehicleDao()
    private val diagnosticDao = FakeDiagnosticRecordDao()
    private val repo = RoomVehicleRepository(vehicleDao, diagnosticDao)

    private fun vehicle(brand: String, createdAt: Long, mileage: Int = 100_000) = Vehicle(
        brand = brand, model = "X", year = 2015, mileageKm = mileage, plate = " AA1234BB ",
        vin = null, fuel = FuelType.DIESEL, tankLiters = 55.0, createdAt = createdAt,
    )

    @Test
    fun `add and find map all fields and trim plate`() = runTest {
        val id = repo.add(vehicle("Mazda", 1))
        val found = repo.find(id)!!
        assertEquals("Mazda X", found.displayName)
        assertEquals("AA1234BB", found.plate)
        assertEquals(FuelType.DIESEL, found.fuel)
        assertEquals(55.0, found.tankLiters!!, 0.001)
    }

    @Test
    fun `vehicles are listed newest first`() = runTest {
        repo.add(vehicle("Old", 1))
        repo.add(vehicle("New", 2))
        assertEquals(listOf("New", "Old"), repo.observeVehicles().first().map { it.brand })
    }

    @Test
    fun `mileage only grows`() = runTest {
        val id = repo.add(vehicle("Mazda", 1, mileage = 120_000))
        repo.bumpMileage(id, 119_000)
        assertEquals(120_000, repo.find(id)!!.mileageKm)
        repo.bumpMileage(id, 121_500)
        assertEquals(121_500, repo.find(id)!!.mileageKm)
    }

    @Test
    fun `deleting vehicle keeps its diagnostic history detached`() = runTest {
        val id = repo.add(vehicle("Mazda", 1))
        diagnosticDao.insert(
            DiagnosticRecordEntity(
                createdAt = 5, code = "P0301", inputSummary = "Код P0301", resultSummary = "x",
                resultDetails = "x", severity = "medium", needsService = true, vehicleId = id,
            )
        )
        repo.delete(id)
        assertNull(repo.find(id))
        val record = diagnosticDao.observeAll().first().single()
        assertNull(record.vehicleId)
    }
}
