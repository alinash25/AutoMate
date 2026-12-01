package com.example.automate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Локальна база застосунку.
 *
 * Версія 1 містить три таблиці: історію діагностик, гараж автомобілів і журнал
 * обслуговування. Гараж і журнал з'явилися в лаб. 4 разом з історією, тому
 * окремої міграції для них не потрібно: це перша версія схеми.
 */
@Database(
    entities = [
        DiagnosticRecordEntity::class,
        VehicleEntity::class,
        MaintenanceRecordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AutoMateDatabase : RoomDatabase() {

    abstract fun diagnosticRecordDao(): DiagnosticRecordDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao

    companion object {
        private const val DATABASE_NAME = "automate.db"

        fun build(context: Context): AutoMateDatabase =
            Room.databaseBuilder(context, AutoMateDatabase::class.java, DATABASE_NAME)
                .build()
    }
}
