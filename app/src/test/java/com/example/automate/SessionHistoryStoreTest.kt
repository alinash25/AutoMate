package com.example.automate

import com.example.automate.data.SessionHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Тести історії запитів у межах сесії (нова функція лабораторної роботи 3).
 */
class SessionHistoryStoreTest {

    @Before
    fun setUp() {
        SessionHistoryStore.reset()
    }

    @Test
    fun `нова історія порожня`() {
        assertTrue(SessionHistoryStore.records.value.isEmpty())
    }

    @Test
    fun `запис додається до історії`() {
        SessionHistoryStore.add(
            code = "P0301",
            problem = "Пропуски запалювання",
            severity = "medium",
            fullResult = "Код: P0301"
        )

        val records = SessionHistoryStore.records.value
        assertEquals(1, records.size)
        assertEquals("P0301", records.first().code)
    }

    @Test
    fun `повторний запит створює окремий запис, а не замінює попередній`() {
        SessionHistoryStore.add("P0301", "Пропуски", "medium", "перший результат")
        SessionHistoryStore.add("P0301", "Пропуски", "medium", "другий результат")

        val records = SessionHistoryStore.records.value
        assertEquals(2, records.size)
        assertEquals("другий результат", records[0].fullResult)
        assertEquals("перший результат", records[1].fullResult)
    }

    @Test
    fun `новіший запис стоїть першим у списку`() {
        SessionHistoryStore.add("P0128", "Термостат", "low", "r1", createdAt = 1_000L)
        SessionHistoryStore.add("P0300", "Пропуски", "high", "r2", createdAt = 2_000L)

        val records = SessionHistoryStore.records.value
        assertEquals("P0300", records[0].code)
        assertEquals("P0128", records[1].code)
    }

    @Test
    fun `кожен запис отримує власний ідентифікатор`() {
        val first = SessionHistoryStore.add("P0301", "a", "medium", "r1")
        val second = SessionHistoryStore.add("P0420", "b", "medium", "r2")

        assertTrue(first.id != second.id)
    }

    @Test
    fun `очищення видаляє всі записи`() {
        SessionHistoryStore.add("P0301", "a", "medium", "r1")
        SessionHistoryStore.add("P0420", "b", "medium", "r2")

        SessionHistoryStore.clear()

        assertTrue(SessionHistoryStore.records.value.isEmpty())
    }
}
