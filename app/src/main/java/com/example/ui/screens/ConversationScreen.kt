package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.MessageEntity
import com.example.domain.spam.SpamDetector
import com.example.ui.theme.CategoryIconMapper
import com.example.ui.theme.ContactAvatarBadge
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.SonicViewModel
import org.json.JSONArray

@Composable
fun ConversationScreen(
    threadId: Long,
    viewModel: SonicViewModel,
    onBack: () -> Unit,
    onForwardToCompose: (String) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val conversation by viewModel.observeConversation(threadId).collectAsStateWithLifecycle(initialValue = null)
    val messages by viewModel.observeMessagesForThread(threadId).collectAsStateWithLifecycle(initialValue = emptyList())
    val threadLimit by viewModel.threadMessageLimit.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()

    var draftInput by remember(threadId) { mutableStateOf("") }
    var initializedDraft by remember(threadId) { mutableStateOf(false) }
    var selectedSimSlot by remember { mutableIntStateOf(settings.defaultSimSlot) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCategoryPickerForMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var showThreadCategoryPicker by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showConfirmSendDialog by remember { mutableStateOf(false) }
    var linkWarningUrl by remember { mutableStateOf<String?>(null) }
    var activeMessageMenu by remember { mutableStateOf<MessageEntity?>(null) }
    val selectedMessageIds = remember { mutableStateListOf<Long>() }

    LaunchedEffect(threadId) {
        viewModel.resetThreadPagination()
    }

    LaunchedEffect(threadId, settings.markReadOnOpen) {
        if (settings.markReadOnOpen) {
            viewModel.markThreadRead(threadId)
        }
    }

    LaunchedEffect(conversation?.draftText) {
        if (!initializedDraft && conversation != null) {
            draftInput = conversation?.draftText.orEmpty()
            initializedDraft = true
        }
    }

    DisposableEffect(threadId) {
        onDispose {
            conversation?.let { conv ->
                viewModel.saveDraft(threadId, conv.address, draftInput)
            }
        }
    }

    val conv = conversation
    val currentCategory = categories.firstOrNull { it.id == conv?.categoryId }
    val catColor = parseHexColor(
        currentCategory?.let { sonic.config.categoryColorOverrides[it.id] ?: it.colorHex } ?: "#38BDF8",
        sonic.primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 780.dp)
            .padding(horizontal = 10.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top Liquid Glass Conversation Header
        LiquidGlassSurface(cornerRadius = 24.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("conv_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = sonic.onSurface)
                }

                ContactAvatarBadge(
                    name = conv?.displayName ?: "SMS",
                    accentColor = catColor,
                    isBlocked = conv?.isBlocked == true,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conv?.displayName ?: "Conversation",
                        style = MaterialTheme.typography.titleMedium,
                        color = sonic.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = conv?.address ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = sonic.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentCategory != null) {
                            GlassBadgeChip(
                                text = currentCategory.name,
                                color = catColor,
                                modifier = Modifier.clickable { showThreadCategoryPicker = true }
                            )
                        }
                    }
                }

                if (selectedMessageIds.isNotEmpty()) {
                    IconButton(onClick = {
                        viewModel.bulkDeleteMessages(selectedMessageIds.toList())
                        selectedMessageIds.clear()
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete selected", tint = Color(0xFFEF4444))
                    }
                    IconButton(onClick = { selectedMessageIds.clear() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel selection", tint = sonic.onSurface)
                    }
                } else {
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Conversation actions", tint = sonic.onSurface)
                        }
                        DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                            conv?.let { c ->
                                DropdownMenuItem(
                                    text = { Text(if (c.isPinned) "Unpin" else "Pin conversation") },
                                    leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                                    onClick = { viewModel.togglePinned(c); showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (c.isImportant) "Remove Important" else "Mark Important") },
                                    leadingIcon = { Icon(Icons.Filled.Star, null) },
                                    onClick = { viewModel.toggleImportant(c); showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Mark as Unread") },
                                    leadingIcon = { Icon(Icons.Filled.NotificationsOff, null) },
                                    onClick = { viewModel.markThreadUnread(c.threadId); showOverflowMenu = false; onBack() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Change Category") },
                                    leadingIcon = { Icon(Icons.Filled.Category, null) },
                                    onClick = { showThreadCategoryPicker = true; showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Contact Notification Settings") },
                                    leadingIcon = { Icon(Icons.Filled.NotificationsOff, null) },
                                    onClick = { showNotificationSettingsDialog = true; showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (c.isPrivateVault) "Remove from Private Vault" else "Move to Private Vault") },
                                    leadingIcon = { Icon(Icons.Filled.Lock, null) },
                                    onClick = { viewModel.togglePrivateVault(c); showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (c.isArchived) "Unarchive" else "Archive") },
                                    leadingIcon = { Icon(Icons.Filled.Archive, null) },
                                    onClick = { viewModel.toggleArchived(c); showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (c.isBlocked) "Unblock Sender" else "Block Sender") },
                                    leadingIcon = { Icon(Icons.Filled.Block, null) },
                                    onClick = { viewModel.blockSender(c.threadId, c.address, !c.isBlocked); showOverflowMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Conversation") },
                                    leadingIcon = { Icon(Icons.Filled.Share, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.exportConversation(c.threadId) { intent -> context.startActivity(intent) }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Conversation", color = Color(0xFFEF4444)) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Color(0xFFEF4444)) },
                                    onClick = {
                                        viewModel.deleteConversation(c.threadId)
                                        showOverflowMenu = false
                                        onBack()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Message List
        LazyColumn(
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(sonic.config.bubbleSpacingDp.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isSelected = selectedMessageIds.contains(msg.id)
                MessageBubbleItem(
                    message = msg,
                    isSelected = isSelected,
                    is24h = settings.timestampFormat24h,
                    onCopyOtp = { code -> viewModel.copyText("OTP Code", code) },
                    onWarningUrlClick = { url -> linkWarningUrl = url },
                    onClick = {
                        if (selectedMessageIds.isNotEmpty()) {
                            if (isSelected) selectedMessageIds.remove(msg.id) else selectedMessageIds.add(msg.id)
                        } else {
                            activeMessageMenu = msg
                        }
                    },
                    onLongClick = {
                        if (isSelected) selectedMessageIds.remove(msg.id) else selectedMessageIds.add(msg.id)
                    }
                )
            }
            if (messages.size >= threadLimit) {
                item(key = "load_older_messages") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.loadMoreMessagesForThread() }) {
                            Text("Load Earlier Messages (+60)")
                        }
                    }
                }
            }
        }

        // Quick Reply Chips
        val quickReplies = templates.filter { it.isQuickReply }
        if (quickReplies.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                items(quickReplies, key = { it.id }) { tpl ->
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        onClick = { draftInput = if (draftInput.isBlank()) tpl.body else "$draftInput ${tpl.body}" }
                    ) {
                        Text(
                            text = tpl.title,
                            color = sonic.primary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Composer Bar
        LiquidGlassSurface(cornerRadius = 24.dp, modifier = Modifier.padding(bottom = 8.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                if (activeSims.size > 1) {
                    IconButton(onClick = {
                        val nextIdx = (activeSims.indexOfFirst { it.slotIndex == selectedSimSlot } + 1) % activeSims.size
                        selectedSimSlot = activeSims[nextIdx].slotIndex
                    }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.SimCard, contentDescription = "Switch SIM", tint = sonic.primary, modifier = Modifier.size(18.dp))
                            Text("S${(selectedSimSlot.coerceAtLeast(0)) + 1}", fontSize = 9.sp, color = sonic.primary)
                        }
                    }
                }

                IconButton(onClick = { showScheduleDialog = true }) {
                    Icon(Icons.Filled.Schedule, contentDescription = "Schedule SMS", tint = sonic.onSurfaceMuted)
                }

                OutlinedTextField(
                    value = draftInput,
                    onValueChange = { draftInput = it },
                    placeholder = { Text("Text message", color = sonic.onSurfaceMuted) },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = sonic.onSurface,
                        unfocusedTextColor = sonic.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_input")
                )

                IconButton(
                    onClick = {
                        if (draftInput.isNotBlank() && conv != null) {
                            if (settings.confirmBeforeSend) {
                                showConfirmSendDialog = true
                            } else {
                                viewModel.sendSms(conv.address, draftInput, selectedSimSlot, conv.threadId) {
                                    draftInput = ""
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (draftInput.isNotBlank()) sonic.primary else sonic.glassSurface)
                        .testTag("send_sms_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send SMS",
                        tint = if (draftInput.isNotBlank()) Color(0xFF04101A) else sonic.onSurfaceMuted
                    )
                }
            }
        }
    }

    // Message Action Dialog
    activeMessageMenu?.let { msg ->
        AlertDialog(
            onDismissRequest = { activeMessageMenu = null },
            title = { Text("Message Options") },
            text = {
                Column {
                    TextButton(onClick = {
                        viewModel.copyText("Message", msg.body)
                        activeMessageMenu = null
                    }) {
                        Icon(Icons.Filled.ContentCopy, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Message")
                    }
                    TextButton(onClick = {
                        activeMessageMenu = null
                        onForwardToCompose(msg.body)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Forward, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Forward Message")
                    }
                    TextButton(onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, msg.body)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share SMS"))
                        activeMessageMenu = null
                    }) {
                        Icon(Icons.Filled.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share Message")
                    }
                    TextButton(onClick = {
                        viewModel.setMessageImportant(msg.id, !msg.isImportant)
                        activeMessageMenu = null
                    }) {
                        Icon(Icons.Filled.Star, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (msg.isImportant) "Remove Important" else "Mark Important")
                    }
                    TextButton(onClick = {
                        showCategoryPickerForMessage = msg
                        activeMessageMenu = null
                    }) {
                        Icon(Icons.Filled.Category, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Change Category")
                    }
                    TextButton(onClick = {
                        viewModel.bulkDeleteMessages(listOf(msg.id))
                        activeMessageMenu = null
                    }) {
                        Icon(Icons.Filled.Delete, null, tint = Color(0xFFEF4444))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Message", color = Color(0xFFEF4444))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeMessageMenu = null }) { Text("Close") }
            }
        )
    }

    // Category Picker Dialog (Message or Thread)
    if (showThreadCategoryPicker || showCategoryPickerForMessage != null) {
        CategoryPickerDialog(
            categories = categories.filter { it.isEnabled },
            onSelect = { chosen ->
                showCategoryPickerForMessage?.let { m ->
                    viewModel.setMessageCategory(m.id, chosen.id)
                } ?: conv?.let { c ->
                    viewModel.setConversationCategory(c.threadId, chosen.id)
                }
                showThreadCategoryPicker = false
                showCategoryPickerForMessage = null
            },
            onDismiss = {
                showThreadCategoryPicker = false
                showCategoryPickerForMessage = null
            }
        )
    }

    // Contact-specific Notification Override Dialog
    if (showNotificationSettingsDialog && conv != null) {
        var muted by remember { mutableStateOf(conv.customNotificationsMuted) }
        var sound by remember { mutableStateOf(conv.customSoundUri ?: "default") }
        AlertDialog(
            onDismissRequest = { showNotificationSettingsDialog = false },
            title = { Text("Notifications for ${conv.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mute notifications")
                        Switch(checked = muted, onCheckedChange = { muted = it })
                    }
                    OutlinedTextField(
                        value = sound,
                        onValueChange = { sound = it },
                        label = { Text("Custom sound (default or URI)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateContactNotificationSettings(conv.threadId, sound.ifBlank { null }, muted)
                    showNotificationSettingsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationSettingsDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Schedule SMS Dialog
    if (showScheduleDialog && conv != null) {
        ScheduleDelayDialog(
            onSchedule = { delayMinutes ->
                if (draftInput.isNotBlank()) {
                    viewModel.scheduleSms(
                        address = conv.address,
                        body = draftInput,
                        triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L,
                        simSlot = selectedSimSlot
                    )
                    draftInput = ""
                }
                showScheduleDialog = false
            },
            onDismiss = { showScheduleDialog = false }
        )
    }

    // Confirm Send Dialog
    if (showConfirmSendDialog && conv != null) {
        AlertDialog(
            onDismissRequest = { showConfirmSendDialog = false },
            title = { Text("Send SMS?") },
            text = { Text("Send to ${conv.displayName}:\n\n\"$draftInput\"") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.sendSms(conv.address, draftInput, selectedSimSlot, conv.threadId) {
                        draftInput = ""
                    }
                    showConfirmSendDialog = false
                }) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSendDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Safe Link Warning Dialog (never auto-opens suspicious links)
    linkWarningUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { linkWarningUrl = null },
            icon = { Icon(Icons.Filled.Warning, null, tint = Color(0xFFF97316)) },
            title = { Text("External Link Caution") },
            text = {
                Text("This message contains a link:\n\n$url\n\nDo not open links from unknown senders unless you have verified the domain.")
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val normalized = if (url.startsWith("http")) url else "https://$url"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                    }
                    linkWarningUrl = null
                }) { Text("Open in Browser", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { linkWarningUrl = null }) { Text("Stay Safe") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: MessageEntity,
    isSelected: Boolean,
    is24h: Boolean,
    onCopyOtp: (String) -> Unit,
    onWarningUrlClick: (String) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val cfg = sonic.config
    val isSent = message.boxType == MessageEntity.BOX_SENT || message.boxType == MessageEntity.BOX_OUTBOX
    val r = cfg.bubbleRadiusDp.dp
    val bubbleShape = when (cfg.bubbleShape) {
        "pill" -> RoundedCornerShape(28.dp)
        "sharp" -> RoundedCornerShape(6.dp)
        "rounded" -> RoundedCornerShape(r)
        else -> if (isSent) RoundedCornerShape(r, r, 4.dp, r) else RoundedCornerShape(r, r, r, 4.dp)
    }

    val bubbleColor = if (isSent) sonic.sentBubble else sonic.receivedBubble
    val textColor = if (isSent) Color.White else sonic.onSurface
    val reasons = remember(message.spamReasonsJson) {
        runCatching {
            val arr = JSONArray(message.spamReasonsJson)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }
    val urls = remember(message.body) { SpamDetector.extractUrls(message.body) }
    var showReasons by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = if (isSent) Alignment.End else Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Surface(
            color = if (isSelected) sonic.primary.copy(alpha = 0.35f) else bubbleColor,
            shape = bubbleShape,
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 0.8.dp,
                color = if (message.isSpam) Color(0xFFEF4444).copy(alpha = 0.7f) else sonic.glassBorder
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.isSpam || reasons.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { showReasons = !showReasons }
                            .padding(bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (message.isSpam) Color(0xFFEF4444) else Color(0xFFF59E0B),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (message.isSpam) "Flagged as Spam (${message.spamScore}%)" else "Potentially Suspicious • Why?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (message.isSpam) Color(0xFFFCA5A5) else Color(0xFFFBBF24)
                        )
                    }
                    if (showReasons && reasons.isNotEmpty()) {
                        Column(modifier = Modifier.padding(bottom = 6.dp)) {
                            reasons.forEach { reason ->
                                Text("• $reason", fontSize = 11.sp, color = textColor.copy(alpha = 0.85f))
                            }
                        }
                    }
                }

                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )

                // Safe URL action pill (links are never auto-opened)
                if (urls.isNotEmpty() && !isSent) {
                    Spacer(Modifier.height(6.dp))
                    urls.take(2).forEach { url ->
                        OutlinedButton(
                            onClick = { onWarningUrlClick(url) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Inspect Link Safely", fontSize = 11.sp)
                        }
                    }
                }

                // Inline 1-Tap Copy OTP Chip
                if (message.isOtp && !message.otpCode.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = sonic.primary.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, sonic.primary),
                        modifier = Modifier
                            .clickable { onCopyOtp(message.otpCode) }
                            .testTag("bubble_copy_otp_${message.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Copy OTP ${message.otpCode}",
                                color = sonic.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (cfg.timestampPosition == "inline") {
                    Spacer(Modifier.height(4.dp))
                    MessageMetaRow(message, isSent, is24h, cfg.showReadIndicators, textColor.copy(alpha = 0.72f))
                }
            }
        }

        if (cfg.timestampPosition == "below") {
            Spacer(Modifier.height(2.dp))
            MessageMetaRow(message, isSent, is24h, cfg.showReadIndicators, sonic.onSurfaceMuted)
        }
    }
}

@Composable
private fun MessageMetaRow(
    message: MessageEntity,
    isSent: Boolean,
    is24h: Boolean,
    showReadIndicators: Boolean,
    color: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (message.isImportant) {
            Icon(Icons.Filled.Star, contentDescription = "Important", tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
        }
        if (message.simSlot >= 0) {
            Text("SIM ${message.simSlot + 1}", fontSize = 10.sp, color = color)
        }
        Text(formatTimestamp(message.timestamp, is24h), style = MaterialTheme.typography.labelSmall, color = color)
        if (isSent && showReadIndicators) {
            val icon = when (message.deliveryStatus) {
                MessageEntity.DELIVERY_DELIVERED -> Icons.Filled.DoneAll
                MessageEntity.DELIVERY_FAILED -> Icons.Filled.ErrorOutline
                else -> Icons.Filled.Check
            }
            val tint = if (message.deliveryStatus == MessageEntity.DELIVERY_FAILED) Color(0xFFEF4444) else color
            Icon(icon, contentDescription = "Delivery status", tint = tint, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
fun CategoryPickerDialog(
    categories: List<CategoryEntity>,
    onSelect: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Category") },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp)) {
                items(categories, key = { it.id }) { cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(cat) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
                        Icon(
                            CategoryIconMapper.iconForKey(cat.iconKey),
                            contentDescription = null,
                            tint = parseHexColor(cat.colorHex, Color.Cyan),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(cat.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ScheduleDelayDialog(
    onSchedule: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(5 to "In 5 minutes", 15 to "In 15 minutes", 60 to "In 1 hour", 480 to "In 8 hours", 1440 to "Tomorrow")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule SMS") },
        text = {
            Column {
                options.forEach { (mins, label) ->
                    TextButton(onClick = { onSchedule(mins) }, modifier = Modifier.fillMaxWidth()) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
