package com.example.automate.feature.garage.data

import android.content.Context
import android.content.SharedPreferences
import com.example.automate.data.local.VehicleDao
import com.example.automate.data.local.VehicleEntity
import com.example.automate.feature.garage.domain.model.FuelKind
import com.example.automate.feature.garage.domain.model.Vehicle
import com.example.automate.feature.garage.domain.model.VehicleInfo
import com.example.automate.feature.garage.domain.repository.ActiveVehicleIdStore
import com.example.automate.feature.garage.domain.repository.GarageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Реалізація гаража над Room.
 *
 * Перетворення сутність ↔ домен робиться тут, тому `VehicleEntity` не виходить
 * за межі шару data (у лаб. 4 екрани працювали із сутністю напряму).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomGarageRepository(
    private val dao: VehicleDao,
    private val activeStore: ActiveVehicleIdStore,
    private val clock: () -> Long = System::currentTimeMillis,
) : GarageRepository {

    override val activeVehicleId: StateFlow<Long?> = activeStore.activeVehicleId

    override fun observeVehicles(): Flow<List<Vehicle>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeActive(): Flow<Vehicle?> = activeStore.activeVehicleId.flatMapLatest { id ->
        if (id == null) flowOf(null) else dao.observeById(id).map { it?.toDomain() }
    }

    override suspend fun find(id: Long): Vehicle? = dao.findById(id)?.toDomain()

    override suspend fun add(info: VehicleInfo): Long {
        val id = dao.insert(info.toEntity(createdAt = clock()))
        if (activeStore.activeVehicleId.value == null) activeStore.setActive(id)
        return id
    }

    override suspend fun update(id: Long, info: VehicleInfo) {
        val existing = dao.findById(id) ?: return
        dao.update(info.toEntity(id = id, createdAt = existing.createdAt))
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
        if (activeStore.activeVehicleId.value == id) activeStore.setActive(dao.findFirst()?.id)
    }

    override fun setActive(id: Long) = activeStore.setActive(id)
}

/**
 * Вибір активного авто в `SharedPreferences` (ADR-13): одне число стану
 * інтерфейсу, а не дані користувача, тому без окремої таблиці Room.
 */
class SharedPrefsActiveVehicleStore(context: Context) : ActiveVehicleIdStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _active = MutableStateFlow(
        prefs.getLong(KEY_ACTIVE, NO_VEHICLE).takeIf { it != NO_VEHICLE }
    )
    override val activeVehicleId: StateFlow<Long?> = _active.asStateFlow()

    override fun setActive(vehicleId: Long?) {
        prefs.edit().apply {
            if (vehicleId == null) remove(KEY_ACTIVE) else putLong(KEY_ACTIVE, vehicleId)
        }.apply()
        _active.value = vehicleId
    }

    private companion object {
        const val PREFS_NAME = "automate_garage"
        const val KEY_ACTIVE = "active_vehicle_id"
        const val NO_VEHICLE = -1L
    }
}

private fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = id,
    brand = brand,
    model = model,
    year = year,
    mileageKm = mileageKm,
    plate = plate,
    fuel = FuelKind.fromStorage(fuel),
    createdAt = createdAt,
)

private fun VehicleInfo.toEntity(id: Long = 0, createdAt: Long): VehicleEntity = VehicleEntity(
    id = id,
    brand = brand,
    model = model,
    year = year,
    mileageKm = mileageKm,
    plate = plate,
    vin = null,
    fuel = fuel.name,
    tankLiters = null,
    createdAt = createdAt,
)
