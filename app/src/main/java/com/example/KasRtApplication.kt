package com.example

import android.app.Application
import com.example.data.KasRtRepository
import com.example.data.db.KasRtDatabase
import com.example.data.network.NetworkMonitor
import com.example.data.prefs.SettingsRepository

class AppContainer(application: Application) {
    private val database by lazy { KasRtDatabase.getInstance(application) }
    val repository by lazy { KasRtRepository(database.kasRtDao()) }
    val settingsRepository by lazy { SettingsRepository(application) }
    val networkMonitor by lazy { NetworkMonitor(application) }
}

class KasRtApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
