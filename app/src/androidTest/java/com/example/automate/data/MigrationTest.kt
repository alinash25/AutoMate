package com.example.automate.data

import android.content.ContentValues
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.automate.data.local.AutoMateDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Перевірка міграції схеми з версії 1 (лаб. 4) через 2 (лаб. 6) на версію 3 (лаб. 7).
 *
 * База створюється за схемою версії 1 (історія, гараж, журнал ТО), у неї
 * пишуться дані, далі виконується міграція: дані мають лишитися на місці, а
 * нові колонки й таблиці зʼявитися.
 *
 * Запуск: `./gradlew connectedDebugAndroidTest` (потрібен емулятор).
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private companion object {
        const val DB_NAME = "migration-test.db"

        val CREATE_V1 = listOf(
            """
            CREATE TABLE IF NOT EXISTS diagnostic_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                created_at INTEGER NOT NULL,
                code TEXT NOT NULL,
                input_summary TEXT NOT NULL,
                result_summary TEXT NOT NULL,
                result_details TEXT NOT NULL,
                severity TEXT NOT NULL,
                needs_service INTEGER NOT NULL,
                status TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS `vehicles` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `brand` TEXT NOT NULL, `model` TEXT NOT NULL, `year` INTEGER,
                `mileage_km` INTEGER NOT NULL, `plate` TEXT, `vin` TEXT,
                `fuel` TEXT NOT NULL, `tank_liters` REAL, `created_at` INTEGER NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS `maintenance_records` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `vehicle_id` INTEGER NOT NULL, `type` TEXT NOT NULL,
                `performed_at` INTEGER NOT NULL, `mileage_km` INTEGER NOT NULL,
                `cost` REAL, `service_name` TEXT, `note` TEXT,
                FOREIGN KEY(`vehicle_id`) REFERENCES `vehicles`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """,
        )
    }

    private lateinit var helper: SupportSQLiteOpenHelper

    @Before
    fun createVersion1Database() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(DB_NAME)
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(DB_NAME)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    CREATE_V1.forEach { db.execSQL(it) }
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, old: Int, new: Int) = Unit
            })
            .build()
        helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
    }

    @After
    fun closeDatabase() {
        helper.close()
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(DB_NAME)
    }

    private fun seedVersion1(db: SupportSQLiteDatabase) {
        db.insert("diagnostic_records", 0, ContentValues().apply {
            put("created_at", 1_000L); put("code", "P0301"); put("input_summary", "Код P0301")
            put("result_summary", "Пропуски запалювання"); put("result_details", "Деталі")
            put("severity", "medium"); put("needs_service", 1); put("status", "готово")
        })
        db.insert("vehicles", 0, ContentValues().apply {
            put("brand", "Mazda"); put("model", "3"); put("year", 2015); put("mileage_km", 120_000)
            put("fuel", "PETROL"); put("created_at", 1L)
        })
        db.insert("maintenance_records", 0, ContentValues().apply {
            put("vehicle_id", 1); put("type", "OIL_CHANGE"); put("performed_at", 5L)
            put("mileage_km", 119_000); put("cost", 1850.0)
        })
    }

    private fun columns(db: SupportSQLiteDatabase, table: String): List<String> {
        val result = mutableListOf<String>()
        db.query("PRAGMA table_info($table)").use { c ->
            while (c.moveToNext()) result += c.getString(c.getColumnIndexOrThrow("name"))
        }
        return result
    }

    @Test
    fun migrationKeepsHistoryGarageAndMaintenance() {
        val db = helper.writableDatabase
        seedVersion1(db)

        AutoMateDatabase.MIGRATION_1_2.migrate(db)
        AutoMateDatabase.MIGRATION_2_3.migrate(db)

        db.query("SELECT code, vehicle, vehicle_id FROM diagnostic_records").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("P0301", c.getString(0))
            assertTrue("для старих записів авто невідоме", c.isNull(1) && c.isNull(2))
        }
        db.query("SELECT COUNT(*) FROM vehicles").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT cost FROM maintenance_records").use { c ->
            c.moveToFirst(); assertEquals(1850.0, c.getDouble(0), 0.001)
        }
    }

    @Test
    fun migrationAddsVehicleColumnsToHistory() {
        val db = helper.writableDatabase
        AutoMateDatabase.MIGRATION_1_2.migrate(db)
        AutoMateDatabase.MIGRATION_2_3.migrate(db)
        val cols = columns(db, "diagnostic_records")
        assertTrue("vehicle" in cols)
        assertTrue("vehicle_id" in cols)
        assertEquals(11, cols.size)
    }

    @Test
    fun migrationCreatesExpensesAndAssistanceTables() {
        val db = helper.writableDatabase
        seedVersion1(db)
        AutoMateDatabase.MIGRATION_1_2.migrate(db)
        AutoMateDatabase.MIGRATION_2_3.migrate(db)

        assertTrue("is_full_tank" in columns(db, "expenses"))
        assertTrue("phone" in columns(db, "assistance_contacts"))

        db.insert("expenses", 0, ContentValues().apply {
            put("vehicle_id", 1); put("category", "FUEL"); put("amount", 2100.0)
            put("spent_at", 10L); put("liters", 40.0); put("is_full_tank", 1)
        })
        db.query("SELECT COUNT(*) FROM expenses").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
    }

    @Test
    fun migrationIsDeclaredForConsecutiveVersions() {
        assertEquals(1, AutoMateDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AutoMateDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, AutoMateDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AutoMateDatabase.MIGRATION_2_3.endVersion)
    }
}
