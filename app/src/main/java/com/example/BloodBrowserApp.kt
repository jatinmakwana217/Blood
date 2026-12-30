package com.example

import android.app.Application
import com.example.data.BrowserRepository
import com.example.data.local.BloodDatabase
import com.example.data.local.SettingsDataStore

class AppContainer(application: Application) {
    private val database by lazy { BloodDatabase.getInstance(application) }
    private val settingsDataStore by lazy { SettingsDataStore(application) }

    val browserRepository: BrowserRepository by lazy {
        BrowserRepository(
            bookmarkDao = database.bookmarkDao(),
            historyDao = database.historyDao(),
            savedExtractDao = database.savedExtractDao(),
            downloadDao = database.downloadDao(),
            siteOverrideDao = database.siteOverrideDao(),
            settingsDataStore = settingsDataStore,
        )
    }
}

class BloodBrowserApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
