package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.sms.DefaultSmsHelper
import com.example.ui.theme.CategoryIconMapper
import com.example.ui.theme.ContactAvatarBadge
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.InboxFolder
import com.example.ui.viewmodel.SonicViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun InboxScreen(
    viewModel: SonicViewModel,
    onOpenConversation: (Long) -> Unit,
    onOpenCompose: (String?) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val folder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val conversations by viewModel.inboxConversations.collectAsStateWithLifecycle()
    val sentMessages by viewModel.sentMessages.collectAsStateWithLifecycle()
    val deletedMessages by viewModel.deletedMessages.collectAsStateWithLifecycle()
    val searchMatchingMessages by viewModel.searchMatchingMessages.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val isDefaultSms by viewModel.isDefaultSmsApp.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isPrivateVaultUnlocked.collectAsStateWithLifecycle()

    val selectedThreadIds = remember { mutableStateListOf<Long>() }
    var hasPermissions by remember { mutableStateOf(DefaultSmsHelper.hasSmsPermissions(context)) }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemState()
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermissions = DefaultSmsHelper.hasSmsPermissions(context)
        viewModel.refreshSystemState()
    }

    val requestNeededPermissions = {
        val perms = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
        }
        permLauncher.launch(perms.toTypedArray())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Glass Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sonic SMS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = sonic.onSurface
                    )
                    Text(
                        text = if (isDefaultSms) "Default SMS Handler Active" else "Smart Messaging & Shield",
                        style = MaterialTheme.typography.labelSmall,
                        color = sonic.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedThreadIds.isNotEmpty()) {
                        IconButton(onClick = {
                            selectedThreadIds.forEach { tid -> viewModel.deleteConversation(tid) }
                            selectedThreadIds.clear()
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Bulk delete", tint = Color(0xFFEF4444))
                        }
                        IconButton(onClick = {
                            selectedThreadIds.forEach { tid -> viewModel.markThreadRead(tid) }
                            selectedThreadIds.clear()
                        }) {
                            Icon(Icons.Filled.MarkEmailRead, contentDescription = "Mark selected read", tint = sonic.primary)
                        }
                        IconButton(onClick = { selectedThreadIds.clear() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = sonic.onSurface)
                        }
                    } else {
                        IconButton(
                            onClick = { viewModel.syncDeviceSmsNow() },
                            modifier = Modifier.testTag("sync_sms_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = "Sync device SMS", tint = sonic.primary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar (supports searching senders, numbers, and messages within selected category)
            LiquidGlassSurface(cornerRadius = 20.dp) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = if (selectedCategory == "all") "Search messages, names, numbers..."
                            else "Search in ${categories.firstOrNull { it.id == selectedCategory }?.name ?: selectedCategory}...",
                            color = sonic.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = sonic.primary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = sonic.onSurfaceMuted)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = sonic.onSurface,
                        unfocusedTextColor = sonic.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inbox_search_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Folder Switcher Row (Inbox, Sent, Drafts, Archived, Trash, Private, Blocked)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(InboxFolder.entries) { item ->
                    val selected = folder == item
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectFolder(item) },
                        label = { Text(item.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = sonic.primary.copy(alpha = 0.24f),
                            selectedLabelColor = sonic.primary,
                            labelColor = sonic.onSurfaceMuted
                        ),
                        modifier = Modifier.testTag("folder_chip_${item.name.lowercase()}")
                    )
                }
            }

            // Truecaller-style Smart Category Filter Bar
            if (settings.showCategoryBar && folder == InboxFolder.INBOX) {
                val visibleCategories = categories.filter { it.isEnabled && !it.isHidden }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    item {
                        val isAll = selectedCategory == "all"
                        CategoryPill(
                            label = "All",
                            count = null,
                            color = sonic.primary,
                            iconKey = "chat",
                            selected = isAll,
                            onClick = { viewModel.selectCategoryFilter("all") }
                        )
                    }
                    items(visibleCategories, key = { it.id }) { cat ->
                        val catColorHex = sonic.config.categoryColorOverrides[cat.id] ?: cat.colorHex
                        val catColor = parseHexColor(catColorHex, sonic.primary)
                        CategoryPill(
                            label = cat.name,
                            count = categoryCounts[cat.id],
                            color = catColor,
                            iconKey = cat.iconKey,
                            selected = selectedCategory == cat.id,
                            onClick = { viewModel.selectCategoryFilter(cat.id) }
                        )
                    }
                }
            }

            // Default SMS Role / Permission Banner if missing
            if (!isDefaultSms || !hasPermissions) {
                LiquidGlassSurface(
                    isHighlighted = true,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Enable Full SMS Protection",
                                fontWeight = FontWeight.Bold,
                                color = sonic.onSurface,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Grant SMS & notification permissions or set Sonic SMS as your default SMS app to intercept incoming OTPs, spam, and send messages directly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sonic.onSurfaceMuted,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!hasPermissions) {
                                Button(
                                    onClick = requestNeededPermissions,
                                    colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("grant_sms_permissions_btn")
                                ) {
                                    Text("Grant Permissions", fontSize = 12.sp, color = Color(0xFF04101A))
                                }
                            }
                            if (!isDefaultSms) {
                                OutlinedButton(
                                    onClick = {
                                        DefaultSmsHelper.createRequestDefaultSmsIntent(context)?.let {
                                            roleLauncher.launch(it)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("set_default_sms_btn")
                                ) {
                                    Text("Set Default SMS", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Private Vault Gate Check
            if (folder == InboxFolder.PRIVATE_VAULT && settings.privateVaultProtected && settings.isAppLockConfigured && !isVaultUnlocked) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiquidGlassSurface(modifier = Modifier.padding(16.dp)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Private Inbox Locked", fontWeight = FontWeight.Bold, color = sonic.onSurface)
                            Text("Lock the app in Settings or unlock with your configured PIN.", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { viewModel.lockNow() }) {
                                Text("Authenticate Now")
                            }
                        }
                    }
                }
            } else {
                // Content List
                val densitySpacing = when (sonic.config.conversationDensity) {
                    "compact" -> 5.dp
                    "spacious" -> 12.dp
                    else -> 8.dp
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(densitySpacing),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (folder == InboxFolder.SENT && searchQuery.isBlank()) {
                        if (sentMessages.isEmpty()) {
                            item { EmptyFolderCard("No sent messages yet", "Messages you send appear here with delivery status.") }
                        } else {
                            items(sentMessages, key = { it.id }) { msg ->
                                SentOrDeletedMessageCard(
                                    message = msg,
                                    is24h = settings.timestampFormat24h,
                                    onClick = { onOpenConversation(msg.threadId) }
                                )
                            }
                        }
                    } else if (folder == InboxFolder.DELETED && searchQuery.isBlank() && conversations.isEmpty() && deletedMessages.isEmpty()) {
                        item { EmptyFolderCard("Trash is empty", "Deleted conversations and messages can be restored here.") }
                    } else {
                        if (conversations.isEmpty() && searchMatchingMessages.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = if (searchQuery.isNotBlank()) "No results for \"$searchQuery\"" else "No conversations in ${folder.label}",
                                    subtitle = "Tap + to start a new message or sync your device SMS inbox."
                                )
                            }
                        } else {
                            items(conversations, key = { it.threadId }) { conv ->
                                val cat = categoryMap[conv.categoryId]
                                val catColor = parseHexColor(
                                    cat?.let { sonic.config.categoryColorOverrides[it.id] ?: it.colorHex } ?: "#38BDF8",
                                    sonic.primary
                                )
                                val isSelected = selectedThreadIds.contains(conv.threadId)

                                ConversationCardRow(
                                    conversation = conv,
                                    category = cat,
                                    categoryColor = catColor,
                                    showAvatar = settings.showContactAvatars,
                                    is24h = settings.timestampFormat24h,
                                    compact = sonic.config.compactMode || sonic.config.conversationDensity == "compact",
                                    isSelected = isSelected,
                                    onSwipeLeft = {
                                        when (settings.swipeLeftAction) {
                                            "delete" -> viewModel.deleteConversation(conv.threadId)
                                            "mark_read" -> viewModel.markThreadRead(conv.threadId)
                                            "pin" -> viewModel.togglePinned(conv)
                                            else -> viewModel.toggleArchived(conv)
                                        }
                                    },
                                    onSwipeRight = {
                                        when (settings.swipeRightAction) {
                                            "delete" -> viewModel.deleteConversation(conv.threadId)
                                            "archive" -> viewModel.toggleArchived(conv)
                                            "mark_read" -> viewModel.markThreadRead(conv.threadId)
                                            else -> viewModel.togglePinned(conv)
                                        }
                                    },
                                    onClick = {
                                        if (selectedThreadIds.isNotEmpty()) {
                                            if (isSelected) selectedThreadIds.remove(conv.threadId) else selectedThreadIds.add(conv.threadId)
                                        } else {
                                            onOpenConversation(conv.threadId)
                                        }
                                    },
                                    onLongClick = {
                                        if (isSelected) selectedThreadIds.remove(conv.threadId) else selectedThreadIds.add(conv.threadId)
                                    },
                                    onRestore = if (folder == InboxFolder.DELETED) {
                                        { viewModel.restoreConversation(conv.threadId) }
                                    } else null
                                )
                            }

                            if (searchQuery.isNotBlank() && searchMatchingMessages.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Matching Messages (${searchMatchingMessages.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = sonic.primary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }
                                items(searchMatchingMessages.take(25), key = { "search_${it.id}" }) { msg ->
                                    SentOrDeletedMessageCard(
                                        message = msg,
                                        is24h = settings.timestampFormat24h,
                                        onClick = { onOpenConversation(msg.threadId) }
                                    )
                                }
                            }

                            if (folder == InboxFolder.INBOX && searchQuery.isBlank() && conversations.size >= settings.paginationPageSize) {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        TextButton(onClick = { viewModel.loadMoreConversations() }) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Load Older Conversations")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Compose FAB
        FloatingActionButton(
            onClick = { onOpenCompose(null) },
            containerColor = sonic.primary,
            contentColor = Color(0xFF04101A),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 92.dp)
                .testTag("compose_fab")
        ) {
            Icon(Icons.Filled.Edit, contentDescription = "Compose new SMS")
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    count: Int?,
    color: Color,
    iconKey: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    LiquidGlassSurface(
        cornerRadius = 18.dp,
        isHighlighted = selected,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = CategoryIconMapper.iconForKey(iconKey),
                contentDescription = null,
                tint = if (selected) sonic.primary else color,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (count != null && count > 0) "$label ($count)" else label,
                color = if (selected) sonic.primary else sonic.onSurface,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationCardRow(
    conversation: ConversationEntity,
    category: CategoryEntity?,
    categoryColor: Color,
    showAvatar: Boolean,
    is24h: Boolean,
    compact: Boolean,
    isSelected: Boolean,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: (() -> Unit)?
) {
    val sonic = LocalSonicTheme.current
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val cardModifier = Modifier
        .fillMaxWidth()
        .offset { IntOffset(dragOffset.roundToInt(), 0) }
        .pointerInput(conversation.threadId) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (dragOffset < -140f) onSwipeLeft()
                    else if (dragOffset > 140f) onSwipeRight()
                    dragOffset = 0f
                },
                onDragCancel = { dragOffset = 0f },
                onHorizontalDrag = { _, dragAmount ->
                    dragOffset = (dragOffset + dragAmount).coerceIn(-220f, 220f)
                }
            )
        }
        .combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        .testTag("conversation_card_${conversation.threadId}")

    LiquidGlassSurface(
        isHighlighted = isSelected || conversation.unreadCount > 0,
        modifier = cardModifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp)
        ) {
            if (showAvatar) {
                Box {
                    ContactAvatarBadge(
                        name = conversation.displayName,
                        accentColor = categoryColor,
                        isBlocked = conversation.isBlocked,
                        size = if (compact) 40.dp else 46.dp
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = sonic.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.BottomEnd)
                                .background(sonic.background, CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (conversation.isPinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = sonic.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        if (conversation.isImportant) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Important",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = conversation.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = sonic.onSurface,
                            fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatTimestamp(conversation.lastTimestamp, is24h),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (conversation.unreadCount > 0) sonic.primary else sonic.onSurfaceMuted
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (!conversation.draftText.isNullOrBlank()) "Draft: ${conversation.draftText}" else conversation.snippet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (!conversation.draftText.isNullOrBlank()) Color(0xFFF59E0B)
                        else if (conversation.unreadCount > 0) sonic.onSurface
                        else sonic.onSurfaceMuted,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (conversation.unreadCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(sonic.primary)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = conversation.unreadCount.toString(),
                                color = Color(0xFF04101A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (!compact) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (category != null) {
                            GlassBadgeChip(
                                text = category.name,
                                color = categoryColor,
                                icon = CategoryIconMapper.iconForKey(category.iconKey)
                            )
                        }
                        if (conversation.isGroup) {
                            GlassBadgeChip(text = "Group", color = sonic.secondary)
                        }
                        if (onRestore != null) {
                            TextButton(
                                onClick = onRestore,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restore", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SentOrDeletedMessageCard(
    message: MessageEntity,
    is24h: Boolean,
    onClick: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    LiquidGlassSurface(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(message.address, fontWeight = FontWeight.SemiBold, color = sonic.onSurface)
                Text(formatTimestamp(message.timestamp, is24h), style = MaterialTheme.typography.labelSmall, color = sonic.onSurfaceMuted)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(message.body, color = sonic.onSurfaceMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun EmptyFolderCard(title: String, subtitle: String) {
    val sonic = LocalSonicTheme.current
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Message,
                contentDescription = null,
                tint = sonic.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = sonic.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = sonic.onSurfaceMuted)
        }
    }
}

private object TimestampFormatterCache {
    private val fmt24SameDay = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    private val fmt12SameDay = ThreadLocal.withInitial { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    private val fmt24Week = ThreadLocal.withInitial { SimpleDateFormat("EEE HH:mm", Locale.getDefault()) }
    private val fmt12Week = ThreadLocal.withInitial { SimpleDateFormat("EEE h:mm a", Locale.getDefault()) }
    private val fmtMonthDay = ThreadLocal.withInitial { SimpleDateFormat("MMM d", Locale.getDefault()) }

    fun format(timestamp: Long, is24h: Boolean): String {
        val diffDays = (System.currentTimeMillis() - timestamp) / (24 * 3600_000L)
        val df = when {
            diffDays < 1 -> if (is24h) fmt24SameDay.get() else fmt12SameDay.get()
            diffDays < 7 -> if (is24h) fmt24Week.get() else fmt12Week.get()
            else -> fmtMonthDay.get()
        }
        return df?.format(Date(timestamp)) ?: ""
    }
}

fun formatTimestamp(timestamp: Long, is24h: Boolean): String {
    return TimestampFormatterCache.format(timestamp, is24h)
}
