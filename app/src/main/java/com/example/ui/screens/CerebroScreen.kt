package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MemoryEdgeEntity
import com.example.data.local.MemoryNodeEntity
import com.example.domain.CerebroMatch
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CerebroScreen(
    nodes: List<MemoryNodeEntity>,
    edges: List<MemoryEdgeEntity>,
    query: String,
    matches: List<CerebroMatch>,
    onQueryChange: (String) -> Unit,
    onAddNode: (title: String, content: String, category: String, importance: Int) -> Unit,
    onDeleteNode: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PROJECT CEREBRO",
                    style = MaterialTheme.typography.headlineSmall,
                    color = UltronCyan
                )
                Text(
                    text = "${nodes.size} nodes • ${edges.size} semantic edges (L2 TF-IDF RAG)",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronSteel
                )
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = UltronCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_cerebro_node_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add memory", tint = UltronVoid)
                Spacer(Modifier.width(4.dp))
                Text("Index", color = UltronVoid, fontWeight = FontWeight.Bold)
            }
        }

        // Semantic Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Semantic recall (e.g. 'plane tickets' or 'dark theme')...", color = UltronSteel) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = UltronCyan) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = UltronSteel)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UltronSurface,
                unfocusedContainerColor = UltronSurface,
                focusedBorderColor = UltronCyan,
                unfocusedBorderColor = UltronBorder,
                focusedTextColor = UltronFrost,
                unfocusedTextColor = UltronFrost
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cerebro_search_input")
        )

        // Neural Graph Constellation Canvas
        if (nodes.isNotEmpty()) {
            CerebroGraphCanvas(
                nodes = nodes.take(18),
                edges = edges,
                highlightedIds = matches.map { it.node.id }.toSet()
            )
        }

        // Results / All Nodes List
        if (nodes.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = UltronSurface),
                border = BorderStroke(1.dp, UltronBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = null,
                        tint = UltronCyan,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Neural Knowledge Graph Empty",
                        style = MaterialTheme.typography.titleMedium,
                        color = UltronFrost
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap '+ Index' above or tell Ultron \"Remember that my flight is Indigo 6E-204\" to build local L2 TF-IDF memory edges.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UltronSteel
                    )
                }
            }
        } else if (query.isNotBlank()) {
            Text(
                text = "SEMANTIC MATCHES (${matches.size})",
                style = MaterialTheme.typography.labelLarge,
                color = UltronEmerald
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (matches.isEmpty()) {
                    item {
                        Text(
                            text = "No semantic vector overlap found for '$query', Boss.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UltronSteel
                        )
                    }
                } else {
                    items(matches, key = { it.node.id }) { match ->
                        MemoryNodeCard(
                            node = match.node,
                            score = match.score,
                            neighbors = match.connectedNeighbors.map { "${it.first}: ${it.second.title}" },
                            onDelete = { onDeleteNode(match.node.id) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(nodes, key = { it.id }) { node ->
                    val linked = edges.filter { it.sourceNodeId == node.id || it.targetNodeId == node.id }
                        .mapNotNull { e ->
                            val otherId = if (e.sourceNodeId == node.id) e.targetNodeId else e.sourceNodeId
                            nodes.firstOrNull { it.id == otherId }?.let { "${e.relation}: ${it.title}" }
                        }
                    MemoryNodeCard(
                        node = node,
                        score = null,
                        neighbors = linked,
                        onDelete = { onDeleteNode(node.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddMemoryNodeDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, content, cat, imp ->
                onAddNode(title, content, cat, imp)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CerebroGraphCanvas(
    nodes: List<MemoryNodeEntity>,
    edges: List<MemoryEdgeEntity>,
    highlightedIds: Set<Long>
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(UltronVoid)
            .border(1.dp, UltronBorder, RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.37f
            val ry = size.height * 0.34f

            val positions = mutableMapOf<Long, Offset>()
            nodes.forEachIndexed { idx, node ->
                if (idx == 0 && nodes.size > 3) {
                    positions[node.id] = Offset(cx, cy)
                } else {
                    val count = if (nodes.size > 3) nodes.size - 1 else nodes.size
                    val angleIdx = if (nodes.size > 3) idx - 1 else idx
                    val theta = (angleIdx.toFloat() / count.coerceAtLeast(1)) * (2.0 * PI)
                    positions[node.id] = Offset(
                        cx + (rx * cos(theta)).toFloat(),
                        cy + (ry * sin(theta)).toFloat()
                    )
                }
            }

            // Draw semantic edges
            edges.forEach { edge ->
                val p1 = positions[edge.sourceNodeId]
                val p2 = positions[edge.targetNodeId]
                if (p1 != null && p2 != null) {
                    val active = edge.sourceNodeId in highlightedIds || edge.targetNodeId in highlightedIds
                    drawLine(
                        color = if (active) UltronEmerald.copy(alpha = 0.85f) else UltronCyan.copy(alpha = 0.30f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (active) 2.dp.toPx() else 1.2.dp.toPx()
                    )
                }
            }

            // Draw nodes
            nodes.forEach { node ->
                val pos = positions[node.id] ?: return@forEach
                val isHit = node.id in highlightedIds
                val nodeColor = when {
                    isHit -> UltronEmerald
                    node.category == "CODE_SNIPPET" -> UltronCrimson
                    node.category == "PREFERENCE" -> UltronViolet
                    node.category == "TASK" -> UltronAmber
                    else -> UltronCyan
                }
                drawCircle(
                    color = nodeColor.copy(alpha = 0.25f),
                    radius = if (isHit) 15.dp.toPx() else 11.dp.toPx(),
                    center = pos
                )
                drawCircle(
                    color = nodeColor,
                    radius = if (isHit) 7.dp.toPx() else 5.dp.toPx(),
                    center = pos
                )
            }
        }
    }
}

@Composable
private fun MemoryNodeCard(
    node: MemoryNodeEntity,
    score: Float?,
    neighbors: List<String>,
    onDelete: () -> Unit
) {
    val badgeColor: Color = when (node.category) {
        "CODE_SNIPPET" -> UltronCrimson
        "PREFERENCE" -> UltronViolet
        "TASK" -> UltronAmber
        else -> UltronCyan
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = UltronSurface),
        border = BorderStroke(1.dp, if (score != null) UltronEmerald.copy(alpha = 0.65f) else UltronBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = node.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (score != null) {
                        Text(
                            text = "SIM ${String.format("%.2f", score)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = UltronEmerald
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete node",
                        tint = UltronCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = node.title,
                style = MaterialTheme.typography.titleMedium,
                color = UltronFrost
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = node.content,
                style = MaterialTheme.typography.bodyMedium,
                color = UltronSteel
            )
            if (neighbors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "EDGES: ${neighbors.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = UltronCyan
                )
            }
        }
    }
}

@Composable
private fun AddMemoryNodeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("FACT") }
    var importance by remember { mutableIntStateOf(3) }
    val categories = listOf("FACT", "PREFERENCE", "CODE_SNIPPET", "TASK")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UltronSurfaceElevated,
        title = { Text("Index Memory into Cerebro", color = UltronFrost) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Node Title", color = UltronSteel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    )
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory Content", color = UltronSteel) },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronFrost,
                        unfocusedTextColor = UltronFrost,
                        focusedBorderColor = UltronCyan,
                        unfocusedBorderColor = UltronBorder
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.take(6), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = UltronCyan.copy(alpha = 0.25f),
                                selectedLabelColor = UltronCyan
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && content.isNotBlank(),
                onClick = { onConfirm(title, content, category, importance) }
            ) {
                Text("Index Node", color = UltronEmerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = UltronSteel)
            }
        }
    )
}
