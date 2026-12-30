package com.example

import android.app.Application
import com.example.data.AppDiscoveryRepository
import com.example.data.LauncherDatabase
import com.example.data.LauncherPreferencesRepository
import com.example.data.SystemTelemetryProvider

class AppContainer(application: Application) {
    val database: LauncherDatabase by lazy { LauncherDatabase.getInstance(application) }
    val preferences: LauncherPreferencesRepository by lazy { LauncherPreferencesRepository(application) }
    val appDiscovery: AppDiscoveryRepository by lazy { AppDiscoveryRepository(application) }
    val telemetry: SystemTelemetryProvider by lazy { SystemTelemetryProvider(application) }
}

class AetherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
