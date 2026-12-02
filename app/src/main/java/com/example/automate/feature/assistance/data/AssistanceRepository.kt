package com.example.automate.feature.assistance.data

import com.example.automate.data.local.AssistanceContactDao
import com.example.automate.data.local.AssistanceContactEntity
import com.example.automate.feature.assistance.domain.model.AssistanceContact
import com.example.automate.feature.assistance.domain.model.AssistanceKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Контакти допомоги: вбудовані екстрені служби плюс сервіси користувача.
 *
 * Обидва джерела зливаються в один потік, бо екран має показати єдиний список.
 * Вбудовані записи завжди йдуть першими: під час поломки водій шукає 112, а не
 * прокручує власні закладки.
 */
class AssistanceRepository(
    private val dao: AssistanceContactDao,
) {

    fun observeContacts(): Flow<List<AssistanceContact>> =
        dao.observeAll().map { custom ->
            BuiltInAssistanceContacts.contacts + custom.map { it.toDomain() }
        }

    suspend fun add(
        name: String,
        kind: AssistanceKind,
        city: String?,
        phone: String,
        note: String?,
        createdAt: Long,
    ): Long = dao.insert(
        AssistanceContactEntity(
            name = name.trim(),
            kind = kind.name,
            city = city?.trim()?.takeIf { it.isNotEmpty() },
            phone = normalizePhone(phone),
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = createdAt,
        )
    )

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Чи є запис власним, тобто чи його можна видалити. */
    fun isCustom(contact: AssistanceContact): Boolean = contact.id.startsWith(CUSTOM_PREFIX)

    companion object {
        const val CUSTOM_PREFIX = "custom-"

        /**
         * Прибирає пробіли й дефіси з номера.
         *
         * `Intent.ACTION_DIAL` приймає і форматований рядок, але набірник на
         * частині пристроїв обриває номер на першому пробілі, тому номер
         * зберігається без розділювачів.
         */
        fun normalizePhone(raw: String): String =
            raw.filter { it.isDigit() || it == '+' }
    }
}

private fun AssistanceContactEntity.toDomain(): AssistanceContact = AssistanceContact(
    id = "${AssistanceRepository.CUSTOM_PREFIX}$id",
    name = name,
    kind = AssistanceKind.fromStorage(kind),
    city = city ?: "",
    phone = phone,
    description = note ?: "",
    isNationwide = false,
)
