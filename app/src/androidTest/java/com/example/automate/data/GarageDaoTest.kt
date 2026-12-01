package com.example.automate.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.automate.data.local.AutoMateDatabase
import com.example.automate.data.local.MaintenanceRecordEntity
import com.example.automate.data.local.VehicleEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Перевіряє гараж і журнал на справжній Room-базі в памʼяті. */
@RunWith(AndroidJUnit4::class)
class GarageDaoTest {

    private lateinit var db: AutoMateDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AutoMateDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() = db.close()

    private fun vehicle(brand: String, createdAt: Long) = VehicleEntity(
        brand = brand, model = "X", year = 2015, mileageKm = 1000, plate = null,
        vin = null, fuel = "PETROL", tankLiters = null, createdAt = createdAt,
    )

    @Test
    fun vehiclesAreListedNewestFirst() = runTest {
        db.vehicleDao().insert(vehicle("Old", 1))
        db.vehicleDao().insert(vehicle("New", 2))
        assertEquals(listOf("New", "Old"), db.vehicleDao().observeAll().first().map { it.brand })
    }

    @Test
    fun deletingVehicleRemovesItsMaintenanceRecords() = runTest {
        val a = db.vehicleDao().insert(vehicle("A", 1))
        val b = db.vehicleDao().insert(vehicle("B", 2))
        val dao = db.maintenanceRecordDao()
        dao.insert(MaintenanceRecordEntity(vehicleId = a, type = "OIL_CHANGE", performedAt = 1, mileageKm = 1, cost = null, serviceName = null, note = null))
        dao.insert(MaintenanceRecordEntity(vehicleId = b, type = "REPAIR", performedAt = 2, mileageKm = 2, cost = 10.0, serviceName = null, note = null))

        db.vehicleDao().deleteById(a)

        assertEquals(0, dao.countForVehicle(a))
        assertEquals(1, dao.countForVehicle(b))
    }
}
