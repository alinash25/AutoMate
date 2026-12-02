package com.example.automate.data

import com.example.automate.data.local.DiagnosticRecordDao
import com.example.automate.data.local.DiagnosticRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Реалізація DAO в пам'яті для JVM-тестів репозиторію.
 *
 * Повторює поведінку Room у тому, що важливо для тестів: автоінкремент id,
 * сортування за `created_at` у зворотному порядку і потік змін.
 */
class FakeDiagnosticRecordDao : DiagnosticRecordDao {

    private var nextId = 1L
    private val storage = MutableStateFlow<List<DiagnosticRecordEntity>>(emptyList())

    override fun observeAll(): Flow<List<DiagnosticRecordEntity>> =
        storage.map { records -> records.sortedByDescending { it.createdAt } }

    override fun observeForVehicle(vehicleId: Long): Flow<List<DiagnosticRecordEntity>> =
        storage.map { records ->
            records.filter { it.vehicleId == vehicleId }.sortedByDescending { it.createdAt }
        }

    override suspend fun detachVehicle(vehicleId: Long) {
        storage.value = storage.value.map {
            if (it.vehicleId == vehicleId) it.copy(vehicleId = null) else it
        }
    }

    override suspend fun findById(id: Long): DiagnosticRecordEntity? =
        storage.value.firstOrNull { it.id == id }

    override suspend fun insert(record: DiagnosticRecordEntity): Long {
        val id = nextId++
        storage.value = storage.value + record.copy(id = id)
        return id
    }

    override suspend fun deleteById(id: Long) {
        storage.value = storage.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        storage.value = emptyList()
    }

    override suspend fun count(): Int = storage.value.size
}
