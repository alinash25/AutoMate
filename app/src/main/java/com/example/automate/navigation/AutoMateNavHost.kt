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
import com.example.automate.ui.HistoryScreen
import com.example.automate.ui.HistoryViewModel
import com.example.automate.ui.RecordDetailScreen

object Routes {
    const val DIAGNOSTICS = "diagnostics"
    const val HISTORY = "history"
    const val RECORD_DETAIL = "history/{recordId}"

    fun recordDetail(recordId: Long) = "history/$recordId"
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
                onOpenHistory = { navController.navigate(Routes.HISTORY) }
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
