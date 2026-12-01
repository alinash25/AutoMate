package com.example.automate.di

import android.content.Context
import com.example.automate.data.HistoryRepository
import com.example.automate.data.local.AutoMateDatabase
import com.example.automate.feature.diagnostics.data.history.RoomDiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.data.remote.RetrofitFactory
import com.example.automate.feature.diagnostics.data.repository.FakeDiagnosticsRepository
import com.example.automate.feature.diagnostics.data.repository.RemoteDiagnosticsRepository
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticHistoryWriter
import com.example.automate.feature.diagnostics.domain.repository.DiagnosticsRepository
import com.example.automate.feature.diagnostics.domain.usecase.AnalyzeObdCodeUseCase
import com.example.automate.feature.garage.data.RoomGarageRepository
import com.example.automate.feature.garage.data.SharedPrefsActiveVehicleStore
import com.example.automate.feature.garage.domain.repository.GarageRepository
import com.example.automate.feature.maintenance.data.RoomMaintenanceRepository
import com.example.automate.feature.maintenance.domain.repository.MaintenanceRepository

/**
 * Composition root застосунку.
 *
 * Єдине місце, де створюються конкретні реалізації. Щоб перевести застосунок
 * на [FakeDiagnosticsRepository] і працювати без backend, достатньо змінити
 * [USE_FAKE_DIAGNOSTICS]; жоден екран, ViewModel чи use case при цьому
 * не змінюється.
 */
class AppContainer(private val context: Context) {

    private val database: AutoMateDatabase by lazy { AutoMateDatabase.build(context) }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.diagnosticRecordDao())
    }

    private val diagnosticsRepository: DiagnosticsRepository by lazy {
        if (USE_FAKE_DIAGNOSTICS) {
            FakeDiagnosticsRepository()
        } else {
            RemoteDiagnosticsRepository(RetrofitFactory.createApi(BASE_URL))
        }
    }

    private val historyWriter: DiagnosticHistoryWriter by lazy {
        RoomDiagnosticHistoryWriter(historyRepository)
    }

    val analyzeObdCodeUseCase: AnalyzeObdCodeUseCase by lazy {
        AnalyzeObdCodeUseCase(
            repository = diagnosticsRepository,
            historyWriter = historyWriter,
        )
    }

    // --- Гараж і журнал ТО: екрани бачать лише інтерфейси ---

    val garageRepository: GarageRepository by lazy {
        RoomGarageRepository(database.vehicleDao(), SharedPrefsActiveVehicleStore(context))
    }

    val maintenanceRepository: MaintenanceRepository by lazy {
        RoomMaintenanceRepository(database.maintenanceRecordDao())
    }

    companion object {
        /**
         * Адреса backend. `10.0.2.2` це localhost хост-машини з емулятора;
         * для фізичного пристрою замінюється на IP ноутбука в тій самій мережі.
         */
        const val BASE_URL = "http://10.0.2.2:8000/"

        /** Увімкнути, щоб запустити застосунок без backend (демо, розробка UI). */
        const val USE_FAKE_DIAGNOSTICS = false
    }
}
