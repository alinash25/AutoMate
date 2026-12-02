package com.example.automate.feature.maintenance.domain.repository

import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

/** Контракт журналу ТО (з лаб. 5). Реалізація: `RoomMaintenanceRepository`. */
interface MaintenanceRepository {
    fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>>
    fun observeRecord(id: Long): Flow<MaintenanceRecord?>
    suspend fun add(record: MaintenanceRecord): Long
    suspend fun update(record: MaintenanceRecord)
    suspend fun delete(id: Long)
    suspend fun countForVehicle(vehicleId: Long): Int
}
