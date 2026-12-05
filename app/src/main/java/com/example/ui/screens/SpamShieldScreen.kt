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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.category.DefaultCategories
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel
import org.json.JSONArray

@Composable
fun SpamShieldScreen(
    viewModel: SonicViewModel,
    onOpenConversation: (Long) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val spamMessages by viewModel.spamMessages.collectAsStateWithLifecycle()
    val blockedConversations by viewModel.observeBlockedConversations().collectAsStateWithLifecycle(initialValue = emptyList())
    val spamRules by viewModel.spamRules.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Flagged, 1 = Rules, 2 = Blocked
    var showAddRuleDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Spam Shield", style = MaterialTheme.typography.headlineMedium, color = sonic.onSurface)
                    Text("Offline-first heuristic & rule protection", style = MaterialTheme.typography.labelSmall, color = sonic.primary)
                }
                Button(
                    onClick = { showAddRuleDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_spam_rule_btn")
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color(0xFF04101A), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rule", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Flagged (${spamMessages.size})") }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Rules (${spamRules.size})") }
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Blocked (${blockedConversations.size})") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 100.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> {
                        if (spamMessages.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = "No Spam Flagged",
                                    subtitle = "Suspicious links, phishing lures, and blocked senders appear here with full detection explanations."
                                )
                            }
                        } else {
                            items(spamMessages, key = { it.id }) { msg ->
                                val reasons = remember(msg.spamReasonsJson) {
                                    runCatching {
                                        val arr = JSONArray(msg.spamReasonsJson)
                                        (0 until arr.length()).map { arr.getString(it) }
                                    }.getOrDefault(emptyList())
                                }
                                LiquidGlassSurface(onClick = { onOpenConversation(msg.threadId) }) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(msg.address, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                            GlassBadgeChip(
                                                text = "Risk ${msg.spamScore}%",
                                                color = Color(0xFFEF4444),
                                                icon = Icons.Filled.Warning
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(msg.body, color = sonic.onSurfaceMuted, fontSize = 13.sp)
                                        if (reasons.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text("Why it was flagged:", fontWeight = FontWeight.SemiBold, color = Color(0xFFFBBF24), fontSize = 12.sp)
                                            reasons.forEach { reason ->
                                                Text("• $reason", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = {
                                                viewModel.addSpamRule("ALLOWED_SENDER", msg.address, "Marked safe by user")
                                                viewModel.setMessageCategory(msg.id, DefaultCategories.PERSONAL)
                                            }) {
                                                Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Trust Sender", fontSize = 12.sp)
                                            }
                                            OutlinedButton(onClick = {
                                                viewModel.blockSender(msg.threadId, msg.address, true)
                                            }) {
                                                Icon(Icons.Filled.Block, null, modifier = Modifier.size(15.dp), tint = Color(0xFFEF4444))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Block", fontSize = 12.sp, color = Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (spamRules.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = "No Custom Rules Yet",
                                    subtitle = "Add blocked keywords, allowed senders, blocked numbers, or regex patterns."
                                )
                            }
                        } else {
                            items(spamRules, key = { it.id }) { rule ->
                                LiquidGlassSurface {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Shield, null, tint = sonic.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rule.pattern, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                            Text(
                                                "${rule.ruleType.replace('_', ' ')} ${if (rule.description.isNotBlank()) "• ${rule.description}" else ""}",
                                                color = sonic.onSurfaceMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Switch(checked = rule.isEnabled, onCheckedChange = { viewModel.toggleSpamRule(rule) })
                                        IconButton(onClick = { viewModel.deleteSpamRule(rule.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete rule", tint = Color(0xFFEF4444))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (blockedConversations.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = "No Blocked Senders",
                                    subtitle = "Senders you block appear here and can be unblocked anytime."
                                )
                            }
                        } else {
                            items(blockedConversations, key = { it.threadId }) { conv ->
                                LiquidGlassSurface {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(conv.displayName, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                            Text(conv.address, color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                        }
                                        OutlinedButton(onClick = { viewModel.blockSender(conv.threadId, conv.address, false) }) {
                                            Text("Unblock")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        AddSpamRuleDialog(
            onSave = { type, pattern, desc ->
                viewModel.addSpamRule(type, pattern, desc)
                showAddRuleDialog = false
            },
            onDismiss = { showAddRuleDialog = false }
        )
    }
}

@Composable
private fun SonicViewModel.observeBlockedConversations() = smsRepo.observeBlockedConversations()

@Composable
private fun AddSpamRuleDialog(
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val types = listOf(
        "BLOCKED_KEYWORD" to "Blocked Keyword",
        "BLOCKED_SENDER" to "Blocked Sender",
        "ALLOWED_SENDER" to "Allowed Sender",
        "CUSTOM_REGEX" to "Custom Regex"
    )
    var selectedType by remember { mutableStateOf("BLOCKED_KEYWORD") }
    var pattern by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Spam Protection Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(types) { (key, label) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { selectedType = key },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Pattern / Number / Keyword") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("spam_rule_pattern_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (pattern.isNotBlank()) onSave(selectedType, pattern, description) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
