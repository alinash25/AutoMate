package com.example.automate.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.automate.feature.assistance.presentation.AssistanceViewModel
import com.example.automate.feature.diagnostics.presentation.DiagnosticsViewModel
import com.example.automate.feature.expenses.presentation.ExpensesViewModel
import com.example.automate.feature.garage.presentation.GarageViewModel
import com.example.automate.feature.maintenance.presentation.MaintenanceViewModel
import com.example.automate.ui.HistoryViewModel

/**
 * Фабрики ViewModel: залежності приходять з [AppContainer] і передаються
 * у конструктор. ViewModel не звертається до контейнера самостійно.
 */
fun diagnosticsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            DiagnosticsViewModel(
                analyzeObdCode = container.analyzeObdCodeUseCase,
                activeVehicle = container.activeVehicle,
            )
        }
    }

fun historyViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { HistoryViewModel(container.historyRepository) }
    }

fun garageViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            GarageViewModel(
                repository = container.vehicleRepository,
                activeVehicleStore = container.activeVehicleStore,
            )
        }
    }

fun maintenanceViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            MaintenanceViewModel(
                repository = container.maintenanceRepository,
                vehicleRepository = container.vehicleRepository,
                activeVehicleStore = container.activeVehicleStore,
                computeReminders = container.computeServiceReminders,
            )
        }
    }

fun expensesViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            ExpensesViewModel(
                repository = container.expenseRepository,
                vehicleRepository = container.vehicleRepository,
                activeVehicleStore = container.activeVehicleStore,
                summarize = container.summarizeExpenses,
                calculateFuel = container.calculateFuelConsumption,
            )
        }
    }

fun assistanceViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { AssistanceViewModel(container.assistanceRepository) }
    }
