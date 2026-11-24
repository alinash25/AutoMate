package com.example.automate.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.automate.data.local.AutoMateDatabase
import com.example.automate.data.local.DiagnosticRecordDao
import com.example.automate.data.local.DiagnosticRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Тести DAO на справжньому Room з базою в пам'яті.
 *
 * Запуск: `./gradlew connectedDebugAndroidTest` (потрібен емулятор або пристрій).
 */
@RunWith(AndroidJUnit4::class)
class DiagnosticRecordDaoTest {

    private lateinit var database: AutoMateDatabase
    private lateinit var dao: DiagnosticRecordDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AutoMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.diagnosticRecordDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun record(code: String, createdAt: Long) = DiagnosticRecordEntity(
        createdAt = createdAt,
        code = code,
        inputSummary = "Код $code",
        resultSummary = "Опис для $code",
        resultDetails = "Повні деталі для $code",
        severity = "medium",
        needsService = true,
    )

    @Test
    fun insertedRecordIsReadBack() = runTest {
        val id = dao.insert(record("P0301", 1_000L))

        val stored = dao.findById(id)
        assertEquals("P0301", stored?.code)
        assertEquals(DiagnosticRecordEntity.STATUS_READY, stored?.status)
    }

    @Test
    fun twoInsertsOfSameCodeCreateTwoRows() = runTest {
        dao.insert(record("P0301", 1_000L))
        dao.insert(record("P0301", 2_000L))

        assertEquals(2, dao.count())
    }

    @Test
    fun recordsAreOrderedNewestFirst() = runTest {
        dao.insert(record("P0128", 1_000L))
        dao.insert(record("P0300", 3_000L))
        dao.insert(record("P0420", 2_000L))

        val codes = dao.observeAll().first().map { it.code }
        assertEquals(listOf("P0300", "P0420", "P0128"), codes)
    }

    @Test
    fun deleteByIdRemovesOnlyOneRow() = runTest {
        val first = dao.insert(record("P0301", 1_000L))
        dao.insert(record("P0420", 2_000L))

        dao.deleteById(first)

        assertNull(dao.findById(first))
        assertEquals(1, dao.count())
    }

    @Test
    fun deleteAllClearsTable() = runTest {
        dao.insert(record("P0301", 1_000L))
        dao.insert(record("P0420", 2_000L))

        dao.deleteAll()

        assertTrue(dao.observeAll().first().isEmpty())
    }
}
