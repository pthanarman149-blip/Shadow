package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CodeArtifactEntity
import com.example.domain.CodeLanguage
import com.example.domain.GodModePreset
import com.example.ui.GodModeAiState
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
import com.example.ui.theme.UltronVoid

@Composable
fun GodModeScreen(
    godModeEnabled: Boolean,
    code: String,
    language: CodeLanguage,
    prompt: String,
    attachedImage: android.graphics.Bitmap?,
    aiState: GodModeAiState,
    staticAuditReport: String?,
    codeArtifacts: List<CodeArtifactEntity>,
    onToggleGodMode: (Boolean) -> Unit,
    onCodeChange: (String) -> Unit,
    onLanguageChange: (CodeLanguage) -> Unit,
    onPromptChange: (String) -> Unit,
    onAttachImage: (android.graphics.Bitmap?) -> Unit,
    onExecutePreset: (GodModePreset?) -> Unit,
    onRunStaticAudit: () -> Unit,
    onSaveArtifact: (String) -> Unit,
    onLoadArtifact: (CodeArtifactEntity) -> Unit,
    onDeleteArtifact: (Long) -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var artifactTitle by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    onAttachImage(decoded)
                }
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // God Mode Overdrive Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(
                1.dp,
                if (godModeEnabled) UltronCrimson else UltronBorder
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                if (godModeEnabled) UltronCrimson.copy(alpha = 0.22f) else UltronSurface,
                                UltronSurface
                            )
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "God Mode",
                        tint = if (godModeEnabled) UltronCrimson else UltronCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "CODING GOD MODE",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (godModeEnabled) UltronCrimson else UltronFrost,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (godModeEnabled) {
                                "Principal Engineer overdrive • Deep reasoning active"
                            } else {
                                "Engage overdrive for zero-bug architecture & debugging"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = UltronSteel
                        )
                    }
                }
                Switch(
                    checked = godModeEnabled,
                    onCheckedChange = onToggleGodMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = UltronFrost,
                        checkedTrackColor = UltronCrimson,
                        uncheckedThumbColor = UltronSteel,
                        uncheckedTrackColor = UltronSurfaceElevated
                    ),
                    modifier = Modifier.testTag("god_mode_switch")
                )
            }
        }

        // Language Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CodeLanguage.entries.forEach { lang ->
                val selected = lang == language
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = UltronCyan.copy(alpha = 0.2f),
                        selectedLabelColor = UltronCyan,
                        containerColor = UltronSurface,
                        labelColor = UltronSteel
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = UltronBorder,
                        selectedBorderColor = UltronCyan
                    ),
                    modifier = Modifier.testTag("lang_${lang.label.lowercase()}")
                )
            }
        }

        // Engineering Directive Input + Optical HUD Screenshot Attach
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            label = { Text("Engineering Directive (English / Hinglish)", color = UltronSteel) },
            placeholder = {
                Text(
                    "e.g. Build thread-safe WebSocket client with exponential backoff...",
                    color = UltronSteel
                )
            },
            minLines = 2,
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UltronSurface,
                unfocusedContainerColor = UltronSurface,
                focusedBorderColor = UltronCrimson,
                unfocusedBorderColor = UltronBorder,
                focusedTextColor = UltronFrost,
                unfocusedTextColor = UltronFrost
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("god_mode_prompt_input")
        )

        if (attachedImage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, UltronCyan, RoundedCornerShape(12.dp))
            ) {
                Image(
                    bitmap = attachedImage.asImageBitmap(),
                    contentDescription = "Attached code screenshot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { onAttachImage(null) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(UltronVoid.copy(alpha = 0.75f), RoundedCornerShape(50))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Remove screenshot", tint = UltronFrost)
                }
            }
        }

        // Action Row: Execute + Attach Optical Screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onExecutePreset(null) },
                enabled = aiState !is GodModeAiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("god_mode_execute_button")
            ) {
                if (aiState is GodModeAiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = UltronFrost,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Synthesizing...", color = UltronFrost)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = UltronFrost)
                    Spacer(Modifier.width(8.dp))
                    Text("Execute God Mode", color = UltronFrost)
                }
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, UltronCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("attach_code_image_button")
            ) {
                Icon(Icons.Default.ImageSearch, contentDescription = "Scan code image", tint = UltronCyan)
                Spacer(Modifier.width(6.dp))
                Text("Optical Scan", color = UltronCyan)
            }
        }

        // God Mode 1-Tap Autonomous Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GodModePreset.entries.forEach { preset ->
                AssistChip(
                    onClick = { onExecutePreset(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelLarge) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = UltronSurfaceElevated,
                        labelColor = UltronFrost
                    ),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = UltronCrimson.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("god_preset_${preset.id.lowercase()}")
                )
            }
        }

        // AI Result Debrief & Complexity Card
        when (aiState) {
            is GodModeAiState.Success -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = UltronSurfaceElevated),
                    border = BorderStroke(1.dp, UltronEmerald.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ULTRON BRIEF // ${aiState.output.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = UltronEmerald
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = aiState.output.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = UltronFrost
                        )
                        if (aiState.output.complexityNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "AUDIT: ${aiState.output.complexityNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = UltronAmber
                            )
                        }
                    }
                }
            }
            is GodModeAiState.Error -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = UltronCrimson.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, UltronCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = UltronFrost,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            else -> Unit
        }

        // Mobile Monospace Code Workspace
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronVoid),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WORKSPACE // ${language.label.uppercase()} (${code.lines().size}L)",
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronCyan
                    )
                    Row {
                        IconButton(
                            onClick = onRunStaticAudit,
                            modifier = Modifier.testTag("static_audit_button")
                        ) {
                            Icon(Icons.Default.BugReport, contentDescription = "Static Audit", tint = UltronAmber)
                        }
                        IconButton(
                            onClick = { onCopyCode(code) },
                            modifier = Modifier.testTag("copy_workspace_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", tint = UltronFrost)
                        }
                        IconButton(
                            onClick = { onShareCode("Ultron_${language.label}", code) },
                            modifier = Modifier.testTag("share_workspace_code_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share code", tint = UltronFrost)
                        }
                        IconButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.testTag("save_workspace_code_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save to Vault", tint = UltronEmerald)
                        }
                    }
                }

                if (!staticAuditReport.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(UltronAmber.copy(alpha = 0.12f))
                            .border(1.dp, UltronAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = staticAuditReport,
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronAmber
                        )
                    }
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = UltronFrost
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = UltronVoid,
                        unfocusedContainerColor = UltronVoid,
                        focusedBorderColor = UltronCyan.copy(alpha = 0.5f),
                        unfocusedBorderColor = UltronBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 360.dp)
                        .testTag("god_mode_code_editor")
                )
            }
        }

        // Saved Code Vault
        Text(
            text = "CODE VAULT (${codeArtifacts.size})",
            style = MaterialTheme.typography.titleMedium,
            color = UltronCyan
        )

        if (codeArtifacts.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = UltronSurface),
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No archived code modules yet, Boss. Tap the Save icon above to store production snippets into local SQLite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            codeArtifacts.forEach { artifact ->
                Card(
                    onClick = { onLoadArtifact(artifact) },
                    colors = CardDefaults.cardColors(containerColor = UltronSurface),
                    border = BorderStroke(1.dp, UltronBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artifact.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = UltronFrost
                            )
                            Text(
                                text = "${artifact.language} • ${artifact.code.lines().size} lines",
                                style = MaterialTheme.typography.labelSmall,
                                color = UltronCyan
                            )
                        }
                        IconButton(onClick = { onDeleteArtifact(artifact.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete artifact", tint = UltronCrimson)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = UltronSurfaceElevated,
            title = { Text("Archive Module to Vault", color = UltronFrost) },
            text = {
                OutlinedTextField(
                    value = artifactTitle,
                    onValueChange = { artifactTitle = it },
                    label = { Text("Module Title", color = UltronSteel) },
                    placeholder = { Text("e.g. WebSocketRetryManager", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveArtifact(artifactTitle)
                        artifactTitle = ""
                        showSaveDialog = false
                    }
                ) {
                    Text("Save", color = UltronEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = UltronSteel)
                }
            }
        )
    }
}
