package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_nodes")
data class MemoryNodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String, // FACT, PREFERENCE, CODE_SNIPPET, TASK, CREDENTIAL_NOTE
    val importance: Int = 3, // 1..5
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_edges")
data class MemoryEdgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceNodeId: Long,
    val targetNodeId: Long,
    val relation: String, // RELATED_TO, DEPENDS_ON, PREFERS, PART_OF
    val weight: Float = 1.0f
)

@Entity(tableName = "synthesized_tools")
data class SynthesizedToolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerPhrase: String,
    val category: String, // CODING, TELEMETRY, WORKFLOW, UTILITY
    val description: String,
    val promptTemplate: String,
    val isActive: Boolean = true,
    val executionCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "code_artifacts")
data class CodeArtifactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String,
    val code: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model" or "system_tool"
    val text: String,
    val hudMode: String = "COGNITION",
    val codeBlock: String? = null,
    val codeLanguage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
