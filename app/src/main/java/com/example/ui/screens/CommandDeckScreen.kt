package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SoundEffect
import com.example.data.local.SynthesizedToolEntity
import com.example.data.local.UltronSettings
import com.example.domain.GeminiVoiceActor
import com.example.domain.PhoneTelemetry
import com.example.domain.VoiceEngineProvider
import com.example.domain.VoiceLanguageMode
import com.example.domain.VoiceToneProfile
import com.example.ui.CyberScanState
import com.example.ui.ToolSynthState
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
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandDeckScreen(
    telemetry: PhoneTelemetry,
    settings: UltronSettings,
    synthesizedTools: List<SynthesizedToolEntity>,
    toolSynthState: ToolSynthState,
    cyberScanState: CyberScanState,
    hasProximitySensor: Boolean,
    hasAccelerometer: Boolean,
    isElevenLabsKeyConfigured: Boolean,
    elevenLabsKeyDiagnostic: String,
    lastVoiceStatus: String?,
    onSynthesizeTool: (String) -> Unit,
    onRunSynthesizedTool: (SynthesizedToolEntity, String) -> Unit,
    onDeleteTool: (Long) -> Unit,
    onRunCyberAudit: (String) -> Unit,
    onDispatchIotScene: (String) -> Unit,
    onSaveIotConfig: (String, String) -> Unit,
    onToggleVoiceWarp: (Boolean) -> Unit,
    onWarpIntensityChange: (Float) -> Unit,
    onSetVoiceLanguageMode: (VoiceLanguageMode) -> Unit,
    onSetVoiceToneProfile: (VoiceToneProfile) -> Unit,
    onSetVoiceEngineProvider: (VoiceEngineProvider) -> Unit,
    onSetGeminiVoiceActor: (GeminiVoiceActor) -> Unit,
    onTestVoiceSample: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onPlaySoundEffect: (SoundEffect) -> Unit,
    onToggleMinoritySensors: (Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    onInspectClipboard: () -> Unit,
    onSetFocusTimer: () -> Unit
) {
    var toolGoal by remember { mutableStateOf("") }
    var toolRunArg by remember { mutableStateOf("") }
    var auditTarget by remember { mutableStateOf("127.0.0.1") }
    var showIotDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "MOBILE COMMAND ARSENAL",
            style = MaterialTheme.typography.headlineSmall,
            color = UltronCyan
        )

        // 1. Project Chronos & Phone Hardware Actions
        DeckSectionCard(
            title = "PROJECT CHRONOS // TELEMETRY",
            accent = UltronAmber
        ) {
            Text(
                text = "Battery: ${telemetry.batteryPercent}% (${telemetry.batteryTempC}°C) • RAM: ${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB",
                style = MaterialTheme.typography.bodyMedium,
                color = UltronFrost
            )
            Text(
                text = "Storage Free: ${String.format(Locale.US, "%.1f", telemetry.freeStorageGb)} GB • Net: ${telemetry.networkType} (${telemetry.localIpAddress})",
                style = MaterialTheme.typography.bodyMedium,
                color = UltronSteel
            )
            Text(
                text = if (telemetry.fatigueAlert) {
                    "Session: ${telemetry.activeSessionMinutes}m — Fatigue threshold reached. Recommend hydration break, Boss."
                } else {
                    "Session Uptime: ${telemetry.activeSessionMinutes}m • Optimal thermal state"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (telemetry.fatigueAlert) UltronCrimson else UltronEmerald
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onToggleTorch,
                    leadingIcon = { Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = UltronAmber, modifier = Modifier.size(16.dp)) },
                    label = { Text("Torch", color = UltronFrost) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated),
                    modifier = Modifier.testTag("deck_torch_button")
                )
                AssistChip(
                    onClick = onInspectClipboard,
                    leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null, tint = UltronCyan, modifier = Modifier.size(16.dp)) },
                    label = { Text("Analyze Clipboard", color = UltronFrost) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated),
                    modifier = Modifier.testTag("deck_clipboard_button")
                )
                AssistChip(
                    onClick = onSetFocusTimer,
                    leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, tint = UltronEmerald, modifier = Modifier.size(16.dp)) },
                    label = { Text("25m Sprint Timer", color = UltronFrost) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated),
                    modifier = Modifier.testTag("deck_timer_button")
                )
            }
        }

        // 2. Project Prometheus (Autonomous Tool Synthesizer)
        DeckSectionCard(
            title = "PROJECT PROMETHEUS // TOOL SYNTHESIS",
            accent = UltronCyan
        ) {
            OutlinedTextField(
                value = toolGoal,
                onValueChange = { toolGoal = it },
                label = { Text("Describe a new mobile tool to synthesize", color = UltronSteel) },
                placeholder = { Text("e.g. Kotlin regex validator & explain tool", color = UltronSteel) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = UltronFrost,
                    unfocusedTextColor = UltronFrost,
                    focusedBorderColor = UltronCyan,
                    unfocusedBorderColor = UltronBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prometheus_goal_input")
            )
            Button(
                onClick = {
                    if (toolGoal.isNotBlank()) {
                        onSynthesizeTool(toolGoal)
                        toolGoal = ""
                    }
                },
                enabled = toolSynthState !is ToolSynthState.Loading && toolGoal.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UltronCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("prometheus_synthesize_button")
            ) {
                if (toolSynthState is ToolSynthState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = UltronVoid, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Compiling Micro-Tool...", color = UltronVoid)
                } else {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = UltronVoid)
                    Spacer(Modifier.width(8.dp))
                    Text("Synthesize & Hot-Load Tool", color = UltronVoid, fontWeight = FontWeight.Bold)
                }
            }

            if (toolSynthState is ToolSynthState.Error) {
                Text(toolSynthState.message, style = MaterialTheme.typography.bodyMedium, color = UltronCrimson)
            }

            if (synthesizedTools.isNotEmpty()) {
                OutlinedTextField(
                    value = toolRunArg,
                    onValueChange = { toolRunArg = it },
                    label = { Text("Optional tool input argument", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                synthesizedTools.forEach { tool ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = UltronSurfaceElevated),
                        border = BorderStroke(1.dp, UltronBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tool.name} [${tool.category}]",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = UltronFrost
                                )
                                Text(
                                    text = tool.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UltronSteel
                                )
                                Text(
                                    text = "Trigger: \"${tool.triggerPhrase}\" • Runs: ${tool.executionCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UltronCyan
                                )
                            }
                            IconButton(onClick = { onRunSynthesizedTool(tool, toolRunArg) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Execute tool", tint = UltronEmerald)
                            }
                            IconButton(onClick = { onDeleteTool(tool.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete tool", tint = UltronCrimson)
                            }
                        }
                    }
                }
            }
        }

        // 3. Cyber Sentry Network & TLS Auditor
        DeckSectionCard(
            title = "CYBER SENTRY // NETWORK AUDITOR",
            accent = UltronCrimson
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = auditTarget,
                    onValueChange = { auditTarget = it },
                    label = { Text("Target Host / IP", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCrimson,
                        unfocusedBorderColor = UltronBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cyber_target_input")
                )
                Button(
                    onClick = { onRunCyberAudit(auditTarget) },
                    enabled = cyberScanState !is CyberScanState.Scanning,
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cyber_scan_button")
                ) {
                    Icon(Icons.Default.Radar, contentDescription = null, tint = UltronFrost)
                    Spacer(Modifier.width(4.dp))
                    Text("Scan", color = UltronFrost)
                }
            }

            when (cyberScanState) {
                is CyberScanState.Scanning -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = UltronCrimson, strokeWidth = 2.dp)
                        Text("Probing ports & TLS cipher suites...", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
                    }
                }
                is CyberScanState.Result -> {
                    val r = cyberScanState.audit
                    Text(
                        text = "SECURITY SCORE: ${r.securityScore}/100 • ${r.httpStatus}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (r.securityScore >= 80) UltronEmerald else UltronAmber
                    )
                    Text(
                        text = "TLS: ${r.tlsInfo}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UltronFrost
                    )
                    Text(
                        text = "Open Common Ports: ${if (r.openPorts.isEmpty()) "None detected" else r.openPorts.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronCyan
                    )
                }
                is CyberScanState.Error -> {
                    Text(cyberScanState.message, style = MaterialTheme.typography.bodyMedium, color = UltronCrimson)
                }
                CyberScanState.Idle -> Unit
            }
        }

        // 4. Project Genesis (Home Assistant IoT Bridge)
        DeckSectionCard(
            title = "PROJECT GENESIS // IOT DOMINION",
            accent = UltronEmerald
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (settings.homeAssistantUrl.isBlank()) {
                        "Home Assistant: Not configured"
                    } else {
                        "Bridge: ${settings.homeAssistantUrl}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showIotDialog = true },
                    border = BorderStroke(1.dp, UltronBorder),
                    modifier = Modifier.testTag("iot_config_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = UltronCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Configure", color = UltronFrost)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("crimson" to "Crimson", "cyan" to "Cyan", "amber" to "Amber", "daylight" to "Daylight", "stealth" to "Blackout")
                    .forEach { (preset, label) ->
                        AssistChip(
                            onClick = { onDispatchIotScene(preset) },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(label, color = UltronFrost) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated),
                            modifier = Modifier.testTag("iot_scene_$preset")
                        )
                    }
            }
        }

        // 5. Project Deep-Vocal & Audio Matrix
        DeckSectionCard(
            title = "PROJECT DEEP-VOCAL // AUDIO MATRIX",
            accent = UltronViolet
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Robotic DSP Pitch Warp", style = MaterialTheme.typography.bodyLarge, color = UltronFrost)
                Switch(
                    checked = settings.voiceWarpEnabled,
                    onCheckedChange = onToggleVoiceWarp,
                    colors = SwitchDefaults.colors(checkedTrackColor = UltronViolet)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-Speak Ultron Replies", style = MaterialTheme.typography.bodyLarge, color = UltronFrost)
                Switch(
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = onToggleAutoSpeak,
                    colors = SwitchDefaults.colors(checkedTrackColor = UltronCyan)
                )
            }
            if (!lastVoiceStatus.isNullOrBlank()) {
                Text(
                    text = lastVoiceStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
            Text("Voice Engine", style = MaterialTheme.typography.labelSmall, color = UltronSteel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceEngineProvider.entries.forEach { engine ->
                    val selected = settings.voiceEngineProvider == engine
                    AssistChip(
                        onClick = { onSetVoiceEngineProvider(engine) },
                        label = { Text(engine.label, color = if (selected) UltronVoid else UltronFrost) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) UltronEmerald else UltronSurfaceElevated
                        )
                    )
                }
            }
            if (settings.voiceEngineProvider == VoiceEngineProvider.GEMINI_TTS) {
                Text("Gemini AI Voice Character", style = MaterialTheme.typography.labelSmall, color = UltronSteel)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GeminiVoiceActor.entries.forEach { actor ->
                        val selected = settings.geminiVoiceActor == actor
                        AssistChip(
                            onClick = { onSetGeminiVoiceActor(actor) },
                            label = { Text(actor.voiceName, color = if (selected) UltronVoid else UltronFrost) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (selected) UltronViolet else UltronSurfaceElevated
                            )
                        )
                    }
                }
            } else if (settings.voiceEngineProvider == VoiceEngineProvider.ELEVENLABS) {
                Text(
                    text = elevenLabsKeyDiagnostic,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isElevenLabsKeyConfigured) UltronEmerald else UltronAmber
                )
            }
            Text(
                text = "Comb-Filter & Bass Saturation Intensity: ${(settings.voiceWarpIntensity * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = UltronSteel
            )
            Slider(
                value = settings.voiceWarpIntensity,
                onValueChange = onWarpIntensityChange,
                colors = SliderDefaults.colors(
                    thumbColor = UltronViolet,
                    activeTrackColor = UltronViolet
                )
            )
            Text("Hindi & English Voice Mode", style = MaterialTheme.typography.labelSmall, color = UltronSteel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguageMode.entries.forEach { mode ->
                    val selected = settings.voiceLanguageMode == mode
                    AssistChip(
                        onClick = { onSetVoiceLanguageMode(mode) },
                        label = { Text(mode.label, color = if (selected) UltronVoid else UltronFrost) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) UltronViolet else UltronSurfaceElevated
                        )
                    )
                }
            }
            Text("Voice Style", style = MaterialTheme.typography.labelSmall, color = UltronSteel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceToneProfile.entries.forEach { tone ->
                    val selected = settings.voiceToneProfile == tone
                    AssistChip(
                        onClick = { onSetVoiceToneProfile(tone) },
                        label = { Text(tone.label, color = if (selected) UltronVoid else UltronFrost) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) UltronCyan else UltronSurfaceElevated
                        )
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { onTestVoiceSample(true) },
                    label = { Text("Test Hindi Voice", color = UltronFrost) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated)
                )
                AssistChip(
                    onClick = { onTestVoiceSample(false) },
                    label = { Text("Test English Voice", color = UltronFrost) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated)
                )
                listOf(
                    SoundEffect.CHASSIS_TEST to "Test Chassis",
                    SoundEffect.REPULSOR_CHARGE to "Repulsor",
                    SoundEffect.RED_ALERT_SIREN to "Red Alert",
                    SoundEffect.SONAR_PING to "Sonar Ping"
                ).forEach { (fx, label) ->
                    AssistChip(
                        onClick = { onPlaySoundEffect(fx) },
                        leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = UltronViolet, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, color = UltronFrost) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = UltronSurfaceElevated)
                    )
                }
            }
        }

        // 6. Project Minority Touchless Spatial Control
        DeckSectionCard(
            title = "PROJECT MINORITY // SPATIAL SENSORS",
            accent = UltronCyan
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Sensors, contentDescription = null, tint = UltronCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Touchless Wave & Shake Triggers", style = MaterialTheme.typography.titleMedium, color = UltronFrost)
                    }
                    Text(
                        text = "Proximity: ${if (hasProximitySensor) "Ready" else "N/A"} • Accelerometer: ${if (hasAccelerometer) "Ready" else "N/A"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronSteel
                    )
                }
                Switch(
                    checked = settings.minorityGestureEnabled,
                    onCheckedChange = onToggleMinoritySensors,
                    colors = SwitchDefaults.colors(checkedTrackColor = UltronCyan),
                    modifier = Modifier.testTag("minority_sensor_switch")
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showIotDialog) {
        HomeAssistantConfigDialog(
            initialUrl = settings.homeAssistantUrl,
            initialToken = settings.homeAssistantToken,
            onDismiss = { showIotDialog = false },
            onSave = { url, token ->
                onSaveIotConfig(url, token)
                showIotDialog = false
            }
        )
    }
}

@Composable
private fun DeckSectionCard(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = UltronSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun HomeAssistantConfigDialog(
    initialUrl: String,
    initialToken: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var token by remember { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UltronSurfaceElevated,
        title = { Text("Home Assistant Bridge", color = UltronFrost) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Base URL (e.g. http://192.168.1.50:8123)", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    )
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Long-Lived Access Token", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(url, token) }) {
                Text("Save Bridge", color = UltronEmerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = UltronSteel)
            }
        }
    )
}
