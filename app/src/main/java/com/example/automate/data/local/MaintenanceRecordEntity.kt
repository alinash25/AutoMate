package com.example.automate.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Виконана робота з обслуговування або ремонту.
 *
 * `ForeignKey` з `CASCADE`: разом з видаленим авто мають зникнути і його записи
 * ТО, інакше в базі лишились би сироти, які ніде не показуються, але займають
 * місце і псують підсумки.
 */
@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["vehicle_id"]), Index(value = ["performed_at"])],
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "vehicle_id")
    val vehicleId: Long,

    /** Назва константи `MaintenanceType`. */
    @ColumnInfo(name = "type")
    val type: String,

    @ColumnInfo(name = "performed_at")
    val performedAt: Long,

    @ColumnInfo(name = "mileage_km")
    val mileageKm: Int,

    @ColumnInfo(name = "cost")
    val cost: Double?,

    @ColumnInfo(name = "service_name")
    val serviceName: String?,

    @ColumnInfo(name = "note")
    val note: String?,
)
