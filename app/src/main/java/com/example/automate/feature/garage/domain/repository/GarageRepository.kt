package com.example.automate.feature.garage.domain.repository

import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.model.VehicleInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Контракт гаража.
 *
 * У лаб. 4 `GarageRepository` був конкретним класом над Room, і ViewModel
 * неможливо було перевірити без бази. Тепер ViewModel залежать від цього
 * інтерфейсу; реалізації: `RoomGarageRepository` (застосунок) і
 * `FakeGarageRepository` (JVM-тести).
 */
interface GarageRepository {
    fun observeVehicles(): Flow<List<Vehicle>>

    /** Активне авто або null, якщо гараж порожній. */
    fun observeActive(): Flow<Vehicle?>

    val activeVehicleId: StateFlow<Long?>

    suspend fun find(id: Long): Vehicle?

    /** Додає авто; перше додане стає активним. Повертає id. */
    suspend fun add(info: VehicleInfo): Long

    suspend fun update(id: Long, info: VehicleInfo)

    /** Видаляє авто разом з журналом ТО; активним стає найстаріше з решти. */
    suspend fun delete(id: Long)

    fun setActive(id: Long)
}

/** Де зберігається вибір активного авто (SharedPreferences або памʼять у тестах). */
interface ActiveVehicleIdStore {
    val activeVehicleId: StateFlow<Long?>
    fun setActive(vehicleId: Long?)
}
