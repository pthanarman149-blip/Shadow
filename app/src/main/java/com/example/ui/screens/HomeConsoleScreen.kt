package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.UltronSettings
import com.example.domain.HudMode
import com.example.domain.IntelligenceProvider
import com.example.domain.PhoneTelemetry
import com.example.domain.WorkspacePreset
import com.example.ui.ChatAiState
import com.example.ui.components.AnimatedGifLayer
import com.example.ui.components.UltronHudHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.UltronAmber
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.UltronEmerald
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronViolet
import com.example.ui.theme.UltronVoid

@Composable
fun HomeConsoleScreen(
    hudMode: HudMode,
    settings: UltronSettings,
    downloadedGgufCount: Int,
    isAccessibilityConnected: Boolean,
    telemetry: PhoneTelemetry,
    messages: List<ChatMessageEntity>,
    chatAiState: ChatAiState,
    isSpeaking: Boolean,
    isListening: Boolean,
    partialVoiceText: String,
    vocalAmplitude: Float,
    onOpenMenu: () -> Unit,
    onOpenOfflineModels: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPhoneControl: () -> Unit,
    onToggleFullPhoneControl: (Boolean) -> Unit,
    onCycleHudMode: () -> Unit,
    onSelectPreset: (WorkspacePreset) -> Unit,
    onSendCommand: (String) -> Unit,
    onToggleListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenInGodMode: (String, String?) -> Unit,
    onClearChat: () -> Unit,
    onPermissionDenied: (String) -> Unit
) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val accentColor = Color(settings.appearance.primaryAccentHex)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleListening()
        } else {
            onPermissionDenied("Microphone permission denied, Boss. Use text commands or enable Mic in Settings.")
        }
    }

    LaunchedEffect(partialVoiceText) {
        if (partialVoiceText.isNotBlank()) {
            commandText = partialVoiceText
        }
    }

    LaunchedEffect(messages.size, chatAiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val isEnergySurge = isSpeaking || isListening ||
        chatAiState is ChatAiState.Loading ||
        chatAiState is ChatAiState.Streaming

    Box(modifier = Modifier.fillMaxSize()) {
        // Animated purple holographic portal stage behind the bottom/center console
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.BottomCenter)
        ) {
            AnimatedGifLayer(
                resId = if (isEnergySurge) R.raw.ultron_portal_lightning else R.raw.ultron_portal_ambient,
                targetAlpha = if (messages.isEmpty()) 0.42f else 0.28f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                UltronVoid,
                                Color.Transparent,
                                UltronVoid.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.14f),
                        UltronCrimson.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.2f),
                    radius = size.maxDimension * 0.72f
                )
            )
            val center = Offset(size.width * 0.5f, size.height * 0.24f)
            val radii = listOf(0.22f, 0.38f, 0.54f)
            radii.forEach { factor ->
                drawCircle(
                    color = accentColor.copy(alpha = 0.08f),
                    radius = size.minDimension * factor,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // Top Bar: Menu + Active Engine Pill + Appearance/Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(UltronSurface)
                        .border(1.dp, UltronBorder, CircleShape)
                        .testTag("open_menu_button")
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Open Menu", tint = UltronFrost)
                }

                // Intelligence / Offline GGUF Pill
                val isOffline = settings.intelligenceProvider == IntelligenceProvider.OFFLINE_LOCAL
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(UltronSurface)
                        .border(
                            1.dp,
                            if (isOffline) UltronEmerald else accentColor.copy(alpha = 0.6f),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable(onClick = onOpenOfflineModels)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("top_engine_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isOffline) UltronEmerald else accentColor)
                    )
                    Text(
                        text = if (isOffline) {
                            "OFFLINE • ${settings.localLlmModelName.uppercase()}"
                        } else {
                            "AUTO CLOUD • $downloadedGgufCount GGUF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronFrost
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onOpenAppearance,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(UltronSurface)
                            .border(1.dp, UltronBorder, CircleShape)
                            .testTag("top_appearance_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Customize Appearance", tint = accentColor)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(UltronSurface)
                            .border(1.dp, UltronBorder, CircleShape)
                            .testTag("top_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = UltronSteel)
                    }
                }
            }

            UltronHudHeader(
                hudMode = hudMode,
                godModeEnabled = settings.godModeEnabled,
                appearance = settings.appearance,
                isSpeaking = isSpeaking,
                isThinking = chatAiState is ChatAiState.Loading || chatAiState is ChatAiState.Streaming,
                isListening = isListening,
                vocalAmplitude = vocalAmplitude,
                onCycleMode = onCycleHudMode
            )

            if (settings.showTelemetryInTopBar) {
                Spacer(modifier = Modifier.height(8.dp))
                TelemetryStrip(telemetry = telemetry, onClearChat = onClearChat, hasMessages = messages.isNotEmpty())
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Workspace Matrix Horizontal Quick Presets + Full Phone Control Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val phoneOn = settings.fullPhoneControlEnabled
                AssistChip(
                    onClick = { onToggleFullPhoneControl(!phoneOn) },
                    label = {
                        Text(
                            text = if (phoneOn) "Phone Control: ON" else "Phone Control: OFF",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (phoneOn) UltronEmerald.copy(alpha = 0.22f) else UltronSurface,
                        labelColor = if (phoneOn) UltronEmerald else UltronSteel
                    ),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = if (phoneOn) UltronEmerald else UltronBorder
                    ),
                    modifier = Modifier.testTag("home_phone_control_chip")
                )

                if (phoneOn) {
                    AssistChip(
                        onClick = onOpenPhoneControl,
                        label = {
                            Text(
                                text = if (isAccessibilityConnected) "Touch Bridge Ready" else "Arm Touch Bridge",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isAccessibilityConnected) UltronSurfaceElevated else UltronAmber.copy(alpha = 0.2f),
                            labelColor = if (isAccessibilityConnected) accentColor else UltronAmber
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = if (isAccessibilityConnected) accentColor.copy(alpha = 0.6f) else UltronAmber
                        ),
                        modifier = Modifier.testTag("home_phone_bridge_chip")
                    )
                }

                WorkspacePreset.entries.forEach { preset ->
                    val selected = preset.id == settings.activeWorkspacePreset
                    val chipColor = if (preset == WorkspacePreset.CODING_GOD || preset == WorkspacePreset.CYBER_AUDIT) {
                        UltronCrimson
                    } else {
                        accentColor
                    }
                    AssistChip(
                        onClick = { onSelectPreset(preset) },
                        label = {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) chipColor.copy(alpha = 0.22f) else UltronSurface,
                            labelColor = if (selected) UltronFrost else UltronSteel
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = if (selected) chipColor else UltronBorder
                        ),
                        modifier = Modifier.testTag("preset_${preset.id.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Neural Transcript / Empty State
            Box(modifier = Modifier.weight(1f)) {
                if (messages.isEmpty() && chatAiState is ChatAiState.Idle) {
                    EmptyUltronConsole(accentColor = accentColor, onQuickPrompt = onSendCommand)
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatBubbleCard(
                                message = msg,
                                accentColor = accentColor,
                                cornerRadiusDp = settings.appearance.cornerRadiusDp,
                                onCopyCode = onCopyCode,
                                onOpenInGodMode = onOpenInGodMode
                            )
                        }

                        when (chatAiState) {
                            is ChatAiState.Loading -> {
                                item(key = "loading") {
                                    StreamingStatusCard(text = "Calibrating neural response, Boss...", accent = accentColor)
                                }
                            }
                            is ChatAiState.Streaming -> {
                                item(key = "streaming") {
                                    StreamingBubbleCard(text = chatAiState.text)
                                }
                            }
                            is ChatAiState.Error -> {
                                item(key = "error") {
                                    ErrorAlertCard(message = chatAiState.message)
                                }
                            }
                            ChatAiState.Idle -> Unit
                        }
                    }
                }
            }

            // Voice & Text Command Input Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onToggleListening()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(if (isListening) UltronCrimson else UltronSurfaceElevated)
                        .border(1.dp, if (isListening) UltronCrimson else UltronBorder, CircleShape)
                        .testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Voice command",
                        tint = UltronFrost
                    )
                }

                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = {
                        Text(
                            text = "Command Ultron (English / Hinglish)...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UltronSteel
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = UltronSurface,
                        unfocusedContainerColor = UltronSurface,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = UltronBorder,
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost
                    ),
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commandText.isNotBlank()) {
                                onSendCommand(commandText)
                                commandText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input")
                )

                if (isSpeaking) {
                    IconButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(UltronAmber.copy(alpha = 0.22f))
                            .border(1.dp, UltronAmber, CircleShape)
                            .testTag("stop_tts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Mute voice",
                            tint = UltronAmber
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                onSendCommand(commandText)
                                commandText = ""
                            }
                        },
                        enabled = commandText.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (commandText.isNotBlank()) accentColor else UltronSurfaceElevated)
                            .testTag("send_command_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send command",
                            tint = if (commandText.isNotBlank()) UltronVoid else UltronSteel
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStrip(
    telemetry: PhoneTelemetry,
    onClearChat: () -> Unit,
    hasMessages: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(UltronSurface.copy(alpha = 0.88f))
            .border(1.dp, UltronBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                    contentDescription = "Battery",
                    tint = if (telemetry.batteryPercent < 20) UltronCrimson else UltronEmerald,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${telemetry.batteryPercent}% ${telemetry.batteryTempC}°C",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronFrost
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = "Memory",
                    tint = UltronCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${telemetry.ramUsedMb}/${telemetry.ramTotalMb}MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronFrost
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "Network",
                    tint = UltronAmber,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = telemetry.networkType,
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronFrost
                )
            }
        }

        if (hasMessages) {
            IconButton(
                onClick = onClearChat,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("clear_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear transcript",
                    tint = UltronSteel,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyUltronConsole(
    accentColor: Color,
    onQuickPrompt: (String) -> Unit
) {
    val starters = listOf(
        "YouTube kholo aur Arijit Singh lofi search karo",
        "Ultron, coding god mode on karo and architect a clean REST retry utility in Kotlin.",
        "Status briefing: analyze my phone telemetry and recommend optimizations.",
        "Make the screen amber and switch to Cyber HUD."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Inside-opening glowing purple holographic lightning stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF040308))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            UltronViolet.copy(alpha = 0.65f),
                            accentColor.copy(alpha = 0.55f),
                            UltronViolet.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .testTag("opening_portal_stage")
        ) {
            AnimatedGifLayer(
                resId = R.raw.ultron_portal_lightning,
                targetAlpha = 0.94f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.38f),
                                Color.Transparent,
                                Color(0xFF06040D).copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "AWAITING DIRECTIVE, BOSS",
                    style = MaterialTheme.typography.titleMedium,
                    color = UltronFrost,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Speak via mic or launch a tactical directive",
                    style = MaterialTheme.typography.bodySmall,
                    color = UltronSteel
                )
            }
        }

        starters.forEachIndexed { idx, prompt ->
            Card(
                onClick = { onQuickPrompt(prompt) },
                colors = CardDefaults.cardColors(containerColor = UltronSurface.copy(alpha = 0.88f)),
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("starter_prompt_$idx")
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronFrost,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(
    message: ChatMessageEntity,
    accentColor: Color,
    cornerRadiusDp: Int,
    onCopyCode: (String) -> Unit,
    onOpenInGodMode: (String, String?) -> Unit
) {
    val isUser = message.role == "user"
    val borderColor = if (isUser) accentColor.copy(alpha = 0.45f) else UltronCrimson.copy(alpha = 0.45f)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) UltronSurfaceElevated else UltronSurface
        ),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (isUser) "BOSS" else "ULTRON // ${message.hudMode}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isUser) accentColor else UltronCrimson,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = UltronFrost
            )

            if (!message.codeBlock.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = UltronVoid,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, UltronBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (message.codeLanguage ?: "CODE").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                            Row {
                                TextButton(onClick = { onCopyCode(message.codeBlock) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onOpenInGodMode(message.codeBlock, message.codeLanguage) }) {
                                    Icon(Icons.Default.Code, contentDescription = "Open in God Mode", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("God Mode", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text(
                            text = message.codeBlock,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronFrost
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingStatusCard(text: String, accent: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = UltronSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = accent
            )
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = accent)
        }
    }
}

@Composable
private fun StreamingBubbleCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = UltronSurface),
        border = BorderStroke(1.dp, UltronCrimson.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "ULTRON // STREAMING",
                style = MaterialTheme.typography.labelSmall,
                color = UltronCrimson
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = UltronFrost
            )
        }
    }
}

@Composable
private fun ErrorAlertCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = UltronCrimson.copy(alpha = 0.14f)),
        border = BorderStroke(1.dp, UltronCrimson),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "CORE ALERT: $message",
            style = MaterialTheme.typography.bodyMedium,
            color = UltronFrost,
            modifier = Modifier.padding(12.dp)
        )
    }
}
