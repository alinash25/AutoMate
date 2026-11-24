package com.example.automate.data

import com.example.automate.data.local.DiagnosticRecordDao
import com.example.automate.data.local.DiagnosticRecordEntity
import kotlinx.coroutines.flow.Flow

/**
 * Шар між локальним сховищем і ViewModel.
 *
 * UI і ViewModel не звертаються до DAO напряму: заміна сховища має залишатися
 * локальною зміною всередині цього класу.
 */
class HistoryRepository(private val dao: DiagnosticRecordDao) {

    fun observeAll(): Flow<List<DiagnosticRecordEntity>> = dao.observeAll()

    suspend fun findById(id: Long): DiagnosticRecordEntity? = dao.findById(id)

    /**
     * Зберігає готовий результат діагностики.
     *
     * Викликається лише з гілки успішної відповіді backend. Довгий текст
     * деталей обрізається до [DiagnosticRecordEntity.MAX_DETAILS_LENGTH]
     * з позначкою про скорочення.
     */
    suspend fun save(
        code: String,
        problem: String,
        severity: String,
        needsService: Boolean,
        details: String,
        vehicle: String? = null,
        createdAt: Long = System.currentTimeMillis(),
    ): Long {
        val record = DiagnosticRecordEntity(
            createdAt = createdAt,
            code = code,
            inputSummary = buildInputSummary(code, vehicle),
            resultSummary = problem,
            resultDetails = truncateDetails(details),
            severity = severity,
            needsService = needsService,
            vehicle = vehicle,
        )
        return dao.insert(record)
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.deleteAll()

    suspend fun count(): Int = dao.count()

    companion object {
        private const val TRUNCATION_NOTE = "\n\n[текст результату скорочено]"

        /** Короткий опис запиту для списку: код і, за наявності, автомобіль. */
        fun buildInputSummary(code: String, vehicle: String?): String =
            if (vehicle.isNullOrBlank()) "Код $code" else "Код $code, $vehicle"

        fun truncateDetails(details: String): String {
            val limit = DiagnosticRecordEntity.MAX_DETAILS_LENGTH
            return if (details.length <= limit) {
                details
            } else {
                details.take(limit - TRUNCATION_NOTE.length) + TRUNCATION_NOTE
            }
        }
    }
}
