package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.local.SonicDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.SmsRepository
import com.example.data.repository.ThemeRepository
import com.example.notification.SonicNotificationManager
import com.example.worker.MaintenanceWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: SonicDatabase by lazy { SonicDatabase.getInstance(application) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val smsRepository: SmsRepository by lazy {
        SmsRepository(application, database, settingsRepository)
    }
    val themeRepository: ThemeRepository by lazy {
        ThemeRepository(application, database.themeDao(), settingsRepository)
    }
}

class SonicSmsApplication : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SonicNotificationManager.ensureChannelsCreated(this)
        runCatching { MaintenanceWorker.schedulePeriodic(this) }
        CoroutineScope(Dispatchers.IO).launch {
            SonicDatabase.seedInitialData(container.database)
        }
    }
}
