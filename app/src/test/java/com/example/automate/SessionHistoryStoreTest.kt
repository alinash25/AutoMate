package com.example.automate

import com.example.automate.data.SessionHistoryStore
import com.example.automate.network.AnalyzeResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Тести історії запитів у межах сесії (нова функція лабораторної роботи 3).
 */
class SessionHistoryStoreTest {

    private fun response(code: String, problem: String = "Проблема", severity: String = "medium") =
        AnalyzeResponse(
            code = code,
            problem = problem,
            possible_causes = listOf("причина"),
            severity = severity,
            recommendations = listOf("рекомендація"),
            needs_service = true,
        )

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
        SessionHistoryStore.add(response("P0301", "Пропуски запалювання"))

        val records = SessionHistoryStore.records.value
        assertEquals(1, records.size)
        assertEquals("P0301", records.first().code)
        assertEquals("Пропуски запалювання", records.first().problem)
    }

    @Test
    fun `повторний запит створює окремий запис, а не замінює попередній`() {
        SessionHistoryStore.add(response("P0301", "перший"))
        SessionHistoryStore.add(response("P0301", "другий"))

        val records = SessionHistoryStore.records.value
        assertEquals(2, records.size)
        assertEquals("другий", records[0].problem)
        assertEquals("перший", records[1].problem)
    }

    @Test
    fun `новіший запис стоїть першим у списку`() {
        SessionHistoryStore.add(response("P0128"), createdAt = 1_000L)
        SessionHistoryStore.add(response("P0300"), createdAt = 2_000L)

        val records = SessionHistoryStore.records.value
        assertEquals("P0300", records[0].code)
        assertEquals("P0128", records[1].code)
    }

    @Test
    fun `запис зберігає повний результат для повторного показу`() {
        SessionHistoryStore.add(response("P0420", "Нейтралізатор"))

        val restored = SessionHistoryStore.records.value.first().result
        assertEquals("P0420", restored.code)
        assertEquals(listOf("рекомендація"), restored.recommendations)
        assertTrue(restored.needs_service)
    }

    @Test
    fun `кожен запис отримує власний ідентифікатор`() {
        val first = SessionHistoryStore.add(response("P0301"))
        val second = SessionHistoryStore.add(response("P0420"))

        assertTrue(first.id != second.id)
    }

    @Test
    fun `очищення видаляє всі записи`() {
        SessionHistoryStore.add(response("P0301"))
        SessionHistoryStore.add(response("P0420"))

        SessionHistoryStore.clear()

        assertTrue(SessionHistoryStore.records.value.isEmpty())
    }
}
