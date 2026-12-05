package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.ui.theme.ContactAvatarBadge
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun ComposeScreen(
    initialBody: String?,
    viewModel: SonicViewModel,
    onBack: () -> Unit,
    onConversationCreated: (Long) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.ensureContactsLoaded()
    }

    var recipientInput by remember { mutableStateOf("") }
    val selectedRecipients = remember { mutableStateListOf<String>() }
    var messageBody by remember { mutableStateOf(initialBody.orEmpty()) }
    var selectedSimSlot by remember { mutableIntStateOf(settings.defaultSimSlot) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    val filteredContacts = remember(recipientInput, contacts) {
        if (recipientInput.isBlank()) contacts.take(30)
        else contacts.filter {
            it.displayName.contains(recipientInput, ignoreCase = true) ||
                it.phoneNumber.contains(recipientInput, ignoreCase = true)
        }.take(30)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 760.dp)
            .padding(14.dp)
    ) {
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
                Text("New Message", style = MaterialTheme.typography.titleLarge, color = sonic.onSurface)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassSurface(cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = recipientInput,
                        onValueChange = { recipientInput = it },
                        label = { Text("Phone number or contact") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compose_recipient_input")
                    )
                    if (settings.groupSmsEnabled && recipientInput.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = {
                            if (recipientInput.isNotBlank() && !selectedRecipients.contains(recipientInput.trim())) {
                                selectedRecipients.add(recipientInput.trim())
                                recipientInput = ""
                            }
                        }) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = "Add to group", tint = sonic.primary)
                        }
                    }
                }

                if (selectedRecipients.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedRecipients) { num ->
                            GlassBadgeChip(
                                text = "$num ×",
                                color = sonic.primary,
                                modifier = Modifier.clickable { selectedRecipients.remove(num) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Contacts Picker
        if (filteredContacts.isNotEmpty()) {
            Text("Contacts", style = MaterialTheme.typography.labelMedium, color = sonic.primary)
            Spacer(modifier = Modifier.height(4.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredContacts, key = { it.phoneNumber }) { contact ->
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        onClick = {
                            if (selectedRecipients.isNotEmpty() || settings.groupSmsEnabled) {
                                if (!selectedRecipients.contains(contact.phoneNumber)) {
                                    selectedRecipients.add(contact.phoneNumber)
                                }
                                recipientInput = ""
                            } else {
                                recipientInput = contact.phoneNumber
                            }
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            ContactAvatarBadge(name = contact.displayName, accentColor = sonic.primary, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.displayName, color = sonic.onSurface, fontWeight = FontWeight.Medium)
                                Text(contact.phoneNumber, color = sonic.onSurfaceMuted, fontSize = 12.sp)
                            }
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = sonic.primary)
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Templates
        if (templates.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                items(templates, key = { it.id }) { tpl ->
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        onClick = { messageBody = if (messageBody.isBlank()) tpl.body else "$messageBody ${tpl.body}" }
                    ) {
                        Text(tpl.title, color = sonic.primary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }

        LiquidGlassSurface(cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (activeSims.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        items(activeSims) { sim ->
                            GlassBadgeChip(
                                text = "SIM ${sim.slotIndex + 1}: ${sim.displayName}",
                                color = if (selectedSimSlot == sim.slotIndex) sonic.primary else sonic.onSurfaceMuted,
                                modifier = Modifier.clickable { selectedSimSlot = sim.slotIndex }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    label = { Text("Message") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compose_body_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showScheduleDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Schedule, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Schedule")
                    }
                    Button(
                        onClick = {
                            val targets = (selectedRecipients + listOfNotNull(recipientInput.trim().takeIf { it.isNotBlank() })).distinct()
                            if (targets.size > 1) {
                                viewModel.sendGroupSms(targets, messageBody, selectedSimSlot, onConversationCreated)
                            } else if (targets.size == 1) {
                                viewModel.sendSms(targets.first(), messageBody, selectedSimSlot, onSent = onConversationCreated)
                            } else {
                                viewModel.showMessage("Enter a recipient first")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("compose_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color(0xFF04101A))
                        Spacer(Modifier.width(6.dp))
                        Text("Send SMS", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        ScheduleDelayDialog(
            onSchedule = { mins ->
                val target = selectedRecipients.firstOrNull() ?: recipientInput.trim()
                if (target.isNotBlank() && messageBody.isNotBlank()) {
                    viewModel.scheduleSms(target, messageBody, System.currentTimeMillis() + mins * 60_000L, selectedSimSlot)
                    onBack()
                } else {
                    viewModel.showMessage("Enter recipient and message to schedule")
                }
                showScheduleDialog = false
            },
            onDismiss = { showScheduleDialog = false }
        )
    }
}
