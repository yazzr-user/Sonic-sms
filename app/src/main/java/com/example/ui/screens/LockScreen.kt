package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.SecurityManager
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme

@Composable
fun LockScreen(
    biometricEnabled: Boolean,
    hasPin: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit
) {
    val sonic = LocalSonicTheme.current
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val triggerBiometric = {
        val activity = context as? FragmentActivity
        if (activity != null && SecurityManager.canUseBiometrics(context)) {
            SecurityManager.showBiometricPrompt(
                activity = activity,
                onSuccess = onBiometricSuccess,
                onError = { errorText = it }
            )
        }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) triggerBiometric()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = sonic.primary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sonic SMS Locked",
                    style = MaterialTheme.typography.titleLarge,
                    color = sonic.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (hasPin) "Enter your PIN or verify with biometrics" else "Verify with biometrics to continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sonic.onSurfaceMuted
                )
                Spacer(modifier = Modifier.height(20.dp))

                if (hasPin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(4) { idx ->
                            val filled = idx < pinInput.length
                            LiquidGlassSurface(
                                cornerRadius = 12.dp,
                                isHighlighted = filled,
                                modifier = Modifier.size(18.dp)
                            ) {}
                        }
                    }
                    errorText?.let {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = it, color = Color(0xFFEF4444), fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BIO", "0", "DEL")
                    )
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        OutlinedButton(
                                            onClick = { if (biometricEnabled) triggerBiometric() },
                                            enabled = biometricEnabled,
                                            shape = CircleShape,
                                            modifier = Modifier.size(64.dp)
                                        ) {
                                            Icon(Icons.Filled.Fingerprint, contentDescription = "Biometric unlock")
                                        }
                                    }
                                    "DEL" -> {
                                        OutlinedButton(
                                            onClick = {
                                                if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.size(64.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete digit")
                                        }
                                    }
                                    else -> {
                                        Button(
                                            onClick = {
                                                errorText = null
                                                if (pinInput.length < 4) {
                                                    pinInput += key
                                                    if (pinInput.length == 4) {
                                                        if (!onVerifyPin(pinInput)) {
                                                            errorText = "Incorrect PIN"
                                                            pinInput = ""
                                                        }
                                                    }
                                                }
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = sonic.primary.copy(alpha = 0.22f),
                                                contentColor = sonic.onSurface
                                            ),
                                            modifier = Modifier
                                                .size(64.dp)
                                                .testTag("pin_key_$key")
                                        ) {
                                            Text(text = key, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (biometricEnabled) {
                    Button(
                        onClick = triggerBiometric,
                        modifier = Modifier.fillMaxWidth().testTag("biometric_unlock_button")
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Unlock with Biometrics")
                    }
                }
            }
        }
    }
}
