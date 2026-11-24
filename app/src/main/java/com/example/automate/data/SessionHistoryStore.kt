package com.example.automate.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Один запис історії: що користувач запитав і що отримав у відповідь.
 *
 * Поля [code], [problem] і [severity] потрібні для короткого рядка у списку,
 * [fullResult] потрібне для повторного показу результату без нового запиту до backend.
 */
data class SessionRecord(
    val id: Long,
    val createdAt: Long,
    val code: String,
    val problem: String,
    val severity: String,
    val fullResult: String,
)

/**
 * Історія успішних запитів у межах одного запуску застосунку.
 *
 * Сховище тримає записи тільки в пам'яті процесу: після закриття застосунку
 * історія втрачається. Постійне збереження додається в лабораторній роботі 4.
 */
object SessionHistoryStore {

    private var nextId = 1L

    private val _records = MutableStateFlow<List<SessionRecord>>(emptyList())

    /** Записи у зворотному хронологічному порядку: новіший першим. */
    val records: StateFlow<List<SessionRecord>> = _records.asStateFlow()

    /**
     * Додає новий запис до історії. Кожен виклик створює окремий запис,
     * навіть якщо код помилки повторює попередній.
     */
    fun add(
        code: String,
        problem: String,
        severity: String,
        fullResult: String,
        createdAt: Long = System.currentTimeMillis(),
    ): SessionRecord {
        val record = SessionRecord(
            id = nextId++,
            createdAt = createdAt,
            code = code,
            problem = problem,
            severity = severity,
            fullResult = fullResult,
        )
        _records.value = listOf(record) + _records.value
        return record
    }

    fun clear() {
        _records.value = emptyList()
    }

    /** Скидання стану між тестами. */
    internal fun reset() {
        nextId = 1L
        _records.value = emptyList()
    }
}
