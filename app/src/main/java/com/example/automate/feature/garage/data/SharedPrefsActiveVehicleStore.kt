package com.example.automate.feature.garage.data

import com.example.automate.feature.garage.domain.repository.ActiveVehicleStore
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Запамʼятовує, яке авто вибране зараз.
 *
 * Вибір живе у `SharedPreferences`, а не в таблиці Room: це одне число, яке
 * описує стан інтерфейсу, а не дані користувача. Тримати для нього окрему
 * таблицю з одним рядком означало б міграцію схеми за кожної зміни формату.
 *
 * `DataStore` тут не використано свідомо: він додав би зовнішню залежність
 * заради одного `Long`, тоді як `SharedPreferences` з обгорткою над
 * `StateFlow` дає ту саму реактивність (ADR-K1).
 */
class SharedPrefsActiveVehicleStore(context: Context) : ActiveVehicleStore {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeVehicleId = MutableStateFlow(readStoredId())

    /** Ідентифікатор вибраного авто або null, якщо гараж порожній. */
    override val activeVehicleId: StateFlow<Long?> = _activeVehicleId.asStateFlow()

    override fun setActive(vehicleId: Long?) {
        if (vehicleId == null) {
            prefs.edit().remove(KEY_ACTIVE_VEHICLE).apply()
        } else {
            prefs.edit().putLong(KEY_ACTIVE_VEHICLE, vehicleId).apply()
        }
        _activeVehicleId.value = vehicleId
    }

    /**
     * Знімає вибір, якщо вибране авто видалили.
     *
     * Інакше екрани лишились би з посиланням на неіснуючий рядок і показували б
     * порожні дані без жодного пояснення.
     */
    override fun clearIfMatches(vehicleId: Long) {
        if (_activeVehicleId.value == vehicleId) setActive(null)
    }

    private fun readStoredId(): Long? =
        prefs.getLong(KEY_ACTIVE_VEHICLE, NO_VEHICLE).takeIf { it != NO_VEHICLE }

    private companion object {
        const val PREFS_NAME = "automate_garage"
        const val KEY_ACTIVE_VEHICLE = "active_vehicle_id"
        const val NO_VEHICLE = -1L
    }
}
