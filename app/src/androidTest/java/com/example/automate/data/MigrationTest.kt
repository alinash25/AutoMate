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
 * Перевірка міграції схеми з версії 1 на версію 2.
 *
 * Головне, що тут перевіряється: дані користувача не втрачаються. База
 * створюється за схемою версії 1, у неї пишеться запис, далі виконується
 * міграція, і запис має залишитись на місці з новою колонкою `vehicle`.
 *
 * Запуск: `./gradlew connectedDebugAndroidTest` (потрібен емулятор).
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private companion object {
        const val DB_NAME = "migration-test.db"

        // Схема версії 1: та сама таблиця, але без колонки vehicle.
        const val CREATE_V1 = """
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
        """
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
                    db.execSQL(CREATE_V1)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, old: Int, new: Int) = Unit
            })
            .build()

        helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
    }

    @After
    fun closeDatabase() {
        helper.close()
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .deleteDatabase(DB_NAME)
    }

    private fun insertVersion1Record(db: SupportSQLiteDatabase) {
        val values = ContentValues().apply {
            put("created_at", 1_000L)
            put("code", "P0301")
            put("input_summary", "Код P0301")
            put("result_summary", "Пропуски запалювання")
            put("result_details", "Повні деталі")
            put("severity", "medium")
            put("needs_service", 1)
            put("status", "готово")
        }
        db.insert("diagnostic_records", 0, values)
    }

    @Test
    fun migrationKeepsExistingRecords() {
        val db = helper.writableDatabase
        insertVersion1Record(db)

        AutoMateDatabase.MIGRATION_1_2.migrate(db)

        db.query("SELECT code, result_summary, vehicle FROM diagnostic_records").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.count)
            assertEquals("P0301", cursor.getString(0))
            assertEquals("Пропуски запалювання", cursor.getString(1))
            // Для рядків, створених до міграції, автомобіль невідомий.
            assertTrue(cursor.isNull(2))
        }
    }

    @Test
    fun migrationAddsNullableVehicleColumn() {
        val db = helper.writableDatabase

        AutoMateDatabase.MIGRATION_1_2.migrate(db)

        val columns = mutableListOf<String>()
        db.query("PRAGMA table_info(diagnostic_records)").use { cursor ->
            while (cursor.moveToNext()) {
                columns += cursor.getString(cursor.getColumnIndexOrThrow("name"))
            }
        }
        assertTrue("vehicle" in columns)
        assertEquals(10, columns.size)
    }

    @Test
    fun recordsCreatedAfterMigrationStoreVehicle() {
        val db = helper.writableDatabase
        AutoMateDatabase.MIGRATION_1_2.migrate(db)

        val values = ContentValues().apply {
            put("created_at", 2_000L)
            put("code", "P0171")
            put("input_summary", "Код P0171, Skoda Octavia 2014")
            put("result_summary", "Збіднена суміш")
            put("result_details", "Повні деталі")
            put("severity", "medium")
            put("needs_service", 1)
            put("status", "готово")
            put("vehicle", "Skoda Octavia 2014")
        }
        db.insert("diagnostic_records", 0, values)

        db.query("SELECT vehicle FROM diagnostic_records WHERE code = 'P0171'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Skoda Octavia 2014", cursor.getString(0))
        }
    }

    @Test
    fun migrationIsDeclaredForConsecutiveVersions() {
        assertEquals(1, AutoMateDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AutoMateDatabase.MIGRATION_1_2.endVersion)
    }
}
