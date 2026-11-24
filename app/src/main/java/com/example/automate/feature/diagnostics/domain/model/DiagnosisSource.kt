package com.example.automate.feature.diagnostics.domain.model

/**
 * Звідки взявся розбір.
 *
 * Показується користувачу замість числового «рівня впевненості», бо джерело
 * це перевірюваний факт, а self-reported confidence від генеративної моделі
 * нічого не гарантує.
 */
enum class DiagnosisSource {
    /** Довідник описаних несправностей на backend. */
    KNOWLEDGE_BASE,

    /** Евристичний розбір структури самого коду. */
    CODE_STRUCTURE,

    /** Зовнішня генеративна модель. */
    AI_MODEL,

    /** Тестове джерело (mock / fake). */
    MOCK,

    /** Backend повернув невідоме значення. */
    UNKNOWN;

    companion object {
        fun fromApi(raw: String?): DiagnosisSource = when (raw?.lowercase()) {
            "knowledge_base" -> KNOWLEDGE_BASE
            "code_structure" -> CODE_STRUCTURE
            "ai_model" -> AI_MODEL
            "mock" -> MOCK
            else -> UNKNOWN
        }
    }
}
