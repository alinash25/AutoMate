package com.example.automate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        ExpenseEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AutoMateDatabase : RoomDatabase() {

    abstract fun diagnosticRecordDao(): DiagnosticRecordDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        private const val DATABASE_NAME = "automate.db"

        /**
         * Версія 1 (лаб. 4-5) до 2 (лаб. 6): таблиця витрат. Історія, гараж і
         * журнал ТО не змінюються, тому дані користувача не втрачаються.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `vehicle_id` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `spent_at` INTEGER NOT NULL,
                        `mileage_km` INTEGER,
                        `liters` REAL,
                        `is_full_tank` INTEGER NOT NULL DEFAULT 0,
                        `note` TEXT,
                        FOREIGN KEY(`vehicle_id`) REFERENCES `vehicles`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expenses_vehicle_id` " +
                        "ON `expenses` (`vehicle_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expenses_spent_at` " +
                        "ON `expenses` (`spent_at`)"
                )
            }
        }

        fun build(context: Context): AutoMateDatabase =
            Room.databaseBuilder(context, AutoMateDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
