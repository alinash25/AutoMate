package com.example.automate.feature.garage.data

import com.example.automate.data.local.DiagnosticRecordDao
import com.example.automate.data.local.VehicleDao
import com.example.automate.data.local.VehicleEntity
import com.example.automate.feature.garage.domain.repository.VehicleRepository
import com.example.automate.feature.garage.domain.model.FuelType
import com.example.automate.feature.garage.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Доступ до гаража.
 *
 * Перетворення між сутністю Room і моделлю домену робиться тут, тому домен не
 * бачить анотацій Room, а екрани не бачать назв колонок.
 */
class RoomVehicleRepository(
    private val vehicleDao: VehicleDao,
    private val diagnosticRecordDao: DiagnosticRecordDao,
) : VehicleRepository {

    override fun observeVehicles(): Flow<List<Vehicle>> =
        vehicleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeVehicle(id: Long): Flow<Vehicle?> =
        vehicleDao.observeById(id).map { it?.toDomain() }

    override suspend fun find(id: Long): Vehicle? = vehicleDao.findById(id)?.toDomain()

    override suspend fun findFirst(): Vehicle? = vehicleDao.findFirst()?.toDomain()

    override suspend fun count(): Int = vehicleDao.count()

    override suspend fun add(vehicle: Vehicle): Long = vehicleDao.insert(vehicle.toEntity())

    override suspend fun update(vehicle: Vehicle) = vehicleDao.update(vehicle.toEntity())

    /**
     * Оновлює пробіг, якщо нове значення більше за збережене.
     *
     * Зменшення пробігу зазвичай означає помилку введення, а не скручений
     * одометр, тому таке значення тихо ігнорується: інакше наступні інтервали
     * обслуговування порахувались би неправильно.
     */
    override suspend fun bumpMileage(vehicleId: Long, mileageKm: Int) {
        val current = vehicleDao.findById(vehicleId) ?: return
        if (mileageKm > current.mileageKm) {
            vehicleDao.updateMileage(vehicleId, mileageKm)
        }
    }

    /**
     * Видаляє авто.
     *
     * Записи ТО та витрат зникають каскадом разом з авто, а записи історії
     * діагностик спершу розривʼязуються, щоб лишитися в історії без авто.
     */
    override suspend fun delete(vehicleId: Long) {
        diagnosticRecordDao.detachVehicle(vehicleId)
        vehicleDao.deleteById(vehicleId)
    }
}

private fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = id,
    brand = brand,
    model = model,
    year = year,
    mileageKm = mileageKm,
    plate = plate,
    vin = vin,
    fuel = FuelType.fromStorage(fuel),
    tankLiters = tankLiters,
    createdAt = createdAt,
)

private fun Vehicle.toEntity(): VehicleEntity = VehicleEntity(
    id = id,
    brand = brand.trim(),
    model = model.trim(),
    year = year,
    mileageKm = mileageKm,
    plate = plate?.trim()?.takeIf { it.isNotEmpty() },
    vin = vin?.trim()?.takeIf { it.isNotEmpty() },
    fuel = fuel.name,
    tankLiters = tankLiters,
    createdAt = createdAt,
)
