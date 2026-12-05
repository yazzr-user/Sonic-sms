package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.work.Configuration
import com.example.data.local.SonicDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.SmsRepository
import com.example.data.repository.ThemeRepository
import com.example.diagnostics.PerformanceDiagnostics
import com.example.domain.spam.SpamDetector
import com.example.sms.contacts.ContactLookup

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
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.ERROR)
            .build()

    override fun onCreate() {
        PerformanceDiagnostics.markAppOnCreateStart()
        super.onCreate()
        container = AppContainer(this)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN || level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            SpamDetector.clearRegexCache()
            ContactLookup.clearCache()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        SpamDetector.clearRegexCache()
        ContactLookup.clearCache()
    }
}
