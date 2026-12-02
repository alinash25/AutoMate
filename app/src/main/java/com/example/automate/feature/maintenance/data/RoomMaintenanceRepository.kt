package com.example.automate.feature.maintenance.data

import com.example.automate.data.local.MaintenanceRecordDao
import com.example.automate.data.local.MaintenanceRecordEntity
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.model.MaintenanceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Доступ до записів обслуговування одного авто. */
class RoomMaintenanceRepository(
    private val dao: MaintenanceRecordDao,
) : MaintenanceRepository {

    override fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        dao.observeForVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observeRecord(id: Long): Flow<MaintenanceRecord?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun add(record: MaintenanceRecord): Long = dao.insert(record.toEntity())

    override suspend fun update(record: MaintenanceRecord) = dao.update(record.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun countForVehicle(vehicleId: Long): Int = dao.countForVehicle(vehicleId)
}

private fun MaintenanceRecordEntity.toDomain(): MaintenanceRecord = MaintenanceRecord(
    id = id,
    vehicleId = vehicleId,
    type = MaintenanceType.fromStorage(type),
    performedAt = performedAt,
    mileageKm = mileageKm,
    cost = cost,
    serviceName = serviceName,
    note = note,
)

private fun MaintenanceRecord.toEntity(): MaintenanceRecordEntity = MaintenanceRecordEntity(
    id = id,
    vehicleId = vehicleId,
    type = type.name,
    performedAt = performedAt,
    mileageKm = mileageKm,
    cost = cost,
    serviceName = serviceName?.trim()?.takeIf { it.isNotEmpty() },
    note = note?.trim()?.takeIf { it.isNotEmpty() },
)
