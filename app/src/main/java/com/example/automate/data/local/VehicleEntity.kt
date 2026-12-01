package com.example.automate.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Автомобіль у локальній базі.
 *
 * Гараж не має жодного віддаленого джерела: авто існує лише на пристрої, тому
 * база це єдине джерело правди і застосунок працює офлайн повністю.
 */
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["created_at"])],
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "brand")
    val brand: String,

    @ColumnInfo(name = "model")
    val model: String,

    @ColumnInfo(name = "year")
    val year: Int?,

    @ColumnInfo(name = "mileage_km")
    val mileageKm: Int,

    @ColumnInfo(name = "plate")
    val plate: String?,

    @ColumnInfo(name = "vin")
    val vin: String?,

    /** Назва константи `FuelType`; рядок, щоб порядок enum не ламав дані. */
    @ColumnInfo(name = "fuel")
    val fuel: String,

    @ColumnInfo(name = "tank_liters")
    val tankLiters: Double?,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
