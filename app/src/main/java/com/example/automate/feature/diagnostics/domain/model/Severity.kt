package com.example.automate.feature.diagnostics.domain.model

/** Рівень серйозності несправності. */
enum class Severity {
    LOW,
    MEDIUM,
    HIGH,
    UNKNOWN;

    companion object {
        /** Перетворює значення з API; невідоме значення не ламає сценарій. */
        fun fromApi(raw: String?): Severity = when (raw?.lowercase()) {
            "low" -> LOW
            "medium" -> MEDIUM
            "high" -> HIGH
            else -> UNKNOWN
        }
    }
}
