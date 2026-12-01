package com.example.automate.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {

    @Query("SELECT * FROM vehicles ORDER BY created_at DESC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles ORDER BY created_at ASC LIMIT 1")
    suspend fun findFirst(): VehicleEntity?

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    /**
     * Оновлює лише пробіг.
     *
     * Окремий запит, бо пробіг змінюється найчастіше, зокрема автоматично під
     * час додавання заправки, і перезаписувати через нього всю сутність означало
     * б ризик затерти поля, змінені на іншому екрані.
     */
    @Query("UPDATE vehicles SET mileage_km = :mileageKm WHERE id = :id")
    suspend fun updateMileage(id: Long, mileageKm: Int)

    @Delete
    suspend fun delete(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteById(id: Long)
}
