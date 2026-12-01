package com.example.automate.feature.maintenance.data

import com.example.automate.data.local.MaintenanceRecordDao
import com.example.automate.data.local.MaintenanceRecordEntity
import com.example.automate.feature.maintenance.domain.model.MaintenanceKind
import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Журнал ТО над Room; сутність бази не виходить за межі цього класу. */
class RoomMaintenanceRepository(private val dao: MaintenanceRecordDao) : MaintenanceRepository {

    override fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        dao.observeForVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun add(record: MaintenanceRecord): Long = dao.insert(record.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

private fun MaintenanceRecordEntity.toDomain() = MaintenanceRecord(
    id = id,
    vehicleId = vehicleId,
    kind = MaintenanceKind.fromStorage(type),
    performedAt = performedAt,
    mileageKm = mileageKm,
    cost = cost,
    serviceName = serviceName,
    note = note,
)

private fun MaintenanceRecord.toEntity() = MaintenanceRecordEntity(
    id = id,
    vehicleId = vehicleId,
    type = kind.name,
    performedAt = performedAt,
    mileageKm = mileageKm,
    cost = cost,
    serviceName = serviceName,
    note = note,
)
