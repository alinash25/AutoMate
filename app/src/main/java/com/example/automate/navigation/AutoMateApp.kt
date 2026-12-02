package com.example.automate.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.automate.di.AppContainer
import com.example.automate.di.assistanceViewModelFactory
import com.example.automate.di.diagnosticsViewModelFactory
import com.example.automate.di.expensesViewModelFactory
import com.example.automate.di.garageViewModelFactory
import com.example.automate.di.historyViewModelFactory
import com.example.automate.di.maintenanceViewModelFactory
import com.example.automate.feature.assistance.presentation.AssistanceFormScreen
import com.example.automate.feature.assistance.presentation.AssistanceScreen
import com.example.automate.feature.assistance.presentation.AssistanceViewModel
import com.example.automate.feature.diagnostics.presentation.DiagnosticsScreen
import com.example.automate.feature.diagnostics.presentation.DiagnosticsViewModel
import com.example.automate.feature.expenses.presentation.ExpenseFormScreen
import com.example.automate.feature.expenses.presentation.ExpensesScreen
import com.example.automate.feature.expenses.presentation.ExpensesViewModel
import com.example.automate.feature.garage.presentation.GarageScreen
import com.example.automate.feature.garage.presentation.GarageViewModel
import com.example.automate.feature.garage.presentation.VehicleFormScreen
import com.example.automate.feature.maintenance.presentation.MaintenanceFormScreen
import com.example.automate.feature.maintenance.presentation.MaintenanceScreen
import com.example.automate.feature.maintenance.presentation.MaintenanceViewModel
import com.example.automate.ui.HistoryScreen
import com.example.automate.ui.HistoryViewModel
import com.example.automate.ui.RecordDetailScreen

/**
 * Головний каркас застосунку з нижньою навігацією.
 *
 * Нижня панель показується лише на пʼяти кореневих розділах. На екранах форм і
 * деталей вона ховається, щоб не плутати користувача «вкладками» під час
 * заповнення даних.
 */
@Composable
fun AutoMateApp(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = BottomDestination.entries.any { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val destination = backStackEntry?.destination
                    BottomDestination.entries.forEach { item ->
                        val selected =
                            destination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    // Кожна вкладка тримає один екземпляр у стеку, а
                                    // стан зберігається між перемиканнями.
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = BottomDestination.DIAGNOSTICS.route,
            // Відступи вже враховано тут, тому вкладені Scaffold їх не додають вдруге.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(BottomDestination.DIAGNOSTICS.route) {
                val viewModel: DiagnosticsViewModel =
                    viewModel(factory = diagnosticsViewModelFactory(container))
                DiagnosticsScreen(
                    viewModel = viewModel,
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onOpenGarage = { navController.navigate(BottomDestination.GARAGE.route) },
                )
            }

            // --- Гараж ---
            composable(BottomDestination.GARAGE.route) { entry ->
                val viewModel = garageViewModel(entry, container, navController)
                GarageScreen(
                    viewModel = viewModel,
                    onAddVehicle = { navController.navigate(Routes.VEHICLE_ADD) },
                    onEditVehicle = { id -> navController.navigate(Routes.vehicleEdit(id)) },
                )
            }
            composable(Routes.VEHICLE_ADD) {
                val viewModel = garageGraphViewModel(container, navController)
                VehicleFormScreen(
                    viewModel = viewModel,
                    vehicleId = null,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.VEHICLE_EDIT,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType }),
            ) { entry ->
                val vehicleId = entry.arguments?.getLong("vehicleId") ?: 0L
                val viewModel = garageGraphViewModel(container, navController)
                VehicleFormScreen(
                    viewModel = viewModel,
                    vehicleId = vehicleId,
                    onDone = { navController.popBackStack() },
                )
            }

            // --- Обслуговування ---
            composable(BottomDestination.MAINTENANCE.route) { entry ->
                val viewModel = maintenanceViewModel(entry, container, navController)
                MaintenanceScreen(
                    viewModel = viewModel,
                    onAddRecord = { navController.navigate(Routes.MAINTENANCE_ADD) },
                    onOpenGarage = { navController.navigate(BottomDestination.GARAGE.route) },
                )
            }
            composable(Routes.MAINTENANCE_ADD) {
                val viewModel = maintenanceGraphViewModel(container, navController)
                MaintenanceFormScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                )
            }

            // --- Витрати ---
            composable(BottomDestination.EXPENSES.route) { entry ->
                val viewModel = expensesViewModel(entry, container, navController)
                ExpensesScreen(
                    viewModel = viewModel,
                    onAddExpense = { navController.navigate(Routes.EXPENSE_ADD) },
                    onOpenGarage = { navController.navigate(BottomDestination.GARAGE.route) },
                )
            }
            composable(Routes.EXPENSE_ADD) {
                val viewModel = expensesGraphViewModel(container, navController)
                ExpenseFormScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                )
            }

            // --- Допомога ---
            composable(BottomDestination.ASSISTANCE.route) { entry ->
                val viewModel = assistanceViewModel(entry, container, navController)
                AssistanceScreen(
                    viewModel = viewModel,
                    onAddContact = { navController.navigate(Routes.ASSISTANCE_ADD) },
                )
            }
            composable(Routes.ASSISTANCE_ADD) {
                val viewModel = assistanceGraphViewModel(container, navController)
                AssistanceFormScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                )
            }

            // --- Історія діагностик (поверх вкладки діагностики) ---
            composable(Routes.HISTORY) {
                val viewModel: HistoryViewModel =
                    viewModel(factory = historyViewModelFactory(container))
                HistoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenRecord = { id -> navController.navigate(Routes.recordDetail(id)) },
                )
            }
            composable(
                route = Routes.RECORD_DETAIL,
                arguments = listOf(navArgument("recordId") { type = NavType.LongType }),
            ) { entry ->
                val recordId = entry.arguments?.getLong("recordId") ?: 0L
                val historyEntry = remember(entry) {
                    navController.getBackStackEntry(Routes.HISTORY)
                }
                val viewModel: HistoryViewModel = viewModel(
                    viewModelStoreOwner = historyEntry,
                    factory = historyViewModelFactory(container),
                )
                RecordDetailScreen(
                    recordId = recordId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

/*
 * Форма і список кожної фічі мають спільний ViewModel, тому його створюють один
 * раз на кореневому екрані вкладки, а форма дістає той самий екземпляр через
 * backstack entry цього екрана. Так стан форми (`form`) бачать обидва екрани і
 * він переживає поворот пристрою.
 */

@Composable
private fun garageViewModel(
    entry: androidx.navigation.NavBackStackEntry,
    container: AppContainer,
    navController: androidx.navigation.NavController,
): GarageViewModel = viewModel(factory = garageViewModelFactory(container))

@Composable
private fun garageGraphViewModel(
    container: AppContainer,
    navController: androidx.navigation.NavController,
): GarageViewModel {
    val owner = remember { navController.getBackStackEntry(BottomDestination.GARAGE.route) }
    return viewModel(viewModelStoreOwner = owner, factory = garageViewModelFactory(container))
}

@Composable
private fun maintenanceViewModel(
    entry: androidx.navigation.NavBackStackEntry,
    container: AppContainer,
    navController: androidx.navigation.NavController,
): MaintenanceViewModel = viewModel(factory = maintenanceViewModelFactory(container))

@Composable
private fun maintenanceGraphViewModel(
    container: AppContainer,
    navController: androidx.navigation.NavController,
): MaintenanceViewModel {
    val owner = remember { navController.getBackStackEntry(BottomDestination.MAINTENANCE.route) }
    return viewModel(viewModelStoreOwner = owner, factory = maintenanceViewModelFactory(container))
}

@Composable
private fun expensesViewModel(
    entry: androidx.navigation.NavBackStackEntry,
    container: AppContainer,
    navController: androidx.navigation.NavController,
): ExpensesViewModel = viewModel(factory = expensesViewModelFactory(container))

@Composable
private fun expensesGraphViewModel(
    container: AppContainer,
    navController: androidx.navigation.NavController,
): ExpensesViewModel {
    val owner = remember { navController.getBackStackEntry(BottomDestination.EXPENSES.route) }
    return viewModel(viewModelStoreOwner = owner, factory = expensesViewModelFactory(container))
}

@Composable
private fun assistanceViewModel(
    entry: androidx.navigation.NavBackStackEntry,
    container: AppContainer,
    navController: androidx.navigation.NavController,
): AssistanceViewModel = viewModel(factory = assistanceViewModelFactory(container))

@Composable
private fun assistanceGraphViewModel(
    container: AppContainer,
    navController: androidx.navigation.NavController,
): AssistanceViewModel {
    val owner = remember { navController.getBackStackEntry(BottomDestination.ASSISTANCE.route) }
    return viewModel(viewModelStoreOwner = owner, factory = assistanceViewModelFactory(container))
}
