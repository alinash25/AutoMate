package com.example.automate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DiagnosticRecordEntity::class,
        VehicleEntity::class,
        MaintenanceRecordEntity::class,
        ExpenseEntity::class,
        AssistanceContactEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AutoMateDatabase : RoomDatabase() {

    abstract fun diagnosticRecordDao(): DiagnosticRecordDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun assistanceContactDao(): AssistanceContactDao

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

        /**
         * Версія 2 (лаб. 6) до 3 (лаб. 7): авто в історії діагностик (DF-11) і
         * власні контакти дорожньої допомоги. Нові колонки nullable, тому наявні
         * записи лишаються коректними.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN vehicle TEXT")
                db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN vehicle_id INTEGER")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_diagnostic_records_vehicle_id` " +
                        "ON `diagnostic_records` (`vehicle_id`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `assistance_contacts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `city` TEXT,
                        `phone` TEXT NOT NULL,
                        `note` TEXT,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_assistance_contacts_kind` " +
                        "ON `assistance_contacts` (`kind`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_assistance_contacts_created_at` " +
                        "ON `assistance_contacts` (`created_at`)"
                )
            }
        }

        fun build(context: Context): AutoMateDatabase =
            Room.databaseBuilder(context, AutoMateDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
