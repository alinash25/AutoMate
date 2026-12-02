package com.example.automate.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Розділи нижньої навігації.
 */
enum class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    DIAGNOSTICS("diagnostics", "Діагностика", Icons.Filled.Search),
    GARAGE("garage", "Гараж", Icons.Filled.DirectionsCar),
    MAINTENANCE("maintenance", "ТО", Icons.Filled.Build),
    EXPENSES("expenses", "Витрати", Icons.Filled.Payments),
}

/** Маршрути, які не входять до нижньої навігації (форми, деталі). */
object Routes {
    const val HISTORY = "history"
    const val RECORD_DETAIL = "history/{recordId}"
    const val VEHICLE_ADD = "garage/add"
    const val VEHICLE_EDIT = "garage/edit/{vehicleId}"
    const val MAINTENANCE_ADD = "maintenance/add"
    const val EXPENSE_ADD = "expenses/add"

    fun recordDetail(recordId: Long) = "history/$recordId"
    fun vehicleEdit(vehicleId: Long) = "garage/edit/$vehicleId"
}
