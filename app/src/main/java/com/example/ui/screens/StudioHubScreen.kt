package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.theme.BuiltInThemes
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun StudioHubScreen(
    viewModel: SonicViewModel,
    onOpenThemeStore: () -> Unit,
    onOpenCustomizer: (Int) -> Unit,
    onOpenSettingsSection: (String) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val totalMsgs by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val otpCount by viewModel.otpCount.collectAsStateWithLifecycle()
    val spamCount by viewModel.spamCount.collectAsStateWithLifecycle()
    val diag by viewModel.diagnostics.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshDiagnostics()
    }

    val modes = listOf(
        "liquid_glass" to "Liquid Glass",
        "dark" to "Dark",
        "amoled" to "AMOLED",
        "light" to "Light",
        "custom" to "Custom"
    )

    val settingsSections = listOf(
        Triple("general", "General", Icons.Filled.Settings),
        Triple("inbox", "Inbox", Icons.Filled.Tune),
        Triple("categories", "Smart Categories", Icons.Filled.Category),
        Triple("otp", "OTP Manager", Icons.Filled.Key),
        Triple("spam", "Spam Protection", Icons.Filled.Shield),
        Triple("notifications", "Notifications & History", Icons.Filled.Notifications),
        Triple("automation", "Automation", Icons.Filled.Schedule),
        Triple("appearance", "Appearance", Icons.Filled.Brush),
        Triple("themes", "Themes", Icons.Filled.Palette),
        Triple("chat", "Chat, Templates & Scheduled", Icons.Filled.ColorLens),
        Triple("privacy", "Privacy", Icons.Filled.VerifiedUser),
        Triple("security", "Security & App Lock", Icons.Filled.Lock),
        Triple("backup", "Backup & Restore", Icons.Filled.Restore),
        Triple("storage", "Storage", Icons.Filled.Storage),
        Triple("performance", "Performance", Icons.Filled.Speed),
        Triple("permissions", "Permissions & Default SMS", Icons.Filled.Security),
        Triple("about", "About Sonic SMS", Icons.Filled.Info)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 105.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            item {
                Text("Studio & Settings", style = MaterialTheme.typography.headlineMedium, color = sonic.onSurface)
                Text("Active Theme: ${themeConfig.name}", style = MaterialTheme.typography.labelSmall, color = sonic.primary)
            }

            // Message Statistics Summary Card
            item {
                LiquidGlassSurface(
                    isHighlighted = true,
                    onClick = { onOpenSettingsSection("performance") }
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatMetric("Messages", totalMsgs.toString(), sonic.primary)
                            StatMetric("OTPs", otpCount.toString(), Color(0xFF10B981))
                            StatMetric("Spam Blocked", spamCount.toString(), Color(0xFFEF4444))
                        }
                        val mem = diag.memory
                        val lat = diag.latency
                        if (mem != null) {
                            Spacer(Modifier.height(8.dp))
                            val notifSummary = if ((lat?.lastNotifyLatencyMicros ?: 0L) > 0L) " • Notify ${lat?.lastNotifyLatencyMicros}µs" else ""
                            Text(
                                text = String.format(java.util.Locale.US, "Live RAM: %.1f MB PSS • %.1f MB Heap%s", mem.totalPssMb, mem.javaHeapMb, notifSummary),
                                color = sonic.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }
            }

            // Quick Mode Selector
            item {
                LiquidGlassSurface {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Visual Mode", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(modes) { (key, label) ->
                                FilterChip(
                                    selected = settings.themeMode == key,
                                    onClick = {
                                        when (key) {
                                            "liquid_glass" -> viewModel.viewModelScopeApplyPreset(BuiltInThemes.liquidGlassAurora)
                                            "dark" -> viewModel.viewModelScopeApplyPreset(BuiltInThemes.midnightCarbon)
                                            "amoled" -> viewModel.viewModelScopeApplyPreset(BuiltInThemes.amoledObsidian)
                                            "light" -> viewModel.viewModelScopeApplyPreset(BuiltInThemes.frostedPrismLight)
                                            "custom" -> viewModel.updateSettings { it.copy(themeMode = "custom") }
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("mode_chip_$key")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Low Performance Mode (4GB RAM)", fontWeight = FontWeight.SemiBold, color = sonic.onSurface, fontSize = 13.sp)
                                Text("Reduces blur, shadows & animations for max speed", color = sonic.onSurfaceMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = settings.lowPerformanceMode,
                                onCheckedChange = { on -> viewModel.updateSettings { it.copy(lowPerformanceMode = on) } },
                                modifier = Modifier.testTag("low_perf_switch")
                            )
                        }
                    }
                }
            }

            // Theme Store & A-Z Customizer Launchers
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassSurface(
                        onClick = onOpenThemeStore,
                        isHighlighted = true,
                        modifier = Modifier.weight(1f).testTag("open_theme_store_btn")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.Palette, null, tint = sonic.primary, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Theme Store", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                            Text("Gallery & .smsTheme", fontSize = 11.sp, color = sonic.onSurfaceMuted)
                        }
                    }
                    LiquidGlassSurface(
                        onClick = { onOpenCustomizer(0) },
                        isHighlighted = true,
                        modifier = Modifier.weight(1f).testTag("open_customizer_btn")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.Brush, null, tint = sonic.secondary, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("A–Z Customizer", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                            Text("Live visual editor", fontSize = 11.sp, color = sonic.onSurfaceMuted)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "All Settings (17 Sections)",
                    style = MaterialTheme.typography.titleMedium,
                    color = sonic.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(settingsSections, key = { it.first }) { (key, title, icon) ->
                SettingsNavRow(
                    title = title,
                    icon = icon,
                    onClick = {
                        when (key) {
                            "themes" -> onOpenThemeStore()
                            "appearance" -> onOpenCustomizer(0)
                            else -> onOpenSettingsSection(key)
                        }
                    },
                    modifier = Modifier.testTag("settings_section_$key")
                )
            }
        }
    }
}

private fun SonicViewModel.viewModelScopeApplyPreset(config: com.example.domain.theme.SonicThemeConfig) {
    updateThemeConfig { config }
    updateSettings { it.copy(activeThemeId = config.id, themeMode = config.baseMode) }
}

@Composable
private fun StatMetric(label: String, value: String, color: Color) {
    val sonic = LocalSonicTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 11.sp, color = sonic.onSurfaceMuted)
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sonic = LocalSonicTheme.current
    LiquidGlassSurface(cornerRadius = 18.dp, onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, color = sonic.onSurface, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = sonic.onSurfaceMuted)
        }
    }
}
