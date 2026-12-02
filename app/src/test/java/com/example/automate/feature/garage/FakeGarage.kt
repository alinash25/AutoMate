package com.example.automate.feature.garage

import com.example.automate.data.local.VehicleDao
import com.example.automate.data.local.VehicleEntity
import com.example.automate.feature.garage.domain.repository.ActiveVehicleStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/** DAO гаража в памʼяті: автоінкремент id і сортування як у Room. */
class FakeVehicleDao : VehicleDao {
    private var nextId = 1L
    val rows = MutableStateFlow<List<VehicleEntity>>(emptyList())

    override fun observeAll(): Flow<List<VehicleEntity>> =
        rows.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeById(id: Long): Flow<VehicleEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun findById(id: Long): VehicleEntity? = rows.value.firstOrNull { it.id == id }
    override suspend fun findFirst(): VehicleEntity? = rows.value.minByOrNull { it.createdAt }
    override suspend fun count(): Int = rows.value.size

    override suspend fun insert(vehicle: VehicleEntity): Long {
        val id = nextId++
        rows.value = rows.value + vehicle.copy(id = id)
        return id
    }

    override suspend fun update(vehicle: VehicleEntity) {
        rows.value = rows.value.map { if (it.id == vehicle.id) vehicle else it }
    }

    override suspend fun updateMileage(id: Long, mileageKm: Int) {
        rows.value = rows.value.map { if (it.id == id) it.copy(mileageKm = mileageKm) else it }
    }

    override suspend fun delete(vehicle: VehicleEntity) = deleteById(vehicle.id)

    override suspend fun deleteById(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

/** Вибір активного авто в памʼяті замість SharedPreferences. */
class InMemoryActiveVehicleStore(initial: Long? = null) : ActiveVehicleStore {
    private val _active = MutableStateFlow(initial)
    override val activeVehicleId: StateFlow<Long?> = _active.asStateFlow()
    override fun setActive(vehicleId: Long?) {
        _active.value = vehicleId
    }
    override fun clearIfMatches(vehicleId: Long) {
        if (_active.value == vehicleId) _active.value = null
    }
}
