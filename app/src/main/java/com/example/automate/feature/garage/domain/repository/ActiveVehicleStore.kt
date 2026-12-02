package com.example.automate.feature.garage.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** Де зберігається вибір активного авто (SharedPreferences у застосунку). */
interface ActiveVehicleStore {
    val activeVehicleId: StateFlow<Long?>
    fun setActive(vehicleId: Long?)
    fun clearIfMatches(vehicleId: Long)
}
