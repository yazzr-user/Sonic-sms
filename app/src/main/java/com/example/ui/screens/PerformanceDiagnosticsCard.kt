package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel
import java.util.Locale

@Composable
fun PerformanceDiagnosticsCard(viewModel: SonicViewModel) {
    val sonic = LocalSonicTheme.current
    val diag by viewModel.diagnostics.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshDiagnostics()
    }

    val mem = diag.memory
    val lat = diag.latency
    val pwr = diag.power
    val bench = diag.benchmark

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Memory Card
        LiquidGlassSurface(isHighlighted = true) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Live Memory Telemetry", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                    }
                    IconButton(onClick = { viewModel.refreshDiagnostics() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh telemetry", tint = sonic.primary, modifier = Modifier.size(18.dp))
                    }
                }
                if (mem != null) {
                    MetricRow("Total Process PSS", String.format(Locale.US, "%.2f MB", mem.totalPssMb), sonic.primary)
                    MetricRow("Dalvik / Native / Other PSS", String.format(Locale.US, "%.1f / %.1f / %.1f MB", mem.dalvikPssMb, mem.nativePssMb, mem.otherPssMb), sonic.onSurface)
                    MetricRow("Java Heap Used", String.format(Locale.US, "%.2f MB", mem.javaHeapMb), sonic.secondary)
                    MetricRow("Native Heap Allocated", String.format(Locale.US, "%.2f MB", mem.nativeHeapMb), sonic.onSurface)
                    MetricRow("System Available RAM", "${mem.systemAvailableMb} MB" + if (mem.systemLowMemory) " (LOW)" else "", if (mem.systemLowMemory) Color(0xFFEF4444) else Color(0xFF10B981))
                } else {
                    Text("Measuring PSS and heap allocations...", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                }
            }
        }

        // Latency Card
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = sonic.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SMS Reception & Startup Latency", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                }
                if (lat != null) {
                    val lastNotifText = if (lat.lastNotifyLatencyMicros > 0) "${lat.lastNotifyLatencyMicros} µs (${String.format(Locale.US, "%.2f ms", lat.lastNotifyLatencyMicros / 1000f)})" else "Awaiting next SMS"
                    val avgNotifText = if (lat.measuredSmsCount > 0) "${lat.avgNotifyLatencyMicros} µs (${lat.measuredSmsCount} SMS)" else "—"
                    MetricRow("Fast Notification Path (Last)", lastNotifText, sonic.primary)
                    MetricRow("Fast Notification Path (Avg)", avgNotifText, sonic.onSurface)
                    MetricRow("Async DB + OTP + Spam Pipeline", if (lat.lastAsyncPipelineMs > 0) "${lat.lastAsyncPipelineMs} ms" else "—", sonic.onSurface)
                    MetricRow("Cold Start / Warm Resume", "${lat.coldStartMs} ms / ${lat.warmStartMs} ms", sonic.secondary)
                    MetricRow("Process CPU Time", "${lat.processCpuElapsedMs} ms", sonic.onSurface)
                }
            }
        }

        // Power & Background Reliability Card
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Battery & Doze Readiness", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                }
                if (pwr != null) {
                    MetricRow("Device Doze Idle / Power Saver", "${if (pwr.isDozeIdle) "Active" else "Awake"} / ${if (pwr.isPowerSaveMode) "On" else "Off"}", sonic.onSurface)
                    MetricRow("Unrestricted Battery Opt", if (pwr.isIgnoringBatteryOptimizations) "Whitelisted" else "System Managed", sonic.onSurface)
                    MetricRow("Battery Level", if (pwr.batteryPercent >= 0) "${pwr.batteryPercent}%${if (pwr.isCharging) " (Charging)" else ""}" else "Unknown", Color(0xFF10B981))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Event-driven BroadcastReceiver wakes only on incoming SMS with zero permanent foreground service or polling. Android will not wake any app after an explicit user Force Stop until reopened.",
                    color = sonic.onSurfaceMuted,
                    fontSize = 11.sp
                )
            }
        }

        // Live Benchmark Runner Card
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Real Engine & Storage Benchmark", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                Text(
                    text = "Measures genuine local timing for 500 OTP/Spam/Category classifications, SharedPrefs fast-path read, and Room inbox pagination.",
                    color = sonic.onSurfaceMuted,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.runLivePerformanceBenchmark() },
                        enabled = !diag.isRunningBenchmark,
                        colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                        modifier = Modifier.weight(1f).testTag("run_benchmark_btn")
                    ) {
                        Text(
                            text = if (diag.isRunningBenchmark) "Benchmarking..." else "Run Live Benchmark",
                            color = Color(0xFF04101A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(onClick = { viewModel.refreshDiagnostics() }) {
                        Text("Sample RAM")
                    }
                }
                if (bench != null) {
                    MetricRow("${bench.engineBatchCount}x OTP+Spam+Cat Total", String.format(Locale.US, "%.2f ms", bench.engineTotalMs), sonic.primary)
                    MetricRow("Avg Per-SMS Intelligence Time", String.format(Locale.US, "%.1f µs", bench.engineAvgMicros), Color(0xFF10B981))
                    MetricRow("Fast Notification Prefs Read", String.format(Locale.US, "%.1f µs", bench.fastPrefReadMicros), sonic.secondary)
                    MetricRow("Room Inbox Query (40 rows)", String.format(Locale.US, "%.2f ms", bench.dbQueryMs), sonic.onSurface)
                    MetricRow("Post-Benchmark PSS / Java Heap", String.format(Locale.US, "%.2f / %.2f MB", bench.postBenchmarkPssMb, bench.postBenchmarkJavaHeapMb), sonic.onSurface)
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: Color) {
    val sonic = LocalSonicTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = sonic.onSurfaceMuted, fontSize = 12.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
