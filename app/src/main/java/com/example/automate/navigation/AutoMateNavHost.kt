package com.example.automate.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.automate.AutoMateApplication
import com.example.automate.ui.DiagnosticsScreen
import com.example.automate.ui.DiagnosticsViewModel
import com.example.automate.ui.GarageScreen
import com.example.automate.ui.GarageViewModel
import com.example.automate.ui.MaintenanceScreen
import com.example.automate.ui.MaintenanceViewModel
import com.example.automate.ui.VehicleFormScreen
import com.example.automate.ui.HistoryScreen
import com.example.automate.ui.HistoryViewModel
import com.example.automate.ui.RecordDetailScreen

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
fun AutoMateNavHost(application: AutoMateApplication) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.DIAGNOSTICS) {

        composable(Routes.DIAGNOSTICS) {
            val viewModel: DiagnosticsViewModel = viewModel(
                factory = DiagnosticsViewModel.factory(application)
            )
            DiagnosticsScreen(
                viewModel = viewModel,
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenGarage = { navController.navigate(Routes.GARAGE) },
                onOpenMaintenance = { navController.navigate(Routes.MAINTENANCE) },
            )
        }

        composable(Routes.GARAGE) {
            val viewModel: GarageViewModel = viewModel(factory = GarageViewModel.factory(application))
            GarageScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onAddVehicle = { navController.navigate(Routes.VEHICLE_NEW) },
                onEditVehicle = { id -> navController.navigate(Routes.vehicleEdit(id)) },
            )
        }

        composable(Routes.VEHICLE_NEW) {
            val viewModel: GarageViewModel = viewModel(factory = GarageViewModel.factory(application))
            VehicleFormScreen(vehicleId = null, viewModel = viewModel, onDone = { navController.popBackStack() })
        }

        composable(
            route = Routes.VEHICLE_EDIT,
            arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
        ) { entry ->
            val viewModel: GarageViewModel = viewModel(factory = GarageViewModel.factory(application))
            VehicleFormScreen(
                vehicleId = entry.arguments?.getLong("vehicleId"),
                viewModel = viewModel,
                onDone = { navController.popBackStack() },
            )
        }

        composable(Routes.MAINTENANCE) {
            val viewModel: MaintenanceViewModel = viewModel(factory = MaintenanceViewModel.factory(application))
            MaintenanceScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenGarage = { navController.navigate(Routes.GARAGE) },
            )
        }

        composable(Routes.HISTORY) {
            val viewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.factory(application)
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
            val viewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.factory(application)
            )
            RecordDetailScreen(
                recordId = recordId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
