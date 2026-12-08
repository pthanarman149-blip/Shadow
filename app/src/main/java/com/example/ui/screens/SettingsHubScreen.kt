package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UltronSettings
import com.example.domain.GeminiVoiceActor
import com.example.domain.IntelligenceProvider
import com.example.domain.VoiceEngineProvider
import com.example.domain.VoiceLanguageMode
import com.example.domain.VoiceToneProfile
import com.example.ui.theme.UltronAmber
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronVoid

@Composable
fun SettingsHubScreen(
    settings: UltronSettings,
    downloadedModelCount: Int,
    isElevenLabsKeyConfigured: Boolean,
    elevenLabsKeyDiagnostic: String,
    lastVoiceStatus: String?,
    isAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onOpenOfflineModels: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSetIntelligenceProvider: (IntelligenceProvider) -> Unit,
    onToggleVoiceWarp: (Boolean) -> Unit,
    onWarpIntensityChange: (Float) -> Unit,
    onSetVoiceLanguageMode: (VoiceLanguageMode) -> Unit,
    onSetVoiceToneProfile: (VoiceToneProfile) -> Unit,
    onSetVoiceEngineProvider: (VoiceEngineProvider) -> Unit,
    onSetGeminiVoiceActor: (GeminiVoiceActor) -> Unit,
    onSetVoiceStylePrompt: (String) -> Unit,
    onSetElevenLabsVoiceId: (String) -> Unit,
    onTestVoiceSample: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleMinoritySensors: (Boolean) -> Unit,
    onOpenPhoneControl: () -> Unit,
    onToggleTopBarTelemetry: (Boolean) -> Unit,
    onClearChat: () -> Unit,
    onBack: () -> Unit
) {
    val accent = Color(settings.appearance.primaryAccentHex)
    var searchQuery by remember { mutableStateOf("") }
    var advancedExpanded by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showIntelligenceDialog by remember { mutableStateOf(false) }

    val q = searchQuery.trim().lowercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = UltronFrost)
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = UltronFrost,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = UltronSteel)
            }
        }

        // Search Settings
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search settings...", color = UltronSteel) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = UltronSteel) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UltronSurface,
                unfocusedContainerColor = UltronSurface,
                focusedBorderColor = accent,
                unfocusedBorderColor = UltronBorder,
                focusedTextColor = UltronFrost,
                unfocusedTextColor = UltronFrost
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_search_input")
        )

        // Grouped Primary Settings Card
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (q.isEmpty() || "voice" in q || "wake" in q || "dsp" in q || "hindi" in q || "english" in q || "eleven" in q || "gemini" in q) {
                    val voiceStatus = when (settings.voiceEngineProvider) {
                        VoiceEngineProvider.GEMINI_TTS -> "Gemini (${settings.geminiVoiceActor.voiceName})"
                        VoiceEngineProvider.ELEVENLABS -> "11Labs (${settings.elevenLabsVoiceId.take(8)}…)"
                        VoiceEngineProvider.DEVICE_TTS -> "${settings.voiceLanguageMode.id} • Offline"
                    }
                    val dotColor = if (settings.voiceEngineProvider == VoiceEngineProvider.ELEVENLABS && !isElevenLabsKeyConfigured) {
                        UltronAmber
                    } else {
                        accent
                    }
                    SettingsRowItem(
                        icon = Icons.Default.VolumeUp,
                        title = "Voice",
                        statusDot = dotColor,
                        statusText = voiceStatus,
                        onClick = { showVoiceDialog = true },
                        testTag = "settings_row_voice"
                    )
                    HorizontalDivider(color = UltronBorder.copy(alpha = 0.5f))
                }

                if (q.isEmpty() || "intelligence" in q || "gemini" in q || "auto" in q || "ai" in q) {
                    SettingsRowItem(
                        icon = Icons.Default.AutoAwesome,
                        title = "Intelligence",
                        statusDot = accent,
                        statusText = if (settings.intelligenceProvider == IntelligenceProvider.AUTO_CLOUD) "Auto" else "Offline",
                        onClick = { showIntelligenceDialog = true },
                        testTag = "settings_row_intelligence"
                    )
                    HorizontalDivider(color = UltronBorder.copy(alpha = 0.5f))
                }

                if (q.isEmpty() || "gguf" in q || "offline" in q || "qwen" in q || "llama" in q || "model" in q) {
                    SettingsRowItem(
                        icon = Icons.Default.Memory,
                        title = "GGUF & Offline AI",
                        statusDot = if (downloadedModelCount > 0) accent else null,
                        statusText = if (downloadedModelCount > 0) "$downloadedModelCount GGUF ready" else "Qwen / Llamafile",
                        onClick = onOpenOfflineModels,
                        testTag = "settings_row_offline_ai"
                    )
                    HorizontalDivider(color = UltronBorder.copy(alpha = 0.5f))
                }

                if (q.isEmpty() || "device" in q || "phone" in q || "control" in q || "accessibility" in q) {
                    SettingsRowItem(
                        icon = Icons.Default.PhoneAndroid,
                        title = "Phone Control",
                        statusDot = if (settings.fullPhoneControlEnabled) accent else UltronAmber,
                        statusText = if (settings.fullPhoneControlEnabled) "Full control ON" else "App control off",
                        onClick = onOpenPhoneControl,
                        testTag = "settings_row_devices"
                    )
                    HorizontalDivider(color = UltronBorder.copy(alpha = 0.5f))
                }

                if (q.isEmpty() || "interface" in q || "appearance" in q || "theme" in q) {
                    SettingsRowItem(
                        icon = Icons.Default.GridView,
                        title = "Interface",
                        statusDot = null,
                        statusText = settings.appearance.themePreset.label,
                        onClick = onOpenAppearance,
                        testTag = "settings_row_interface"
                    )
                }

                if (isAdmin && (q.isEmpty() || "admin" in q || "id" in q || "control" in q)) {
                    HorizontalDivider(color = UltronBorder.copy(alpha = 0.5f))
                    SettingsRowItem(
                        icon = Icons.Default.Settings,
                        title = "Admin Panel (Unique IDs & AI)",
                        statusDot = UltronAmber,
                        statusText = "Owner",
                        onClick = onOpenAdminPanel,
                        testTag = "settings_row_admin_panel"
                    )
                }
            }
        }

        // Advanced Collapsible Section
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { advancedExpanded = !advancedExpanded }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_advanced_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = UltronSteel, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Advanced", style = MaterialTheme.typography.titleMedium, color = UltronFrost)
                    }
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = UltronSteel
                    )
                }

                AnimatedVisibility(visible = advancedExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Show telemetry strip in HUD", style = MaterialTheme.typography.bodyMedium, color = UltronFrost)
                            Switch(
                                checked = settings.showTelemetryInTopBar,
                                onCheckedChange = onToggleTopBarTelemetry,
                                colors = SwitchDefaults.colors(checkedTrackColor = accent)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Clear neural transcript", style = MaterialTheme.typography.bodyMedium, color = UltronCrimson)
                            TextButton(onClick = onClearChat) {
                                Text("Purge", color = UltronCrimson)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = UltronSurfaceElevated),
                border = BorderStroke(1.dp, accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("settings_save_done_button")
            ) {
                Text("Save changes", color = accent)
            }
        }
    }

    if (showVoiceDialog) {
        var voiceIdInput by remember(settings.elevenLabsVoiceId) { mutableStateOf(settings.elevenLabsVoiceId) }
        var stylePromptInput by remember(settings.voiceStylePrompt) { mutableStateOf(settings.voiceStylePrompt) }
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            containerColor = UltronSurfaceElevated,
            title = { Text("Neural & Bilingual Voice Studio", color = UltronFrost) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Spoken replies", color = UltronFrost)
                        Switch(checked = settings.autoSpeakReplies, onCheckedChange = onToggleAutoSpeak)
                    }

                    if (!lastVoiceStatus.isNullOrBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = UltronVoid),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lastVoiceStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text("Voice Engine", style = MaterialTheme.typography.labelLarge, color = accent)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceEngineProvider.entries.forEach { engine ->
                            FilterChip(
                                selected = settings.voiceEngineProvider == engine,
                                onClick = { onSetVoiceEngineProvider(engine) },
                                label = {
                                    Column {
                                        Text(engine.label, fontWeight = FontWeight.SemiBold)
                                        Text(engine.subtitle, style = MaterialTheme.typography.labelSmall, color = UltronSteel)
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = UltronFrost
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (settings.voiceEngineProvider == VoiceEngineProvider.GEMINI_TTS) {
                        Text("Gemini AI Voice Character", style = MaterialTheme.typography.labelLarge, color = accent)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GeminiVoiceActor.entries.forEach { actor ->
                                FilterChip(
                                    selected = settings.geminiVoiceActor == actor,
                                    onClick = { onSetGeminiVoiceActor(actor) },
                                    label = { Text(actor.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent.copy(alpha = 0.22f),
                                        selectedLabelColor = UltronFrost
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        OutlinedTextField(
                            value = stylePromptInput,
                            onValueChange = { stylePromptInput = it },
                            label = { Text("Custom Voice Direction (optional)", color = UltronSteel) },
                            placeholder = { Text("e.g. Deep calm anime king voice, natural Hindi", color = UltronSteel) },
                            singleLine = true,
                            trailingIcon = {
                                TextButton(onClick = { onSetVoiceStylePrompt(stylePromptInput) }) {
                                    Text("Set", color = accent)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = UltronVoid,
                                unfocusedContainerColor = UltronVoid,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = UltronBorder,
                                focusedTextColor = UltronFrost,
                                unfocusedTextColor = UltronFrost
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_gemini_style_input")
                        )
                    }

                    if (settings.voiceEngineProvider == VoiceEngineProvider.ELEVENLABS) {
                        Text(
                            text = elevenLabsKeyDiagnostic,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isElevenLabsKeyConfigured) accent else UltronAmber
                        )
                        OutlinedTextField(
                            value = voiceIdInput,
                            onValueChange = { voiceIdInput = it },
                            label = { Text("ElevenLabs Voice ID", color = UltronSteel) },
                            singleLine = true,
                            trailingIcon = {
                                TextButton(onClick = { onSetElevenLabsVoiceId(voiceIdInput) }) {
                                    Text("Apply", color = accent)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = UltronVoid,
                                unfocusedContainerColor = UltronVoid,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = UltronBorder,
                                focusedTextColor = UltronFrost,
                                unfocusedTextColor = UltronFrost
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_elevenlabs_voice_id_input")
                        )
                    }

                    Text("Language (Hindi / English)", style = MaterialTheme.typography.labelLarge, color = accent)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceLanguageMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.voiceLanguageMode == mode,
                                onClick = { onSetVoiceLanguageMode(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = UltronFrost
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text("Voice Style", style = MaterialTheme.typography.labelLarge, color = accent)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceToneProfile.entries.forEach { tone ->
                            FilterChip(
                                selected = settings.voiceToneProfile == tone,
                                onClick = { onSetVoiceToneProfile(tone) },
                                label = { Text(tone.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = UltronFrost
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vocal pitch tuning", color = UltronFrost)
                        Switch(checked = settings.voiceWarpEnabled, onCheckedChange = onToggleVoiceWarp)
                    }
                    Slider(
                        value = settings.voiceWarpIntensity,
                        onValueChange = onWarpIntensityChange,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onTestVoiceSample(true) },
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Hindi", color = UltronFrost)
                        }
                        OutlinedButton(
                            onClick = { onTestVoiceSample(false) },
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test English", color = UltronFrost)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (voiceIdInput.trim() != settings.elevenLabsVoiceId) {
                        onSetElevenLabsVoiceId(voiceIdInput)
                    }
                    if (stylePromptInput.trim() != settings.voiceStylePrompt) {
                        onSetVoiceStylePrompt(stylePromptInput)
                    }
                    showVoiceDialog = false
                }) {
                    Text("Done", color = accent)
                }
            }
        )
    }

    if (showIntelligenceDialog) {
        AlertDialog(
            onDismissRequest = { showIntelligenceDialog = false },
            containerColor = UltronSurfaceElevated,
            title = { Text("Intelligence Engine", color = UltronFrost) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IntelligenceProvider.entries.forEach { provider ->
                        val selected = settings.intelligenceProvider == provider
                        Card(
                            onClick = {
                                onSetIntelligenceProvider(provider)
                                showIntelligenceDialog = false
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) accent.copy(alpha = 0.16f) else UltronVoid
                            ),
                            border = BorderStroke(1.dp, if (selected) accent else UltronBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(provider.label, style = MaterialTheme.typography.titleMedium, color = UltronFrost)
                                Text(provider.subtitle, style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntelligenceDialog = false }) {
                    Text("Close", color = UltronSteel)
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    statusDot: Color?,
    statusText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = UltronSteel, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = UltronFrost,
            modifier = Modifier.weight(1f)
        )
        if (statusDot != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = statusDot)
                }
            }
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = statusDot ?: UltronSteel
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = UltronSteel,
            modifier = Modifier.size(18.dp)
        )
    }
}
