package com.example.automate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceRecordDao {

    @Query(
        "SELECT * FROM maintenance_records WHERE vehicle_id = :vehicleId " +
            "ORDER BY performed_at DESC"
    )
    fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MaintenanceRecordEntity?>

    @Query(
        "SELECT COUNT(*) FROM maintenance_records WHERE vehicle_id = :vehicleId"
    )
    suspend fun countForVehicle(vehicleId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: MaintenanceRecordEntity): Long

    @Update
    suspend fun update(record: MaintenanceRecordEntity)

    @Query("DELETE FROM maintenance_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM maintenance_records WHERE vehicle_id = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: Long)
}
