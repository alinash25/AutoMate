package com.example.automate.data

import com.example.automate.data.local.VehicleDao
import com.example.automate.data.local.VehicleEntity
import kotlinx.coroutines.flow.Flow

/**
 * Гараж: усі автомобілі користувача в локальній базі.
 *
 * Той самий принцип, що й у [HistoryRepository]: екрани і ViewModel не бачать
 * DAO, а вибір «активного» авто зберігається окремо в [ActiveVehicleStore].
 */
class GarageRepository(
    private val dao: VehicleDao,
    private val activeVehicleStore: ActiveVehicleStore,
) {

    fun observeAll(): Flow<List<VehicleEntity>> = dao.observeAll()

    fun observeById(id: Long): Flow<VehicleEntity?> = dao.observeById(id)

    suspend fun findById(id: Long): VehicleEntity? = dao.findById(id)

    /** Додає авто. Перше додане авто автоматично стає активним. */
    suspend fun add(info: VehicleInfo, createdAt: Long = System.currentTimeMillis()): Long {
        val id = dao.insert(info.toEntity(createdAt = createdAt))
        if (activeVehicleStore.activeVehicleId.value == null) activeVehicleStore.setActive(id)
        return id
    }

    suspend fun update(id: Long, info: VehicleInfo) {
        val existing = dao.findById(id) ?: return
        dao.update(info.toEntity(id = id, createdAt = existing.createdAt))
    }

    /**
     * Видаляє авто разом з його журналом обслуговування (ForeignKey CASCADE).
     * Якщо видалено активне авто, активним стає найстаріше з тих, що лишились.
     */
    suspend fun delete(id: Long) {
        dao.deleteById(id)
        if (activeVehicleStore.activeVehicleId.value == id) {
            activeVehicleStore.setActive(dao.findFirst()?.id)
        }
    }

    fun setActive(id: Long) = activeVehicleStore.setActive(id)
}

fun VehicleEntity.toInfo(): VehicleInfo = VehicleInfo(
    brand = brand,
    model = model,
    year = year,
    mileageKm = mileageKm,
    plate = plate,
    fuel = FuelKind.fromStorage(fuel),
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
