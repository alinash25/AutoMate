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
    entities = [DiagnosticRecordEntity::class],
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
         * Версія 1 до 2: додано колонку `vehicle` з маркою, моделлю і роком
         * автомобіля.
         *
         * Міграція, а не `fallbackToDestructiveMigration()`: історія діагностик
         * це дані користувача, і втрачати їх під час оновлення застосунку
         * неприпустимо. Колонка nullable, тому наявні рядки лишаються
         * коректними без заповнення значень.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN vehicle TEXT")
            }
        }

        fun build(context: Context): AutoMateDatabase =
            Room.databaseBuilder(context, AutoMateDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
