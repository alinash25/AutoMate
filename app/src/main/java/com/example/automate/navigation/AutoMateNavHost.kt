package com.example.automate.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.automate.di.AppContainer
import com.example.automate.di.diagnosticsViewModelFactory
import com.example.automate.di.garageViewModelFactory
import com.example.automate.di.historyViewModelFactory
import com.example.automate.di.maintenanceViewModelFactory
import com.example.automate.feature.garage.presentation.GarageScreen
import com.example.automate.feature.garage.presentation.GarageViewModel
import com.example.automate.feature.garage.presentation.VehicleFormScreen
import com.example.automate.feature.maintenance.presentation.MaintenanceScreen
import com.example.automate.feature.maintenance.presentation.MaintenanceViewModel
import com.example.automate.feature.diagnostics.presentation.DiagnosticsScreen
import com.example.automate.feature.diagnostics.presentation.DiagnosticsViewModel
import com.example.automate.ui.HistoryScreen
import com.example.automate.ui.HistoryViewModel
import com.example.automate.ui.RecordDetailScreen

/** Розділи нижньої навігації. Нові розділи додаються в наступних лабораторних. */
enum class BottomDestination(val route: String, val label: String, val icon: ImageVector) {
    DIAGNOSTICS(Routes.DIAGNOSTICS, "Діагностика", Icons.Filled.Search),
    GARAGE(Routes.GARAGE, "Гараж", Icons.Filled.DirectionsCar),
    MAINTENANCE(Routes.MAINTENANCE, "ТО", Icons.Filled.Build),
}

object Routes {
    const val DIAGNOSTICS = "diagnostics"
    const val HISTORY = "history"
    const val RECORD_DETAIL = "history/{recordId}"
    const val GARAGE = "garage"
    const val VEHICLE_NEW = "garage/new"
    const val VEHICLE_EDIT = "garage/{vehicleId}/edit"
    const val MAINTENANCE = "maintenance"

    fun recordDetail(recordId: Long) = "history/$recordId"
    fun vehicleEdit(vehicleId: Long) = "garage/$vehicleId/edit"
}

@Composable
fun AutoMateNavHost(container: AppContainer) {
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    /** Перемикання вкладок без накопичення екранів у стеку. */
    fun openTab(route: String) = navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (BottomDestination.entries.any { it.route == currentRoute }) {
                NavigationBar {
                    BottomDestination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = item.route == currentRoute,
                            onClick = { openTab(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
    NavHost(
        navController = navController,
        startDestination = Routes.DIAGNOSTICS,
        modifier = Modifier.padding(padding).consumeWindowInsets(padding),
    ) {

        composable(Routes.DIAGNOSTICS) {
            val viewModel: DiagnosticsViewModel = viewModel(
                factory = diagnosticsViewModelFactory(container)
            )
            DiagnosticsScreen(
                viewModel = viewModel,
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenGarage = { openTab(Routes.GARAGE) },
            )
        }

        composable(Routes.GARAGE) {
            val viewModel: GarageViewModel = viewModel(factory = garageViewModelFactory(container))
            GarageScreen(
                viewModel = viewModel,
                onAddVehicle = { navController.navigate(Routes.VEHICLE_NEW) },
                onEditVehicle = { id -> navController.navigate(Routes.vehicleEdit(id)) },
            )
        }

        composable(Routes.VEHICLE_NEW) {
            val viewModel: GarageViewModel = viewModel(factory = garageViewModelFactory(container))
            VehicleFormScreen(vehicleId = null, viewModel = viewModel, onDone = { navController.popBackStack() })
        }

        composable(
            route = Routes.VEHICLE_EDIT,
            arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
        ) { entry ->
            val viewModel: GarageViewModel = viewModel(factory = garageViewModelFactory(container))
            VehicleFormScreen(
                vehicleId = entry.arguments?.getLong("vehicleId"),
                viewModel = viewModel,
                onDone = { navController.popBackStack() },
            )
        }

        composable(Routes.MAINTENANCE) {
            val viewModel: MaintenanceViewModel = viewModel(factory = maintenanceViewModelFactory(container))
            MaintenanceScreen(
                viewModel = viewModel,
                onOpenGarage = { openTab(Routes.GARAGE) },
            )
        }

        composable(Routes.HISTORY) {
            val viewModel: HistoryViewModel = viewModel(
                factory = historyViewModelFactory(container)
            )
            HistoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenRecord = { id -> navController.navigate(Routes.recordDetail(id)) }
            )
        }

        composable(
            route = Routes.RECORD_DETAIL,
            arguments = listOf(navArgument("recordId") { type = NavType.LongType })
        ) { entry ->
            val recordId = entry.arguments?.getLong("recordId") ?: 0L

            // ViewModel розділяється з екраном історії: запис не читається
            // повторно і список не підписується двічі.
            val historyEntry = remember(entry) {
                navController.getBackStackEntry(Routes.HISTORY)
            }
            val viewModel: HistoryViewModel = viewModel(
                viewModelStoreOwner = historyEntry,
                factory = historyViewModelFactory(container)
            )

            RecordDetailScreen(
                recordId = recordId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
    }
}
