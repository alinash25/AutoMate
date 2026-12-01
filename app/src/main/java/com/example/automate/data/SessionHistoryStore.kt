package com.example.automate.data

import com.example.automate.network.AnalyzeResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Один запис історії: повний результат успішного аналізу разом з часом створення.
 *
 * Зберігаємо всю відповідь backend, а не лише короткий рядок, щоб при поверненні до
 * запису з історії показати той самий структурований розбір без нового запиту до мережі.
 */
data class SessionRecord(
    val id: Long,
    val createdAt: Long,
    val result: AnalyzeResponse,
) {
    val code: String get() = result.code
    val problem: String get() = result.problem
    val severity: String get() = result.severity
}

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
        result: AnalyzeResponse,
        createdAt: Long = System.currentTimeMillis(),
    ): SessionRecord {
        val record = SessionRecord(id = nextId++, createdAt = createdAt, result = result)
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
