package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SonicSmsApplication
import java.util.concurrent.TimeUnit

class ScheduledSmsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? SonicSmsApplication ?: return Result.failure()
        app.container.smsRepository.processDueScheduledSms()
        return Result.success()
    }

    companion object {
        fun enqueueAt(context: Context, triggerAtMillis: Long) {
            val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1000L)
            val request = OneTimeWorkRequestBuilder<ScheduledSmsWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}

class MaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? SonicSmsApplication ?: return Result.success()
        val settings = app.container.settingsRepository.getSettingsSnapshot()
        if (settings.otpAutoDeleteExpired) {
            app.container.smsRepository.deleteExpiredOtps(settings.otpAutoDeleteAfterHours)
        }
        if (settings.autoCacheCleanupEnabled) {
            app.container.smsRepository.cleanupCacheAndOldLogs()
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "sonic_sms_maintenance"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<MaintenanceWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
