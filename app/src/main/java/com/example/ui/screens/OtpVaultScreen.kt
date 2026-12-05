package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MessageEntity
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel
import kotlinx.coroutines.delay

@Composable
fun OtpVaultScreen(
    viewModel: SonicViewModel,
    onOpenConversation: (Long) -> Unit
) {
    val sonic = LocalSonicTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val otpMessages by viewModel.otpMessages.collectAsStateWithLifecycle()
    val searchQuery by viewModel.otpSearchQuery.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("OTP Vault", style = MaterialTheme.typography.headlineMedium, color = sonic.onSurface)
                    Text("${otpMessages.size} verification codes extracted", style = MaterialTheme.typography.labelSmall, color = sonic.primary)
                }
                Row {
                    IconButton(onClick = {
                        viewModel.updateSettings { it.copy(otpMaskCodeInList = !it.otpMaskCodeInList) }
                    }) {
                        Icon(
                            imageVector = if (settings.otpMaskCodeInList) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle OTP visibility",
                            tint = sonic.primary
                        )
                    }
                    IconButton(onClick = { viewModel.deleteExpiredOtpsNow() }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clean old OTPs", tint = sonic.onSurface)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick OTP Engine Controls
            LiquidGlassSurface(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Copy OTP to Clipboard", fontWeight = FontWeight.SemiBold, color = sonic.onSurface, fontSize = 14.sp)
                        Text(
                            text = if (settings.otpAutoCopy) "Automatically copies incoming codes" else "Tap Copy button on OTP card or notification",
                            color = sonic.onSurfaceMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.otpAutoCopy,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(otpAutoCopy = enabled) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LiquidGlassSurface(cornerRadius = 20.dp) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateOtpSearchQuery(it) },
                    placeholder = { Text("Search OTP code, service, or sender...", color = sonic.onSurfaceMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = sonic.primary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateOtpSearchQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = sonic.onSurfaceMuted)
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
                    modifier = Modifier.fillMaxWidth().testTag("otp_search_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 100.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (otpMessages.isEmpty()) {
                    item {
                        EmptyFolderCard(
                            title = "No OTP Codes Yet",
                            subtitle = "Incoming verification codes are automatically detected, extracted, and organized here."
                        )
                    }
                } else {
                    items(otpMessages, key = { it.id }) { msg ->
                        OtpCard(
                            message = msg,
                            nowMillis = nowMillis,
                            maskCode = settings.otpMaskCodeInList,
                            is24h = settings.timestampFormat24h,
                            onCopy = {
                                msg.otpCode?.let { viewModel.copyText("OTP Code", it) }
                            },
                            onOpenSms = { onOpenConversation(msg.threadId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpCard(
    message: MessageEntity,
    nowMillis: Long,
    maskCode: Boolean,
    is24h: Boolean,
    onCopy: () -> Unit,
    onOpenSms: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val expiresAt = message.otpExpiresAt ?: (message.timestamp + 10 * 60_000L)
    val remainingSec = ((expiresAt - nowMillis) / 1000L).coerceAtLeast(0L)
    val isExpired = remainingSec == 0L
    val code = message.otpCode.orEmpty()
    val shownCode = if (maskCode && code.length > 2) {
        "•".repeat(code.length - 2) + code.takeLast(2)
    } else {
        code
    }

    LiquidGlassSurface(isHighlighted = !isExpired) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = sonic.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message.otpIssuer?.ifBlank { message.address } ?: message.address,
                        style = MaterialTheme.typography.titleMedium,
                        color = sonic.onSurface
                    )
                }
                GlassBadgeChip(
                    text = if (isExpired) "Expired" else String.format("%02d:%02d", remainingSec / 60, remainingSec % 60),
                    color = if (isExpired) sonic.onSurfaceMuted else Color(0xFF10B981),
                    icon = Icons.Filled.Timer
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = sonic.primary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, sonic.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shownCode,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.sp,
                        color = sonic.primary
                    )
                    Button(
                        onClick = onCopy,
                        colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("copy_otp_btn_${message.id}")
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, tint = Color(0xFF04101A), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = message.body,
                style = MaterialTheme.typography.bodyMedium,
                color = sonic.onSurfaceMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${message.address} • ${formatTimestamp(message.timestamp, is24h)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = sonic.onSurfaceMuted
                )
                OutlinedButton(
                    onClick = onOpenSms,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open SMS", fontSize = 11.sp)
                }
            }
        }
    }
}
