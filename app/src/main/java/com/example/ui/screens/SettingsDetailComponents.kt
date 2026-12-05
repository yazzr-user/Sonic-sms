package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationLogEntity
import com.example.data.preferences.SonicSettings
import com.example.notification.SonicNotificationManager
import com.example.ui.theme.CategoryIconMapper
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val sonic = LocalSonicTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = sonic.onSurface, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = sonic.onSurfaceMuted, fontSize = 11.sp)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun CategoriesManagerContent(
    categories: List<CategoryEntity>,
    settings: SonicSettings,
    viewModel: SonicViewModel
) {
    val sonic = LocalSonicTheme.current
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp)) {
                SettingsSwitchRow(
                    title = "Auto-Categorize Incoming SMS",
                    subtitle = "Classify into Banking, OTP, Delivery, Travel & Spam",
                    checked = settings.autoCategorizationEnabled,
                    onCheckedChange = { on -> viewModel.updateSettings { it.copy(autoCategorizationEnabled = on) } }
                )
                SettingsSwitchRow(
                    title = "Isolate Unknown Senders",
                    subtitle = "Group unrecognized numbers under Unknown Senders",
                    checked = settings.isolateUnknownSenders,
                    onCheckedChange = { on -> viewModel.updateSettings { it.copy(isolateUnknownSenders = on) } }
                )
                SettingsSwitchRow(
                    title = "Show Category Bar in Inbox",
                    checked = settings.showCategoryBar,
                    onCheckedChange = { on -> viewModel.updateSettings { it.copy(showCategoryBar = on) } }
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { showCreateCustom = true },
                    colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color(0xFF04101A))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Custom Category", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                }
            }
        }

        categories.forEach { cat ->
            val color = parseHexColor(cat.colorHex, sonic.primary)
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(CategoryIconMapper.iconForKey(cat.iconKey), null, tint = color, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                            Text(
                                "Notify: ${if (cat.notificationsEnabled) "ON" else "OFF"} • Vib: ${cat.vibrationPattern}",
                                fontSize = 11.sp,
                                color = sonic.onSurfaceMuted
                            )
                        }
                        IconButton(onClick = { viewModel.moveCategoryOrder(cat, -1) }) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = sonic.onSurfaceMuted)
                        }
                        IconButton(onClick = { viewModel.moveCategoryOrder(cat, 1) }) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = sonic.onSurfaceMuted)
                        }
                        IconButton(onClick = {
                            viewModel.saveCategory(cat.copy(isHidden = !cat.isHidden))
                        }) {
                            Icon(
                                if (cat.isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Hide category",
                                tint = sonic.onSurfaceMuted
                            )
                        }
                        IconButton(onClick = { editingCategory = cat }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit category", tint = sonic.primary)
                        }
                        Switch(
                            checked = cat.isEnabled,
                            onCheckedChange = { en -> viewModel.saveCategory(cat.copy(isEnabled = en)) }
                        )
                    }
                    if (!cat.isBuiltIn) {
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { viewModel.deleteCustomCategory(cat.id) }) {
                                Icon(Icons.Filled.Delete, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete Custom Category", color = Color(0xFFEF4444), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCustom || editingCategory != null) {
        val target = editingCategory
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var colorHex by remember(target) { mutableStateOf(target?.colorHex ?: "#00E5FF") }
        var iconKey by remember(target) { mutableStateOf(target?.iconKey ?: "star") }
        var notifyEnabled by remember(target) { mutableStateOf(target?.notificationsEnabled ?: true) }
        var vibPattern by remember(target) { mutableStateOf(target?.vibrationPattern ?: "default") }
        var soundUri by remember(target) { mutableStateOf(target?.soundUri ?: "default") }

        AlertDialog(
            onDismissRequest = { editingCategory = null; showCreateCustom = false },
            title = { Text(if (target == null) "New Custom Category" else "Edit ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    OutlinedTextField(value = colorHex, onValueChange = { colorHex = it }, label = { Text("Color HEX") }, singleLine = true)
                    Text("Icon", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CategoryIconMapper.availableIconKeys) { key ->
                            FilterChip(
                                selected = iconKey == key,
                                onClick = { iconKey = key },
                                label = { Icon(CategoryIconMapper.iconForKey(key), null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                    SettingsSwitchRow("Notifications Enabled", null, notifyEnabled) { notifyEnabled = it }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("default", "short", "double", "pulse", "off")) { vib ->
                            FilterChip(selected = vibPattern == vib, onClick = { vibPattern = vib }, label = { Text(vib) })
                        }
                    }
                    OutlinedTextField(value = soundUri, onValueChange = { soundUri = it }, label = { Text("Sound URI or default") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotBlank()) {
                        val entity = target?.copy(
                            name = cleanName,
                            colorHex = colorHex.trim(),
                            iconKey = iconKey,
                            notificationsEnabled = notifyEnabled,
                            vibrationPattern = vibPattern,
                            soundUri = soundUri.ifBlank { null }
                        ) ?: CategoryEntity(
                            id = "custom_${System.currentTimeMillis()}",
                            name = cleanName,
                            iconKey = iconKey,
                            colorHex = colorHex.trim(),
                            sortOrder = categories.size,
                            isBuiltIn = false,
                            notificationsEnabled = notifyEnabled,
                            vibrationPattern = vibPattern,
                            soundUri = soundUri.ifBlank { null }
                        )
                        viewModel.saveCategory(entity)
                    }
                    editingCategory = null
                    showCreateCustom = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null; showCreateCustom = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun NotificationsCenterContent(
    settings: SonicSettings,
    logs: List<NotificationLogEntity>,
    viewModel: SonicViewModel
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    val accent = parseHexColor(settings.notificationAccentHex, sonic.primary)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // App-side Notification Preview Card
        LiquidGlassSurface(isHighlighted = true) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("APP-SIDE NOTIFICATION PREVIEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = sonic.primary)
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = if (sonic.config.isDark) Color(0xFF0F172A) else Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sonic SMS • now • ${settings.activeNotificationProfile}", fontSize = 11.sp, color = accent)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (settings.showSenderInNotification) "Alex Rivera" else "New Message",
                            fontWeight = FontWeight.Bold,
                            color = sonic.onSurface
                        )
                        Text(
                            text = if (settings.showPreviewInNotification) "Your verification code is 492817" else "Tap to view message",
                            color = sonic.onSurfaceMuted,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (settings.actionReplyEnabled) GlassBadgeChip("Reply", accent)
                            if (settings.actionCopyOtpEnabled) GlassBadgeChip("Copy 492817", accent)
                            if (settings.actionMarkReadEnabled) GlassBadgeChip("Mark Read", accent)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Note: Android system notification panel styling is controlled by Android OS channels; accent colors and actions apply within Android API limits.",
                    fontSize = 10.sp,
                    color = sonic.onSurfaceMuted
                )
            }
        }

        // Profiles & Channels
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Notification Profile", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Standard", "Focus", "Night", "Work")) { prof ->
                        FilterChip(
                            selected = settings.activeNotificationProfile == prof,
                            onClick = { viewModel.updateSettings { it.copy(activeNotificationProfile = prof) } },
                            label = { Text(prof) }
                        )
                    }
                }
                SettingsSwitchRow("Notifications Enabled", null, settings.notificationsEnabled) { on ->
                    viewModel.updateSettings { it.copy(notificationsEnabled = on) }
                }
                SettingsSwitchRow("Group Conversations", null, settings.notificationGrouping) { on ->
                    viewModel.updateSettings { it.copy(notificationGrouping = on) }
                }
                SettingsSwitchRow("Show Sender Name", null, settings.showSenderInNotification) { on ->
                    viewModel.updateSettings { it.copy(showSenderInNotification = on) }
                }
                SettingsSwitchRow("Show Message Preview", null, settings.showPreviewInNotification) { on ->
                    viewModel.updateSettings { it.copy(showPreviewInNotification = on) }
                }
                SettingsSwitchRow("Sound Enabled", null, settings.soundEnabled) { on ->
                    viewModel.updateSettings { it.copy(soundEnabled = on) }
                }
                SettingsSwitchRow("Vibration Enabled", null, settings.vibrationEnabled) { on ->
                    viewModel.updateSettings { it.copy(vibrationEnabled = on) }
                }
                Text("Vibration Pattern", fontSize = 13.sp, color = sonic.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("default", "short", "double", "pulse", "off")) { pat ->
                        FilterChip(
                            selected = settings.vibrationPattern == pat,
                            onClick = {
                                viewModel.updateSettings { it.copy(vibrationPattern = pat) }
                                SonicNotificationManager.triggerCustomVibration(context, pat)
                            },
                            label = { Text(pat) }
                        )
                    }
                }
                SettingsSwitchRow("Bypass DND for Important", "Requires system channel permission", settings.dndBypassImportant) { on ->
                    viewModel.updateSettings { it.copy(dndBypassImportant = on) }
                }
                SettingsSwitchRow("Flash Alert Indicator", null, settings.flashNotificationEnabled) { on ->
                    viewModel.updateSettings { it.copy(flashNotificationEnabled = on) }
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Android Notification Channels")
                }
            }
        }

        // Notification Actions Toggles
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Notification Action Buttons", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                SettingsSwitchRow("Reply (Inline)", null, settings.actionReplyEnabled) { on ->
                    viewModel.updateSettings { it.copy(actionReplyEnabled = on) }
                }
                SettingsSwitchRow("Copy OTP", null, settings.actionCopyOtpEnabled) { on ->
                    viewModel.updateSettings { it.copy(actionCopyOtpEnabled = on) }
                }
                SettingsSwitchRow("Copy Message", null, settings.actionCopyMessageEnabled) { on ->
                    viewModel.updateSettings { it.copy(actionCopyMessageEnabled = on) }
                }
                SettingsSwitchRow("Mark as Read", null, settings.actionMarkReadEnabled) { on ->
                    viewModel.updateSettings { it.copy(actionMarkReadEnabled = on) }
                }
                SettingsSwitchRow("Delete Message", null, settings.actionDeleteEnabled) { on ->
                    viewModel.updateSettings { it.copy(actionDeleteEnabled = on) }
                }
            }
        }

        // Notification History inside App
        LiquidGlassSurface {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notification History (${logs.size})", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                    if (logs.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearNotificationLogs() }, contentPadding = PaddingValues(4.dp)) {
                            Text("Clear")
                        }
                    }
                }
                if (logs.isEmpty()) {
                    Text("No notifications logged yet.", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                } else {
                    logs.take(20).forEach { log ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${log.sender} ${if (log.wasSilenced) "(Silenced)" else ""}",
                            fontWeight = FontWeight.SemiBold,
                            color = sonic.onSurface,
                            fontSize = 13.sp
                        )
                        Text(log.previewText, color = sonic.onSurfaceMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
