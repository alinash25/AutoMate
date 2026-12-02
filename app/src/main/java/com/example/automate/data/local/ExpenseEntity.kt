package com.example.automate.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Витрата на автомобіль. Видаляється разом з авто. */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["vehicle_id"]), Index(value = ["spent_at"])],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "vehicle_id")
    val vehicleId: Long,

    /** Назва константи `ExpenseCategory`. */
    @ColumnInfo(name = "category")
    val category: String,

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "spent_at")
    val spentAt: Long,

    @ColumnInfo(name = "mileage_km")
    val mileageKm: Int?,

    @ColumnInfo(name = "liters")
    val liters: Double?,

    /** Повна заправка; потрібна для методу full-to-full. */
    @ColumnInfo(name = "is_full_tank", defaultValue = "0")
    val isFullTank: Boolean,

    @ColumnInfo(name = "note")
    val note: String?,
)
