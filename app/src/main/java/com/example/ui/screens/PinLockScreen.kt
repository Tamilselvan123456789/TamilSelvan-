package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.security.PinSecurityManager
import com.example.ui.components.DegoBrandLogo
import com.example.ui.theme.LocalDegoColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PinLockScreen(
    isPinConfigured: Boolean,
    pinSecurity: PinSecurityManager,
    onSetupComplete: (pin: String, question: String, answer: String) -> Boolean,
    onVerifyPin: (pin: String) -> Boolean,
    onResetWithRecovery: (answer: String, newPin: String) -> Boolean,
    onResetFresh: () -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoverySetupDialog by remember { mutableStateOf(false) }
    var pendingSetupPin by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }

    fun triggerError(msg: String) {
        errorMessage = msg
        pinInput = ""
        scope.launch {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun handleDigit(digit: String) {
        if (pinInput.length >= 4) return
        errorMessage = null
        val updated = pinInput + digit
        pinInput = updated
        if (updated.length == 4) {
            if (!isPinConfigured) {
                if (firstPin == null) {
                    firstPin = updated
                    pinInput = ""
                } else if (firstPin == updated) {
                    pendingSetupPin = updated
                    showRecoverySetupDialog = true
                } else {
                    firstPin = null
                    triggerError(s.pinMismatch)
                }
            } else {
                val ok = onVerifyPin(updated)
                if (!ok) {
                    triggerError(s.incorrectPin)
                }
            }
        }
    }

    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_dego_banner_1798334143719) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(dego.bannerStart, dego.bannerEnd)))
    ) {
        AsyncImage(
            model = R.drawable.img_dego_banner_1798334143719,
            contentDescription = null,
            placeholder = bannerPreview,
            error = bannerPreview,
            contentScale = ContentScale.Crop,
            alpha = 0.28f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DegoBrandLogo(size = 82.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD2E6DF)
                )

                Spacer(Modifier.height(28.dp))

                Text(
                    text = when {
                        !isPinConfigured && firstPin == null -> s.setupPinTitle
                        !isPinConfigured && firstPin != null -> s.confirmPin
                        else -> s.enterPinTitle
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (!isPinConfigured) s.setupPinSubtitle else s.enterPinSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC2DDD3),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                // 4 PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    repeat(4) { idx ->
                        val filled = idx < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (filled) dego.bannerAccent else Color.Transparent)
                                .border(
                                    width = 2.dp,
                                    color = if (errorMessage != null) Color(0xFFFF8A80)
                                    else if (filled) dego.bannerAccent else Color.White.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = errorMessage ?: " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB4AB),
                    minLines = 1,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                // Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(Modifier.size(72.dp))
                                    "DEL" -> Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (pinInput.isNotEmpty()) {
                                                    pinInput = pinInput.dropLast(1)
                                                    errorMessage = null
                                                }
                                            }
                                            .testTag("pin_backspace"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    else -> Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                            .clickable { handleDigit(key) }
                                            .testTag("pin_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                if (isPinConfigured) {
                    TextButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.testTag("forgot_pin_button")
                    ) {
                        Icon(
                            Icons.Outlined.LockReset,
                            contentDescription = null,
                            tint = dego.bannerAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(s.forgotResetPin, color = dego.bannerAccent)
                    }
                }
            }
        }
    }

    if (showRecoverySetupDialog) {
        var question by remember { mutableStateOf("") }
        var answer by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {},
            title = { Text(s.recoveryQuestionLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Add a recovery question and answer so you can reset your PIN offline if forgotten. You can also skip this.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Hint / Question") },
                        placeholder = { Text("e.g., First office street?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text(s.recoveryAnswerLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showRecoverySetupDialog = false
                    onSetupComplete(pendingSetupPin, question, answer)
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRecoverySetupDialog = false
                    onSetupComplete(pendingSetupPin, "", "")
                }) { Text("Skip") }
            }
        )
    }

    if (showResetDialog) {
        val hasRecovery = remember { pinSecurity.hasRecoveryAnswer() }
        val question = remember { pinSecurity.getRecoveryQuestion() }
        var answer by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var localErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(s.resetPin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasRecovery) {
                        if (question.isNotBlank()) {
                            Text("Hint: $question", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedTextField(
                            value = answer,
                            onValueChange = { answer = it; localErr = null },
                            label = { Text(s.recoveryAnswerLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                            label = { Text(s.newPin) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        localErr?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text(s.resetWithoutRecoveryWarning, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (hasRecovery) {
                        if (newPin.length != 4) {
                            localErr = "Enter a 4-digit PIN"
                        } else if (!onResetWithRecovery(answer, newPin)) {
                            localErr = "Recovery answer did not match"
                        } else {
                            showResetDialog = false
                        }
                    } else {
                        showResetDialog = false
                        onResetFresh()
                    }
                }) { Text(s.resetPin) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
