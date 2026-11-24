package com.example.automate.data

import com.example.automate.data.local.DiagnosticRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HistoryRepositoryTest {

    private lateinit var dao: FakeDiagnosticRecordDao
    private lateinit var repository: HistoryRepository

    @Before
    fun setUp() {
        dao = FakeDiagnosticRecordDao()
        repository = HistoryRepository(dao)
    }

    @Test
    fun `нова база не містить записів`() = runTest {
        assertEquals(0, repository.count())
        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun `успішний результат зберігається з усіма полями`() = runTest {
        repository.save(
            code = "P0301",
            problem = "Пропуски запалювання в першому циліндрі",
            severity = "medium",
            needsService = true,
            details = "Код: P0301\nПроблема: ...",
            createdAt = 1_000L,
        )

        val record = repository.observeAll().first().single()
        assertEquals("P0301", record.code)
        assertEquals("Код P0301", record.inputSummary)
        assertEquals("Пропуски запалювання в першому циліндрі", record.resultSummary)
        assertEquals("medium", record.severity)
        assertTrue(record.needsService)
        assertEquals(DiagnosticRecordEntity.STATUS_READY, record.status)
    }

    @Test
    fun `контекст автомобіля зберігається і потрапляє в опис запиту`() = runTest {
        repository.save(
            code = "P0301",
            problem = "Пропуски",
            severity = "medium",
            needsService = true,
            details = "деталі",
            vehicle = "Skoda Octavia 2014",
        )

        val record = repository.observeAll().first().single()
        assertEquals("Skoda Octavia 2014", record.vehicle)
        assertEquals("Код P0301, Skoda Octavia 2014", record.inputSummary)
    }

    @Test
    fun `без контексту автомобіля опис запиту містить лише код`() = runTest {
        repository.save("P0128", "Термостат", "low", false, "деталі")

        val record = repository.observeAll().first().single()
        assertNull(record.vehicle)
        assertEquals("Код P0128", record.inputSummary)
    }

    @Test
    fun `повторний запит того самого коду створює окремий запис`() = runTest {
        repository.save("P0301", "Пропуски", "medium", true, "перший", createdAt = 1_000L)
        repository.save("P0301", "Пропуски", "medium", true, "другий", createdAt = 2_000L)

        val records = repository.observeAll().first()
        assertEquals(2, records.size)
        assertTrue(records[0].id != records[1].id)
    }

    @Test
    fun `новіший запис стоїть першим`() = runTest {
        repository.save("P0128", "Термостат", "low", false, "r1", createdAt = 1_000L)
        repository.save("P0300", "Пропуски", "high", true, "r2", createdAt = 2_000L)

        val records = repository.observeAll().first()
        assertEquals("P0300", records[0].code)
        assertEquals("P0128", records[1].code)
    }

    @Test
    fun `запис читається за ідентифікатором`() = runTest {
        val id = repository.save("P0420", "Каталізатор", "medium", true, "деталі")

        val record = repository.findById(id)
        assertNotNull(record)
        assertEquals("P0420", record?.code)
        assertEquals("деталі", record?.resultDetails)
    }

    @Test
    fun `видалений запис більше не читається`() = runTest {
        val id = repository.save("P0455", "EVAP", "low", false, "деталі")

        repository.delete(id)

        assertNull(repository.findById(id))
        assertEquals(0, repository.count())
    }

    @Test
    fun `очищення видаляє всі записи`() = runTest {
        repository.save("P0301", "a", "medium", true, "r1")
        repository.save("P0420", "b", "medium", true, "r2")

        repository.clear()

        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun `довгий результат обрізається з позначкою`() = runTest {
        val long = "x".repeat(DiagnosticRecordEntity.MAX_DETAILS_LENGTH + 500)

        repository.save("P0301", "a", "medium", true, long)

        val record = repository.observeAll().first().single()
        assertEquals(DiagnosticRecordEntity.MAX_DETAILS_LENGTH, record.resultDetails.length)
        assertTrue(record.resultDetails.endsWith("[текст результату скорочено]"))
    }

    @Test
    fun `короткий результат не змінюється`() = runTest {
        val details = "Код: P0128\nПроблема: термостат"

        repository.save("P0128", "a", "low", false, details)

        assertEquals(details, repository.observeAll().first().single().resultDetails)
    }
}
