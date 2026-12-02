package com.example.automate.feature.garage.domain.repository

import com.example.automate.feature.garage.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

/**
 * Контракт гаража. З лаб. 5 екрани і ViewModel залежать від інтерфейсу, а не
 * від Room: реалізація `RoomVehicleRepository` створюється в `AppContainer`.
 */
interface VehicleRepository {
    fun observeVehicles(): Flow<List<Vehicle>>
    fun observeVehicle(id: Long): Flow<Vehicle?>
    suspend fun find(id: Long): Vehicle?
    suspend fun findFirst(): Vehicle?
    suspend fun count(): Int
    suspend fun add(vehicle: Vehicle): Long
    suspend fun update(vehicle: Vehicle)

    /** Оновлює пробіг, лише якщо нове значення більше за збережене. */
    suspend fun bumpMileage(vehicleId: Long, mileageKm: Int)

    /** Видаляє авто; ТО і витрати каскадом, історія діагностик розвʼязується. */
    suspend fun delete(vehicleId: Long)
}
