package com.example.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import android.os.PowerManager
import android.os.Process
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class MemorySnapshot(
    val totalPssMb: Float,
    val javaHeapMb: Float,
    val nativeHeapMb: Float,
    val dalvikPssMb: Float,
    val nativePssMb: Float,
    val otherPssMb: Float,
    val systemAvailableMb: Long,
    val systemLowMemory: Boolean
)

data class LatencySnapshot(
    val coldStartMs: Long,
    val warmStartMs: Long,
    val lastSmsRxEpochMs: Long,
    val lastNotifyLatencyMicros: Long,
    val avgNotifyLatencyMicros: Long,
    val lastAsyncPipelineMs: Long,
    val measuredSmsCount: Int,
    val processCpuElapsedMs: Long
)

data class PowerSnapshot(
    val isDozeIdle: Boolean,
    val isPowerSaveMode: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val batteryPercent: Int,
    val isCharging: Boolean
)

object PerformanceDiagnostics {
    private val appStartNs = AtomicLong(0L)
    private val coldStartMs = AtomicLong(0L)
    private val warmStartMs = AtomicLong(0L)

    private val lastSmsRxEpochMs = AtomicLong(0L)
    private val lastNotifyMicros = AtomicLong(0L)
    private val totalNotifyMicros = AtomicLong(0L)
    private val lastAsyncMs = AtomicLong(0L)
    private val smsCount = AtomicInteger(0)

    private const val PREF_NAME = "sonic_perf_metrics"

    fun markAppOnCreateStart() {
        if (appStartNs.get() == 0L) {
            appStartNs.set(System.nanoTime())
        }
    }

    fun markActivityFirstFrame(isColdStart: Boolean) {
        val now = System.nanoTime()
        if (isColdStart && coldStartMs.get() == 0L) {
            val base = appStartNs.get().takeIf { it > 0L } ?: now
            coldStartMs.set(((now - base) / 1_000_000L).coerceAtLeast(1L))
        }
    }

    fun markWarmResume(resumeStartNs: Long) {
        val elapsed = ((System.nanoTime() - resumeStartNs) / 1_000_000L).coerceAtLeast(1L)
        warmStartMs.set(elapsed)
    }

    fun recordNotificationLatency(context: Context?, rxStartEpochMs: Long, durationMicros: Long) {
        lastSmsRxEpochMs.set(rxStartEpochMs)
        lastNotifyMicros.set(durationMicros)
        totalNotifyMicros.addAndGet(durationMicros)
        val count = smsCount.incrementAndGet()
        if (context != null) {
            context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong("last_rx_ms", rxStartEpochMs)
                .putLong("last_notify_us", durationMicros)
                .putLong("total_notify_us", totalNotifyMicros.get())
                .putInt("sms_count", count)
                .apply()
        }
    }

    fun recordAsyncPipelineDuration(context: Context?, durationMs: Long) {
        lastAsyncMs.set(durationMs)
        if (context != null) {
            context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong("last_async_ms", durationMs)
                .apply()
        }
    }

    fun captureLatencySnapshot(context: Context): LatencySnapshot {
        val p = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val count = maxOf(smsCount.get(), p.getInt("sms_count", 0))
        val totalUs = maxOf(totalNotifyMicros.get(), p.getLong("total_notify_us", 0L))
        val lastUs = lastNotifyMicros.get().takeIf { it > 0L } ?: p.getLong("last_notify_us", 0L)
        val lastRx = lastSmsRxEpochMs.get().takeIf { it > 0L } ?: p.getLong("last_rx_ms", 0L)
        val asyncMs = lastAsyncMs.get().takeIf { it > 0L } ?: p.getLong("last_async_ms", 0L)
        val avgUs = if (count > 0) totalUs / count else 0L

        return LatencySnapshot(
            coldStartMs = coldStartMs.get(),
            warmStartMs = warmStartMs.get(),
            lastSmsRxEpochMs = lastRx,
            lastNotifyLatencyMicros = lastUs,
            avgNotifyLatencyMicros = avgUs,
            lastAsyncPipelineMs = asyncMs,
            measuredSmsCount = count,
            processCpuElapsedMs = Process.getElapsedCpuTime()
        )
    }

    fun captureMemorySnapshot(context: Context): MemorySnapshot {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)

        val rt = Runtime.getRuntime()
        val javaUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)
        val nativeHeapMb = Debug.getNativeHeapAllocatedSize() / (1024f * 1024f)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val sysMem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(sysMem)

        return MemorySnapshot(
            totalPssMb = memInfo.totalPss / 1024f,
            javaHeapMb = javaUsedMb,
            nativeHeapMb = nativeHeapMb,
            dalvikPssMb = memInfo.dalvikPss / 1024f,
            nativePssMb = memInfo.nativePss / 1024f,
            otherPssMb = memInfo.otherPss / 1024f,
            systemAvailableMb = sysMem.availMem / (1024L * 1024L),
            systemLowMemory = sysMem.lowMemory
        )
    }

    fun capturePowerSnapshot(context: Context): PowerSnapshot {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isDoze = pm?.isDeviceIdleMode ?: false
        val isPowerSave = pm?.isPowerSaveMode ?: false
        val ignoringOpt = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false

        val battIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = battIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        return PowerSnapshot(
            isDozeIdle = isDoze,
            isPowerSaveMode = isPowerSave,
            isIgnoringBatteryOptimizations = ignoringOpt,
            batteryPercent = pct,
            isCharging = charging
        )
    }
}
