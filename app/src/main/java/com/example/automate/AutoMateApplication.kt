package com.example.automate

import android.app.Application
import com.example.automate.di.AppContainer

class AutoMateApplication : Application() {

    /** Composition root: створюється один раз на процес. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
