package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalServerProbeResult
import com.example.data.local.UltronSettings
import com.example.domain.DownloadedGgufModel
import com.example.domain.IntelligenceProvider
import com.example.domain.ModelDownloadProgress
import com.example.domain.OpenSourceModelSpec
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
import java.util.Locale

@Composable
fun OfflineModelsScreen(
    settings: UltronSettings,
    catalog: List<OpenSourceModelSpec>,
    downloadedModels: List<DownloadedGgufModel>,
    downloadProgress: ModelDownloadProgress?,
    serverProbe: LocalServerProbeResult?,
    isProbingServer: Boolean,
    onDownloadSpec: (OpenSourceModelSpec) -> Unit,
    onDownloadCustomUrl: (String, String) -> Unit,
    onCancelDownload: () -> Unit,
    onImportLocalUri: (android.net.Uri) -> Unit,
    onDeleteModel: (String) -> Unit,
    onSetProvider: (IntelligenceProvider) -> Unit,
    onSaveServerConfig: (String, String) -> Unit,
    onProbeServer: (String) -> Unit,
    onCopyRunCommand: (String) -> Unit,
    onBack: () -> Unit
) {
    val accent = Color(settings.appearance.primaryAccentHex)
    var selectedFamily by remember { mutableStateOf("All") }
    var serverUrl by remember(settings.localLlmUrl) { mutableStateOf(settings.localLlmUrl) }
    var modelName by remember(settings.localLlmModelName) { mutableStateOf(settings.localLlmModelName) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }

    val ggufPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalUri(uri)
        }
    }

    val filteredCatalog = remember(catalog, selectedFamily) {
        if (selectedFamily == "All") catalog else catalog.filter { it.family.equals(selectedFamily, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = UltronFrost)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GGUF & OFFLINE AI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent
                )
                Text(
                    text = "Download open-source Llama / Qwen models & connect local runtime",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronSteel
                )
            }
        }

        // Intelligence Engine Switcher
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ACTIVE INTELLIGENCE ENGINE", style = MaterialTheme.typography.labelLarge, color = accent)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IntelligenceProvider.entries.forEach { provider ->
                        val selected = settings.intelligenceProvider == provider
                        FilterChip(
                            selected = selected,
                            onClick = { onSetProvider(provider) },
                            label = { Text(provider.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = UltronFrost,
                                containerColor = UltronSurfaceElevated,
                                labelColor = UltronSteel
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = accent,
                                borderColor = UltronBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("provider_${provider.id.lowercase()}")
                        )
                    }
                }
            }
        }

        // Local Llamafile / llama.cpp / Ollama Bridge Card
        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurface),
            border = BorderStroke(1.dp, UltronBorder),
            shape = RoundedCornerShape(settings.appearance.cornerRadiusDp.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LOCAL LLAMAFILE / OLLAMA SERVER", style = MaterialTheme.typography.labelLarge, color = UltronAmber)
                Text(
                    text = "Point to Termux llama-server (127.0.0.1:8080) on phone or Ollama on your LAN PC.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server Endpoint URL", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model ID (e.g. qwen3, llama3.2)", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveServerConfig(serverUrl, modelName) },
                        border = BorderStroke(1.dp, UltronBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Endpoint", color = UltronFrost)
                    }
                    Button(
                        onClick = {
                            onSaveServerConfig(serverUrl, modelName)
                            onProbeServer(serverUrl)
                        },
                        enabled = !isProbingServer,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_local_llm_button")
                    ) {
                        if (isProbingServer) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = UltronVoid, strokeWidth = 2.dp)
                        } else {
                            Text("Test Server", color = UltronVoid, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (serverProbe != null) {
                    Text(
                        text = serverProbe.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (serverProbe.reachable) UltronEmerald else UltronCrimson
                    )
                    if (serverProbe.models.isNotEmpty()) {
                        Text(
                            text = "Loaded: ${serverProbe.models.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronCyan
                        )
                    }
                }
            }
        }

        // Active Download Progress Card
        if (downloadProgress != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = UltronSurfaceElevated),
                border = BorderStroke(1.dp, accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloading ${downloadProgress.modelName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = UltronFrost,
                            modifier = Modifier.weight(1f)
                        )
                        if (downloadProgress.isDownloading) {
                            TextButton(onClick = onCancelDownload) {
                                Text("Cancel", color = UltronCrimson)
                            }
                        }
                    }
                    if (downloadProgress.error != null) {
                        Text(downloadProgress.error, style = MaterialTheme.typography.bodyMedium, color = UltronCrimson)
                    } else {
                        val mbDone = downloadProgress.downloadedBytes / (1024f * 1024f)
                        val mbTotal = downloadProgress.totalBytes / (1024f * 1024f)
                        if (downloadProgress.totalBytes > 0L) {
                            val pct = (downloadProgress.downloadedBytes.toFloat() / downloadProgress.totalBytes.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { pct },
                                color = accent,
                                trackColor = UltronBorder,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", mbDone)} / ${String.format(Locale.US, "%.1f", mbTotal)} MB (${(pct * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        } else {
                            LinearProgressIndicator(color = accent, modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "${String.format(Locale.US, "%.1f", mbDone)} MB downloaded...",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // Downloaded Vault + Import / Custom URL
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DOWNLOADED GGUF VAULT (${downloadedModels.size})",
                style = MaterialTheme.typography.titleMedium,
                color = UltronFrost
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { ggufPicker.launch(arrayOf("*/*")) },
                    border = BorderStroke(1.dp, UltronBorder),
                    modifier = Modifier.testTag("import_local_gguf_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", color = UltronFrost)
                }
                OutlinedButton(
                    onClick = { showCustomUrlDialog = true },
                    border = BorderStroke(1.dp, UltronBorder),
                    modifier = Modifier.testTag("custom_gguf_url_button")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = UltronAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("URL", color = UltronFrost)
                }
            }
        }

        if (downloadedModels.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = UltronSurface),
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No offline .gguf models downloaded yet, Boss. Pick a Qwen or Llama model below or import a .gguf file from phone storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UltronSteel,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            downloadedModels.forEach { model ->
                val sizeMb = model.sizeBytes / (1024f * 1024f)
                Card(
                    colors = CardDefaults.cardColors(containerColor = UltronSurface),
                    border = BorderStroke(1.dp, if (model.isValidGguf) UltronEmerald.copy(alpha = 0.6f) else UltronBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (model.isValidGguf) Icons.Default.CheckCircle else Icons.Default.Memory,
                                contentDescription = null,
                                tint = if (model.isValidGguf) UltronEmerald else UltronAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = model.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = UltronFrost,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                onCopyRunCommand("llama-server -m \"${model.filePath}\" --port 8080")
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy llama-server command", tint = accent)
                            }
                            IconButton(onClick = { onDeleteModel(model.fileName) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete model", tint = UltronCrimson)
                            }
                        }
                        Text(
                            text = if (model.isValidGguf) {
                                "${String.format(Locale.US, "%.1f", sizeMb)} MB • Verified GGUF v${model.ggufVersion} • ${model.tensorCount} tensors • ${model.kvCount} metadata keys"
                            } else {
                                "${String.format(Locale.US, "%.1f", sizeMb)} MB • Unverified binary"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronSteel
                        )
                    }
                }
            }
        }

        // Open-Source Model Hub Catalog
        Text(
            text = "OPEN-SOURCE HUGGINGFACE HUB",
            style = MaterialTheme.typography.titleMedium,
            color = accent
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Qwen", "Llama", "DeepSeek").forEach { family ->
                val selected = selectedFamily == family
                FilterChip(
                    selected = selected,
                    onClick = { selectedFamily = family },
                    label = { Text(family) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent,
                        containerColor = UltronSurface,
                        labelColor = UltronSteel
                    )
                )
            }
        }

        filteredCatalog.forEach { spec ->
            val alreadyDownloaded = downloadedModels.any { it.fileName == spec.fileName }
            Card(
                colors = CardDefaults.cardColors(containerColor = UltronSurface),
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.name, style = MaterialTheme.typography.titleMedium, color = UltronFrost)
                            Text(
                                text = "${spec.family} • ${spec.quant} • ${spec.approxSizeLabel} • ${spec.ramRequiredGb}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Button(
                            onClick = { onDownloadSpec(spec) },
                            enabled = downloadProgress?.isDownloading != true && !alreadyDownloaded,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyDownloaded) UltronEmerald.copy(alpha = 0.2f) else accent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("download_${spec.id}")
                        ) {
                            Icon(
                                imageVector = if (alreadyDownloaded) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = if (alreadyDownloaded) UltronEmerald else UltronVoid,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (alreadyDownloaded) "Saved" else "Download",
                                color = if (alreadyDownloaded) UltronEmerald else UltronVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showCustomUrlDialog) {
        var customUrl by remember { mutableStateOf("") }
        var customName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            containerColor = UltronSurfaceElevated,
            title = { Text("Download Custom GGUF URL", color = UltronFrost) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Direct .gguf URL (HuggingFace)", color = UltronSteel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = UltronFrost,
                            unfocusedTextColor = UltronFrost,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = UltronBorder
                        )
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("File name (optional)", color = UltronSteel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = UltronFrost,
                            unfocusedTextColor = UltronFrost,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = UltronBorder
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = customUrl.isNotBlank(),
                    onClick = {
                        onDownloadCustomUrl(customName, customUrl)
                        showCustomUrlDialog = false
                    }
                ) {
                    Text("Download", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomUrlDialog = false }) {
                    Text("Cancel", color = UltronSteel)
                }
            }
        )
    }
}
