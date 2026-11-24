package com.example.automate.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Один запис історії діагностики у локальній базі.
 *
 * Зберігається лише **готовий** результат: запис створюється після успішної
 * відповіді backend. Помилки мережі та відхилені запити в базу не потрапляють.
 *
 * Поля [inputSummary] і [resultSummary] призначені для списку, а [resultDetails]
 * для екрана деталей. Такий поділ дозволяє показати список без читання довгих
 * текстів.
 */
@Entity(tableName = "diagnostic_records")
data class DiagnosticRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Час отримання результату, epoch millis. */
    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    /** Нормалізований код OBD-II, наприклад P0301. */
    val code: String,

    /** Короткий безпечний опис запиту для списку. */
    @ColumnInfo(name = "input_summary")
    val inputSummary: String,

    /** Короткий опис результату для списку. */
    @ColumnInfo(name = "result_summary")
    val resultSummary: String,

    /** Повний текст результату для екрана деталей. */
    @ColumnInfo(name = "result_details")
    val resultDetails: String,

    val severity: String,

    @ColumnInfo(name = "needs_service")
    val needsService: Boolean,

    /**
     * Марка, модель і рік автомобіля у вигляді одного рядка, або null,
     * якщо користувач їх не вказував. Колонка додана у версії схеми 2.
     */
    val vehicle: String? = null,

    /** Стан обробки. У базовому рівні завжди [STATUS_READY]. */
    val status: String = STATUS_READY,
) {
    companion object {
        const val STATUS_READY = "готово"

        /**
         * Максимальна довжина тексту деталей. Довші результати обрізаються,
         * щоб база не розросталася через одну відповідь.
         */
        const val MAX_DETAILS_LENGTH = 4000
    }
}
