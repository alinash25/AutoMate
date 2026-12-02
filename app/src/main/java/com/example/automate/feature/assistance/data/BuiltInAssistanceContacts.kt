package com.example.automate.feature.assistance.data

import com.example.automate.feature.assistance.domain.model.AssistanceContact
import com.example.automate.feature.assistance.domain.model.AssistanceKind

/**
 * Вбудований перелік контактів допомоги.
 *
 * Тут свідомо немає комерційних автосервісів і приватних евакуаторів:
 * застосунок не має джерела таких даних, а вписати вигадані назви й телефони
 * означало б показати водієві номер, за яким ніхто не відповість. Тому
 * вбудовані лише офіційні загальнодержавні служби, а власні сервіси користувач
 * додає сам, і вони зберігаються в локальній базі (ADR-34,
 * `docs/known-limitations.md`).
 */
object BuiltInAssistanceContacts {

    val contacts: List<AssistanceContact> = listOf(
        AssistanceContact(
            id = "emergency-112",
            name = "Єдиний номер екстрених служб",
            kind = AssistanceKind.EMERGENCY,
            city = "Україна",
            phone = "112",
            description = "Один номер для всіх служб, працює без SIM-картки " +
                "та за нульового балансу.",
            isNationwide = true,
        ),
        AssistanceContact(
            id = "police-102",
            name = "Поліція",
            kind = AssistanceKind.EMERGENCY,
            city = "Україна",
            phone = "102",
            description = "ДТП з потерпілими, оформлення пригоди, протиправні дії " +
                "на дорозі.",
            isNationwide = true,
        ),
        AssistanceContact(
            id = "ambulance-103",
            name = "Екстрена медична допомога",
            kind = AssistanceKind.EMERGENCY,
            city = "Україна",
            phone = "103",
            description = "Потерпілі в ДТП, потреба в медичній допомозі.",
            isNationwide = true,
        ),
        AssistanceContact(
            id = "rescue-101",
            name = "Служба з надзвичайних ситуацій",
            kind = AssistanceKind.EMERGENCY,
            city = "Україна",
            phone = "101",
            description = "Загоряння автомобіля, деблокування потерпілих, " +
                "розлив пального.",
            isNationwide = true,
        ),
        AssistanceContact(
            id = "gas-104",
            name = "Аварійна газова служба",
            kind = AssistanceKind.EMERGENCY,
            city = "Україна",
            phone = "104",
            description = "Запах газу або пошкодження газобалонного обладнання " +
                "автомобіля.",
            isNationwide = true,
        ),
    )
}
