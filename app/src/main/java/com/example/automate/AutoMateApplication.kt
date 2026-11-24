package com.example.automate

import android.app.Application
import com.example.automate.data.HistoryRepository
import com.example.automate.data.local.AutoMateDatabase

/**
 * Створює залежності, які живуть стільки ж, скільки процес застосунку.
 *
 * Поки це найпростіший service locator: база даних і репозиторій створюються
 * ліниво і дістаються через [AutoMateApplication]. Повноцінний composition root
 * з інтерфейсами вводиться в лабораторній роботі 5.
 */
class AutoMateApplication : Application() {

    val database: AutoMateDatabase by lazy { AutoMateDatabase.build(this) }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.diagnosticRecordDao())
    }
}
