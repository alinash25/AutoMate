package com.example.automate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticRecordDao {

    /**
     * Потік усіх записів у зворотному хронологічному порядку.
     * Екран історії підписується на нього і оновлюється автоматично.
     */
    @Query("SELECT * FROM diagnostic_records ORDER BY created_at DESC")
    fun observeAll(): Flow<List<DiagnosticRecordEntity>>

    @Query("SELECT * FROM diagnostic_records WHERE id = :id")
    suspend fun findById(id: Long): DiagnosticRecordEntity?

    /**
     * Додає новий рядок. Стратегія конфлікту свідомо не задається: кожен
     * запуск діагностики має створювати окремий запис, а не перезаписувати
     * попередній (`OnConflictStrategy.REPLACE` зберігав би лише останній).
     */
    @Insert
    suspend fun insert(record: DiagnosticRecordEntity): Long

    @Query("DELETE FROM diagnostic_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diagnostic_records")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM diagnostic_records")
    suspend fun count(): Int
}
