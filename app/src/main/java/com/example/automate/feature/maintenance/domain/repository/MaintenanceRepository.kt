package com.example.automate.feature.maintenance.domain.repository

import com.example.automate.feature.maintenance.domain.model.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

/** Контракт журналу ТО. Реалізації: Room (застосунок) і fake (JVM-тести). */
interface MaintenanceRepository {
    fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>>
    suspend fun add(record: MaintenanceRecord): Long
    suspend fun delete(id: Long)
}
