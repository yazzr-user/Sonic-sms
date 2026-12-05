package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.SecurityManager
import com.example.sms.DefaultSmsHelper
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun SettingsSectionScreen(
    sectionKey: String,
    viewModel: SonicViewModel,
    onBack: () -> Unit,
    onOpenCustomizerChat: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val notificationLogs by viewModel.notificationLogs.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val scheduledList by viewModel.scheduledSmsList.collectAsStateWithLifecycle()
    val totalMsgs by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val otpCount by viewModel.otpCount.collectAsStateWithLifecycle()
    val spamCount by viewModel.spamCount.collectAsStateWithLifecycle()
    val isDefaultSms by viewModel.isDefaultSmsApp.collectAsStateWithLifecycle()
    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    viewModel.showMessage("Backup exported successfully")
                }.onFailure { viewModel.showMessage("Failed to write backup") }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw != null) viewModel.importBackup(raw) else viewModel.showMessage("Could not read backup file")
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { viewModel.refreshSystemState() }

    val sectionTitle = when (sectionKey) {
        "general" -> "General Settings"
        "inbox" -> "Inbox Settings"
        "categories" -> "Smart Categories"
        "otp" -> "OTP Manager"
        "spam" -> "Spam Protection"
        "notifications" -> "Notifications & History"
        "automation" -> "Automation Settings"
        "chat" -> "Chat, Templates & Scheduled"
        "privacy" -> "Privacy"
        "security" -> "Security & App Lock"
        "backup" -> "Backup & Restore"
        "storage" -> "Storage"
        "performance" -> "Performance"
        "permissions" -> "Permissions"
        "about" -> "About Sonic SMS"
        else -> "Settings"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 760.dp)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        LiquidGlassSurface(cornerRadius = 22.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = sonic.onSurface)
                }
                Text(sectionTitle, style = MaterialTheme.typography.titleLarge, color = sonic.onSurface)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (sectionKey) {
                "general" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsSwitchRow("Confirm Before Sending SMS", null, settings.confirmBeforeSend) { v ->
                                viewModel.updateSettings { it.copy(confirmBeforeSend = v) }
                            }
                            SettingsSwitchRow("Haptic Feedback", null, settings.hapticFeedbackEnabled) { v ->
                                viewModel.updateSettings { it.copy(hapticFeedbackEnabled = v) }
                            }
                            SettingsSwitchRow("24-Hour Timestamps", null, settings.timestampFormat24h) { v ->
                                viewModel.updateSettings { it.copy(timestampFormat24h = v) }
                            }
                            if (activeSims.size > 1) {
                                Text("Default Sending SIM", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = settings.defaultSimSlot == -1,
                                            onClick = { viewModel.updateSettings { it.copy(defaultSimSlot = -1) } },
                                            label = { Text("System Default") }
                                        )
                                    }
                                    items(activeSims) { sim ->
                                        FilterChip(
                                            selected = settings.defaultSimSlot == sim.slotIndex,
                                            onClick = { viewModel.updateSettings { it.copy(defaultSimSlot = sim.slotIndex) } },
                                            label = { Text("SIM ${sim.slotIndex + 1} (${sim.displayName})") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "inbox" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsSwitchRow("Show Contact Avatars", null, settings.showContactAvatars) { v ->
                                viewModel.updateSettings { it.copy(showContactAvatars = v) }
                            }
                            SettingsSwitchRow("Mark Read on Open", null, settings.markReadOnOpen) { v ->
                                viewModel.updateSettings { it.copy(markReadOnOpen = v) }
                            }
                            SettingsSwitchRow("Group SMS Support", null, settings.groupSmsEnabled) { v ->
                                viewModel.updateSettings { it.copy(groupSmsEnabled = v) }
                            }
                            Text("Swipe Left Action", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("archive", "delete", "mark_read", "pin")) { act ->
                                    FilterChip(
                                        selected = settings.swipeLeftAction == act,
                                        onClick = { viewModel.updateSettings { it.copy(swipeLeftAction = act) } },
                                        label = { Text(act.replace('_', ' ')) }
                                    )
                                }
                            }
                            Text("Swipe Right Action", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("pin", "archive", "mark_read", "delete")) { act ->
                                    FilterChip(
                                        selected = settings.swipeRightAction == act,
                                        onClick = { viewModel.updateSettings { it.copy(swipeRightAction = act) } },
                                        label = { Text(act.replace('_', ' ')) }
                                    )
                                }
                            }
                        }
                    }
                }

                "categories" -> item {
                    CategoriesManagerContent(categories = categories, settings = settings, viewModel = viewModel)
                }

                "otp" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsSwitchRow("Enable OTP Detection", null, settings.otpDetectionEnabled) { v ->
                                viewModel.updateSettings { it.copy(otpDetectionEnabled = v) }
                            }
                            SettingsSwitchRow("Auto-Categorize OTP Messages", null, settings.otpAutoCategorize) { v ->
                                viewModel.updateSettings { it.copy(otpAutoCategorize = v) }
                            }
                            SettingsSwitchRow("Automatic Clipboard Copy", "Copies incoming OTP automatically", settings.otpAutoCopy) { v ->
                                viewModel.updateSettings { it.copy(otpAutoCopy = v) }
                            }
                            SettingsSwitchRow("Notification Copy Button", null, settings.otpShowNotificationCopyAction) { v ->
                                viewModel.updateSettings { it.copy(otpShowNotificationCopyAction = v) }
                            }
                            SettingsSwitchRow("Hide OTP in Notifications", "Masks code on lock screen & banner", settings.otpHideInNotifications) { v ->
                                viewModel.updateSettings { it.copy(otpHideInNotifications = v) }
                            }
                            SettingsSwitchRow("Mask OTP in OTP Vault", null, settings.otpMaskCodeInList) { v ->
                                viewModel.updateSettings { it.copy(otpMaskCodeInList = v) }
                            }
                            SettingsSwitchRow("High Priority OTP Alerts", null, settings.otpHighPriorityNotification) { v ->
                                viewModel.updateSettings { it.copy(otpHighPriorityNotification = v) }
                            }
                            SettingsSwitchRow("Auto-Delete Old OTP Messages", "Disabled by default — only runs when enabled", settings.otpAutoDeleteExpired) { v ->
                                viewModel.updateSettings { it.copy(otpAutoDeleteExpired = v) }
                            }
                            Text("Default OTP Expiry (${settings.otpCustomExpiryMinutes} min)", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(3, 5, 10, 15, 30)) { mins ->
                                    FilterChip(
                                        selected = settings.otpCustomExpiryMinutes == mins,
                                        onClick = { viewModel.updateSettings { it.copy(otpCustomExpiryMinutes = mins) } },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                        }
                    }
                }

                "spam" -> item {
                    var endpointText by remember(settings.onlineLookupEndpoint) { mutableStateOf(settings.onlineLookupEndpoint) }
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsSwitchRow("Enable Spam & Fraud Shield", null, settings.spamDetectionEnabled) { v ->
                                viewModel.updateSettings { it.copy(spamDetectionEnabled = v) }
                            }
                            SettingsSwitchRow("Suspicious URL Inspection", null, settings.suspiciousUrlCheck) { v ->
                                viewModel.updateSettings { it.copy(suspiciousUrlCheck = v) }
                            }
                            SettingsSwitchRow("Phishing Lure Detection", null, settings.phishingKeywordCheck) { v ->
                                viewModel.updateSettings { it.copy(phishingKeywordCheck = v) }
                            }
                            SettingsSwitchRow("Repeated Flood Detection", null, settings.blockRepeatedMessages) { v ->
                                viewModel.updateSettings { it.copy(blockRepeatedMessages = v) }
                            }
                            SettingsSwitchRow("Flag Unknown Senders", null, settings.flagUnknownSenders) { v ->
                                viewModel.updateSettings { it.copy(flagUnknownSenders = v) }
                            }
                            Text("Spam Notification Behavior", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("silent", "hide", "alert")) { b ->
                                    FilterChip(
                                        selected = settings.spamNotificationBehavior == b,
                                        onClick = { viewModel.updateSettings { it.copy(spamNotificationBehavior = b) } },
                                        label = { Text(b.replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                            SettingsSwitchRow(
                                "Optional Online Sender Intelligence",
                                "Off by default. Sends only SHA-256 sender hash over HTTPS—never SMS body.",
                                settings.onlineSenderIntelligenceEnabled
                            ) { v -> viewModel.updateSettings { it.copy(onlineSenderIntelligenceEnabled = v) } }
                            if (settings.onlineSenderIntelligenceEnabled) {
                                OutlinedTextField(
                                    value = endpointText,
                                    onValueChange = {
                                        endpointText = it
                                        viewModel.updateSettings { s -> s.copy(onlineLookupEndpoint = it.trim()) }
                                    },
                                    label = { Text("HTTPS Reputation Endpoint") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                "notifications" -> item {
                    NotificationsCenterContent(settings = settings, logs = notificationLogs, viewModel = viewModel)
                }

                "automation" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsSwitchRow("Enable Automation Engine", null, settings.automationEnabled) { v ->
                                viewModel.updateSettings { it.copy(automationEnabled = v) }
                            }
                            SettingsSwitchRow(
                                "Allow Auto-Reply Actions",
                                "Only sends SMS replies for rules you explicitly approve (requires SEND_SMS).",
                                settings.autoReplyEnabled
                            ) { v -> viewModel.updateSettings { it.copy(autoReplyEnabled = v) } }
                        }
                    }
                }

                "chat" -> item {
                    var newTplTitle by remember { mutableStateOf("") }
                    var newTplBody by remember { mutableStateOf("") }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onOpenCustomizerChat, modifier = Modifier.fillMaxWidth()) {
                                    Text("Open Live Bubble & Chat Wallpaper Studio")
                                }
                            }
                        }
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Message Templates & Quick Replies", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                OutlinedTextField(value = newTplTitle, onValueChange = { newTplTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = newTplBody, onValueChange = { newTplBody = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = {
                                    if (newTplTitle.isNotBlank() && newTplBody.isNotBlank()) {
                                        viewModel.saveTemplate(newTplTitle, newTplBody, isQuickReply = true)
                                        newTplTitle = ""
                                        newTplBody = ""
                                    }
                                }) {
                                    Icon(Icons.Filled.Add, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Quick Template")
                                }
                                templates.forEach { tpl ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.title, fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                            Text(tpl.body, color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = { viewModel.deleteTemplate(tpl.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete template", tint = Color(0xFFEF4444))
                                        }
                                    }
                                }
                            }
                        }
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Scheduled SMS (${scheduledList.size})", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                if (scheduledList.isEmpty()) {
                                    Text("No scheduled messages.", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                } else {
                                    scheduledList.forEach { item ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${item.address} (${item.status})", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                                Text(item.body, color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                            }
                                            if (item.status == "PENDING") {
                                                TextButton(onClick = { viewModel.cancelScheduledSms(item.id) }) { Text("Cancel") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "privacy" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsSwitchRow("Lock Screen Privacy", "Hide message text & OTPs on lock screen", settings.lockScreenHideContent) { v ->
                                viewModel.updateSettings { it.copy(lockScreenHideContent = v) }
                            }
                            SettingsSwitchRow("Protect Private Inbox Vault", null, settings.privateVaultProtected) { v ->
                                viewModel.updateSettings { it.copy(privateVaultProtected = v) }
                            }
                            OutlinedButton(onClick = { viewModel.clearLocalIntelligenceData() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Clear Locally Stored Intelligence & Spam Rules")
                            }
                            OutlinedButton(onClick = { viewModel.clearNotificationLogs() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Clear Notification History")
                            }
                        }
                    }
                }

                "security" -> item {
                    var showPinDialog by remember { mutableStateOf(false) }
                    val bioSupported = remember { SecurityManager.canUseBiometrics(context) }
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsSwitchRow(
                                "Biometric App Lock",
                                if (bioSupported) "Fingerprint / Face unlock supported" else "No biometric hardware enrolled",
                                settings.biometricLockEnabled
                            ) { v ->
                                if (bioSupported) viewModel.updateSettings { it.copy(biometricLockEnabled = v) }
                            }
                            Button(onClick = { showPinDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (settings.appPinHash.isBlank()) "Set 4-Digit App PIN" else "Change App PIN")
                            }
                            if (settings.appPinHash.isNotBlank()) {
                                OutlinedButton(onClick = { viewModel.clearAppPin() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Disable App Lock")
                                }
                            }
                            if (settings.isAppLockConfigured) {
                                OutlinedButton(onClick = { viewModel.lockNow() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Lock Sonic SMS Now")
                                }
                            }
                        }
                    }
                    if (showPinDialog) {
                        var newPin by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showPinDialog = false },
                            title = { Text("Set 4-Digit PIN") },
                            text = {
                                OutlinedTextField(
                                    value = newPin,
                                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) newPin = it },
                                    label = { Text("4-digit PIN") },
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    if (newPin.length == 4) {
                                        viewModel.setAppPin(newPin)
                                        showPinDialog = false
                                    }
                                }) { Text("Save PIN") }
                            },
                            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
                        )
                    }
                }

                "backup" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { backupExportLauncher.launch("sonic_sms_backup.json") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Export Full SMS & Rules Backup (.json)")
                            }
                            OutlinedButton(
                                onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Restore from Backup File")
                            }
                            OutlinedButton(
                                onClick = { viewModel.syncDeviceSmsNow() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sync Existing Android SMS Inbox")
                            }
                        }
                    }
                }

                "storage" -> item {
                    var confirmClearAll by remember { mutableStateOf(false) }
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Messages stored locally: $totalMsgs", color = sonic.onSurface)
                            Text("OTP records: $otpCount • Flagged Spam: $spamCount", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                            OutlinedButton(onClick = { viewModel.deleteExpiredOtpsNow() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Delete Old OTP Messages")
                            }
                            OutlinedButton(onClick = { viewModel.runCacheCleanup() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Run Cache & Log Cleanup")
                            }
                            Button(
                                onClick = { confirmClearAll = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Delete All Local App Data", color = Color.White)
                            }
                        }
                    }
                    if (confirmClearAll) {
                        AlertDialog(
                            onDismissRequest = { confirmClearAll = false },
                            title = { Text("Delete All Local Messages?") },
                            text = { Text("This clears all messages and intelligence stored inside Sonic SMS's local database.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.clearAllLocalMessages()
                                    viewModel.clearLocalIntelligenceData()
                                    confirmClearAll = false
                                }) { Text("Delete", color = Color(0xFFEF4444)) }
                            },
                            dismissButton = { TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") } }
                        )
                    }
                }

                "performance" -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassSurface {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SettingsSwitchRow(
                                    "Low Performance Mode",
                                    "Disables blur, heavy drop shadows, and transitions for 4GB RAM devices.",
                                    settings.lowPerformanceMode
                                ) { v -> viewModel.updateSettings { it.copy(lowPerformanceMode = v) } }
                                SettingsSwitchRow("Automatic Cache Cleanup", null, settings.autoCacheCleanupEnabled) { v ->
                                    viewModel.updateSettings { it.copy(autoCacheCleanupEnabled = v) }
                                }
                                Text("Inbox Page Size (${settings.paginationPageSize} conversations)", fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(25, 40, 60, 100)) { size ->
                                        FilterChip(
                                            selected = settings.paginationPageSize == size,
                                            onClick = { viewModel.updateSettings { it.copy(paginationPageSize = size) } },
                                            label = { Text("$size") }
                                        )
                                    }
                                }
                            }
                        }
                        PerformanceDiagnosticsCard(viewModel = viewModel)
                    }
                }

                "permissions" -> item {
                    val permList = buildList {
                        add("Receive SMS" to Manifest.permission.RECEIVE_SMS)
                        add("Read SMS" to Manifest.permission.READ_SMS)
                        add("Send SMS" to Manifest.permission.SEND_SMS)
                        add("Read Contacts" to Manifest.permission.READ_CONTACTS)
                        add("Dual SIM / Phone State" to Manifest.permission.READ_PHONE_STATE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add("Post Notifications" to Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Default SMS Role: ${if (isDefaultSms) "Active" else "Not Default"}",
                                fontWeight = FontWeight.Bold,
                                color = if (isDefaultSms) Color(0xFF10B981) else sonic.primary
                            )
                            if (!isDefaultSms) {
                                Button(onClick = {
                                    DefaultSmsHelper.createRequestDefaultSmsIntent(context)?.let { roleLauncher.launch(it) }
                                }) {
                                    Text("Set Sonic SMS as Default")
                                }
                            }
                            permList.forEach { (label, perm) ->
                                val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = sonic.onSurface)
                                    Text(
                                        text = if (granted) "Granted" else "Denied",
                                        color = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open App System Permissions")
                            }
                        }
                    }
                }

                "about" -> item {
                    LiquidGlassSurface {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sonic SMS", style = MaterialTheme.typography.headlineMedium, color = sonic.primary)
                            Text("Version 1.0 • Lightweight Native Kotlin + Jetpack Compose", color = sonic.onSurface)
                            Text(
                                "Built with offline-first Room SQLite storage, local OTP disambiguation, heuristic phishing & URL shield, IF/ELSE visual automation, and validated .smsTheme JSON theming.",
                                color = sonic.onSurfaceMuted,
                                fontSize = 13.sp
                            )
                            Text(
                                "Privacy First: Your SMS messages stay on your device. No SMS content is ever uploaded or executed from themes.",
                                color = Color(0xFF10B981),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
