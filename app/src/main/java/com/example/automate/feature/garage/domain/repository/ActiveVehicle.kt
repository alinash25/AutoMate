package com.example.automate.feature.garage.domain.repository

import com.example.automate.feature.garage.domain.model.Vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Активне авто: оновлюється і при перемиканні, і при зміні даних авто. */
@OptIn(ExperimentalCoroutinesApi::class)
fun observeActiveVehicle(
    repository: VehicleRepository,
    store: ActiveVehicleStore,
): Flow<Vehicle?> = store.activeVehicleId.flatMapLatest { id ->
    if (id == null) flowOf(null) else repository.observeVehicle(id)
}
