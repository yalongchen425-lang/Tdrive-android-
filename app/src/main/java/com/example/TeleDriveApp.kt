package com.example

import android.app.Application
import com.example.data.ai.GeminiFileService
import com.example.data.local.SettingsStore
import com.example.data.local.TeleDriveDatabase
import com.example.data.remote.TelegramApiService
import com.example.data.repository.DriveRepository

class AppContainer(application: Application) {
    val database: TeleDriveDatabase by lazy { TeleDriveDatabase.getInstance(application) }
    val settingsStore: SettingsStore by lazy { SettingsStore(application) }
    val telegramApi: TelegramApiService by lazy { TelegramApiService() }
    val geminiService: GeminiFileService by lazy { GeminiFileService() }
    val repository: DriveRepository by lazy {
        DriveRepository(
            context = application,
            dao = database.dao(),
            settingsStore = settingsStore,
            telegramApi = telegramApi
        )
    }
}

class TeleDriveApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
