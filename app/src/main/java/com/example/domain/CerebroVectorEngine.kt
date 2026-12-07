package com.example.domain

import com.example.data.local.MemoryEdgeEntity
import com.example.data.local.MemoryNodeEntity
import kotlin.math.ln
import kotlin.math.sqrt

data class CerebroMatch(
    val node: MemoryNodeEntity,
    val score: Float,
    val connectedNeighbors: List<Pair<String, MemoryNodeEntity>>
)

/**
 * Project Cerebro: Pure-Kotlin L2-Normalized TF-IDF Vector Embedding & Multi-Hop Graph Traversal.
 * Supports semantic fuzzy recall across English & Hinglish memory entries stored in local SQLite.
 */
object CerebroVectorEngine {
    private val STOP_WORDS = setOf(
        "a", "an", "the", "is", "are", "was", "were", "be", "been", "to", "of", "and", "or",
        "in", "on", "at", "for", "with", "that", "this", "it", "my", "me", "i", "you", "your",
        "karo", "hai", "hain", "ko", "ka", "ki", "ke", "se", "mein", "mera", "meri", "aaj", "kya"
    )

    private val SYNONYM_MAP = mapOf(
        "plane" to listOf("flight", "airline", "airport", "indigo", "boarding"),
        "ticket" to listOf("flight", "booking", "pnr", "pass"),
        "tickets" to listOf("flight", "booking", "pnr", "pass"),
        "flight" to listOf("plane", "airline", "airport", "ticket", "pnr"),
        "code" to listOf("coding", "program", "kotlin", "python", "script", "bug", "function"),
        "coding" to listOf("code", "dev", "god", "mode", "ide", "debug"),
        "theme" to listOf("dark", "light", "mode", "ui", "color"),
        "password" to listOf("key", "token", "secret", "auth", "pin"),
        "home" to listOf("room", "light", "iot", "ha", "assistant")
    )

    fun tokenize(text: String, expandSynonyms: Boolean = false): List<String> {
        val baseTokens = text.lowercase()
            .replace(Regex("[^a-z0-9_\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }

        if (!expandSynonyms) return baseTokens

        val expanded = baseTokens.toMutableList()
        for (token in baseTokens) {
            SYNONYM_MAP[token]?.let { expanded.addAll(it) }
        }
        return expanded
    }

    fun search(
        query: String,
        nodes: List<MemoryNodeEntity>,
        edges: List<MemoryEdgeEntity>,
        topK: Int = 5
    ): List<CerebroMatch> {
        if (nodes.isEmpty() || query.isBlank()) return emptyList()

        val docTokens = nodes.map { node ->
            node.id to tokenize("${node.title} ${node.title} ${node.category} ${node.content}")
        }.toMap()

        val totalDocs = nodes.size.toDouble()
        val df = mutableMapOf<String, Int>()
        docTokens.values.forEach { tokens ->
            tokens.toSet().forEach { term ->
                df[term] = (df[term] ?: 0) + 1
            }
        }

        fun idf(term: String): Double {
            val count = df[term] ?: 0
            return ln((totalDocs + 1.0) / (count + 1.0)) + 1.0
        }

        fun buildVector(tokens: List<String>): Map<String, Double> {
            if (tokens.isEmpty()) return emptyMap()
            val tf = mutableMapOf<String, Int>()
            tokens.forEach { tf[it] = (tf[it] ?: 0) + 1 }
            val raw = mutableMapOf<String, Double>()
            var normSq = 0.0
            for ((term, freq) in tf) {
                val weight = (1.0 + ln(freq.toDouble())) * idf(term)
                raw[term] = weight
                normSq += weight * weight
            }
            val norm = sqrt(normSq)
            if (norm <= 0.0) return emptyMap()
            return raw.mapValues { it.value / norm }
        }

        val queryVec = buildVector(tokenize(query, expandSynonyms = true))
        if (queryVec.isEmpty()) return emptyList()

        val nodeMap = nodes.associateBy { it.id }

        val scored = nodes.mapNotNull { node ->
            val docVec = buildVector(docTokens[node.id].orEmpty())
            var dot = 0.0
            for ((term, qWeight) in queryVec) {
                dot += qWeight * (docVec[term] ?: 0.0)
            }
            val importanceBoost = 1.0 + (node.importance - 3) * 0.05
            val finalScore = (dot * importanceBoost).toFloat()
            if (finalScore > 0.04f) {
                val neighbors = edges.filter { it.sourceNodeId == node.id || it.targetNodeId == node.id }
                    .mapNotNull { edge ->
                        val otherId = if (edge.sourceNodeId == node.id) edge.targetNodeId else edge.sourceNodeId
                        nodeMap[otherId]?.let { edge.relation to it }
                    }
                CerebroMatch(node = node, score = finalScore, connectedNeighbors = neighbors)
            } else {
                null
            }
        }.sortedByDescending { it.score }

        return scored.take(topK)
    }
}
