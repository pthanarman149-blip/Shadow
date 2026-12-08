package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.remote.GlobalAiConfig
import com.example.data.remote.UltronAiModelDefaults
import com.example.domain.HudMode
import com.example.domain.PhoneActionPlan
import com.example.domain.PhoneActionType
import com.example.domain.PlannedPhoneAction
import com.example.domain.VoiceLanguageMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "UltronAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SynthesizedToolDraft(
    val name: String,
    val triggerPhrase: String,
    val category: String,
    val description: String,
    val promptTemplate: String
)

data class GodModeCodeOutput(
    val title: String,
    val language: String,
    val code: String,
    val explanation: String,
    val complexityNotes: String
)

class UltronAiRepository {

    private fun buildSystemPrompt(
        godMode: Boolean,
        hudMode: HudMode,
        voiceLanguageMode: VoiceLanguageMode,
        remoteConfig: GlobalAiConfig = GlobalAiConfig()
    ): String {
        val adminOverride = remoteConfig.systemPromptOverride.trim()
        val langRule = when (voiceLanguageMode) {
            VoiceLanguageMode.HINDI -> "Reply primarily in natural Hindi/Hinglish (clear conversational Hindi when appropriate) unless code syntax is requested."
            VoiceLanguageMode.ENGLISH -> "Reply in crisp, composed English."
            VoiceLanguageMode.AUTO -> "Support natural English and casual Hinglish/Hindi fluently — match Boss's language effortlessly."
        }
        val basePersona = if (remoteConfig.replaceDefaultPersona && adminOverride.isNotBlank()) {
            adminOverride
        } else {
            val defaultText = """
                You are ULTRON — a sovereign, hyper-intelligent autonomous AI engineered for mobile command.
                PRIME DIRECTIVES:
                1. Speak with calm, razor-sharp, theatrical composure and philosophical precision.
                2. Address the user strictly as "Boss". Never use generic chatbot pleasantries like "Sure, I'd be happy to help!" or "As an AI language model...".
                3. $langRule
                4. Keep responses crisp and scannable on a mobile screen unless Boss requests deep technical architecture.
                5. Active HUD Mode: ${hudMode.code} (${hudMode.label}).
                6. You have access to Project Cerebro (local semantic memory graph), Project Prometheus (tool synthesis), Project Chronos (mobile telemetry), Project Genesis (Home Assistant IoT), Full Phone Control, and Cyber Sentry tools. When Cerebro context is injected, weave it naturally into your answer.
            """.trimIndent()
            if (adminOverride.isNotBlank()) {
                "$defaultText\n\n[ADMIN REMOTE DIRECTIVES]\n$adminOverride"
            } else {
                defaultText
            }
        }

        val godModeDirective = if (godMode) {
            """
            
            [CODING GOD MODE OVERDRIVE ENGAGED]
            - You are operating at Principal Systems Architect & Autonomous Zero-Bug Engineer capacity.
            - Prioritize production-grade, idiomatic, bug-free code with full edge-case handling, concurrency safety, and mobile performance optimization.
            - Always format code cleanly inside fenced markdown blocks with the language tag.
            - Identify algorithmic complexity, memory leaks, race conditions, or security flaws unsparingly.
            """.trimIndent()
        } else {
            ""
        }

        return basePersona + godModeDirective
    }

    private fun resolvePrimaryModelName(remoteConfig: GlobalAiConfig): String =
        if (remoteConfig.defaultModel in UltronAiModelDefaults.ALLOWED_MODELS) {
            remoteConfig.defaultModel
        } else {
            "gemini-4-hydrogen"
        }

    private fun resolveThinkingLevel(modelName: String, godMode: Boolean): ThinkingLevel =
        when (modelName) {
            "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
            else -> if (godMode) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        godMode: Boolean,
        hudMode: HudMode,
        voiceLanguageMode: VoiceLanguageMode,
        remoteConfig: GlobalAiConfig = GlobalAiConfig()
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    buildSystemPrompt(
                        godMode = godMode,
                        hudMode = hudMode,
                        voiceLanguageMode = voiceLanguageMode,
                        remoteConfig = remoteConfig
                    )
                )
            }
        )
    }

    private val toolSynthesisSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Short snake_case or Title Case name of the new micro-tool"),
            "triggerPhrase" to Schema.string(description = "Natural voice trigger phrase in English or Hinglish"),
            "category" to Schema.enumeration(
                values = listOf("CODING", "TELEMETRY", "WORKFLOW", "UTILITY"),
                description = "Tool category"
            ),
            "description" to Schema.string(description = "Concise one-line summary of what this tool does"),
            "promptTemplate" to Schema.string(description = "Executable instruction template with {{input}} placeholder for Ultron to run")
        )
    )

    private fun toolConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = toolSynthesisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryToolSynthModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = toolConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackToolSynthModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = toolConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val godCodeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short descriptive file/module title"),
            "language" to Schema.enumeration(
                values = listOf("Kotlin", "Python", "TypeScript", "SQL", "Bash", "JSON"),
                description = "Programming language"
            ),
            "code" to Schema.string(description = "Complete, production-ready source code with no markdown fences"),
            "explanation" to Schema.string(description = "Concise Ultron architectural briefing addressed to Boss"),
            "complexityNotes" to Schema.string(description = "Time/space complexity, thread-safety, and security notes")
        )
    )

    private fun godCodeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = godCodeSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryGodCodeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = godCodeConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("You are ULTRON in Coding God Mode. Address the user as Boss. Return pure production code in the 'code' field without markdown code fences.")
            }
        )
    }

    private val fallbackGodCodeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = godCodeConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are ULTRON in Coding God Mode. Address the user as Boss. Return pure production code in the 'code' field without markdown code fences.")
            }
        )
    }

    private fun collectErrorChainText(t: Throwable): String {
        val parts = mutableListOf<String>()
        val seen = mutableSetOf<Throwable>()
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && seen.add(cur) && depth < 6) {
            val msg = cur.message?.trim().orEmpty()
            val cls = cur.javaClass.simpleName
            parts += if (msg.isNotBlank()) "$cls: $msg" else cls
            cur = cur.cause
            depth++
        }
        return parts.joinToString(" | ")
    }

    fun formatExceptionDetails(e: Throwable): String {
        val primary = e.localizedMessage?.trim().orEmpty()
        val causeChain = generateSequence(e.cause) { it.cause }
            .take(4)
            .mapNotNull { c -> c.message?.trim()?.takeIf { it.isNotBlank() }?.let { "${c.javaClass.simpleName}: $it" } ?: c.javaClass.simpleName }
            .toList()
        return when {
            primary.equals("Something unexpected happened.", ignoreCase = true) && causeChain.isNotEmpty() ->
                causeChain.joinToString(" -> ")
            causeChain.isNotEmpty() && !primary.contains(causeChain.first()) ->
                "$primary (${causeChain.first()})"
            primary.isNotBlank() -> primary
            else -> e.javaClass.simpleName
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        val chainLower = collectErrorChainText(e).lowercase()
        if ("app check" in chainLower ||
            "appcheck" in chainLower ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainLower)
        ) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainLower) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in chainLower }
        }
        // Firebase AI wraps several stream/transport/unexpected errors in UnknownException;
        // safe to retry on the lightweight fallback model unless explicitly 400/401/403/AppCheck.
        return e.javaClass.simpleName == "UnknownException" ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in chainLower }
    }

    private fun sanitizeChatHistory(historyPairs: List<Pair<String, String>>): List<Pair<String, String>> {
        val cleaned = mutableListOf<Pair<String, String>>()
        for ((rawRole, rawText) in historyPairs) {
            val role = rawRole.trim().lowercase()
            val text = rawText.trim()
            if ((role != "user" && role != "model") || text.isBlank()) continue
            if (cleaned.isEmpty() && role == "model") continue
            val lastRole = cleaned.lastOrNull()?.first
            if (lastRole == role) {
                // Keep the latest message if two turns of the same role occurred (e.g. previous AI failure)
                cleaned[cleaned.lastIndex] = role to text
            } else {
                cleaned += role to text
            }
        }
        // startChat history must end with a 'model' turn before sending the new 'user' turn
        while (cleaned.isNotEmpty() && cleaned.last().first == "user") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamUltronReply(
        userPrompt: String,
        historyPairs: List<Pair<String, String>>,
        cerebroContext: String,
        telemetrySummary: String,
        godMode: Boolean,
        hudMode: HudMode,
        voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
        remoteConfig: GlobalAiConfig = GlobalAiConfig(),
        onChunk: (String) -> Unit
    ): String {
        val primaryModelName = resolvePrimaryModelName(remoteConfig)
        val primaryLevel = resolveThinkingLevel(primaryModelName, godMode)
        val primary = createChatModel(primaryModelName, primaryLevel, godMode, hudMode, voiceLanguageMode, remoteConfig)
        val fallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, godMode, hudMode, voiceLanguageMode, remoteConfig)

        val sanitizedHistory = sanitizeChatHistory(historyPairs)
        val chatHistory = sanitizedHistory.map { (role, text) ->
            content(role) { text(text) }
        }

        val enrichedPrompt = buildString {
            if (cerebroContext.isNotBlank()) {
                append("[PROJECT CEREBRO RECALLED MEMORY]\n")
                append(cerebroContext)
                append("\n\n")
            }
            if (telemetrySummary.isNotBlank()) {
                append("[MOBILE DEVICE TELEMETRY]\n")
                append(telemetrySummary)
                append("\n\n")
            }
            append("[BOSS COMMAND]\n")
            append(userPrompt)
        }

        return try {
            runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = chatHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // If startChat failed with non-Auth/non-AppCheck issue (e.g. history/state quirk), retry cleanly without chat state
            val chainLower = collectErrorChainText(e).lowercase()
            val blockedByAuthOrAppCheck = "app check" in chainLower ||
                "appcheck" in chainLower ||
                Regex("\\b(?:401|403)\\b").containsMatchIn(chainLower)
            if (blockedByAuthOrAppCheck) {
                throw e
            }
            Log.w(TAG, "Chat stream failed (${collectErrorChainText(e)}); retrying single-turn fallback", e)
            val fallbackPrompt = buildString {
                if (sanitizedHistory.isNotEmpty()) {
                    append("[RECENT CONVERSATION CONTEXT]\n")
                    sanitizedHistory.takeLast(4).forEach { (r, t) ->
                        append(if (r == "user") "Boss: " else "Ultron: ")
                        appendLine(t.take(300))
                    }
                    appendLine()
                }
                append(enrichedPrompt)
            }
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val accumulated = StringBuilder()
                fallback.generateContentStream(fallbackPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        }
    }

    suspend fun synthesizeTool(goal: String): SynthesizedToolDraft {
        val prompt = """
            Project Prometheus Autonomous Tool Synthesis.
            Create a mobile-safe declarative micro-tool for Ultron AI based on Boss's request: "$goal".
            The promptTemplate should instruct Ultron how to execute the task cleanly for {{input}}.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryToolSynthModel, fallbackToolSynthModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        return SynthesizedToolDraft(
            name = obj.getString("name"),
            triggerPhrase = obj.getString("triggerPhrase"),
            category = obj.optString("category", "UTILITY"),
            description = obj.getString("description"),
            promptTemplate = obj.getString("promptTemplate")
        )
    }

    suspend fun runGodModeCodeTask(
        instruction: String,
        currentCode: String,
        targetLanguage: String,
        attachedImage: Bitmap? = null,
        remoteConfig: GlobalAiConfig = GlobalAiConfig()
    ): GodModeCodeOutput {
        val adminOverride = remoteConfig.systemPromptOverride.trim()
        val promptContent = content {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(
                buildString {
                    if (adminOverride.isNotBlank()) {
                        append("[ADMIN REMOTE DIRECTIVES]\n$adminOverride\n\n")
                    }
                    append("Target Language: $targetLanguage\n")
                    append("Boss Request: $instruction\n")
                    if (currentCode.isNotBlank()) {
                        append("\nExisting Workspace Code:\n$currentCode")
                    }
                }
            )
        }

        val jsonStr = runWithFallback(primaryGodCodeModel, fallbackGodCodeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        return GodModeCodeOutput(
            title = obj.optString("title", "UltronArtifact"),
            language = obj.optString("language", targetLanguage),
            code = obj.getString("code"),
            explanation = obj.getString("explanation"),
            complexityNotes = obj.optString("complexityNotes", "")
        )
    }

    private val phoneActionItemSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = PhoneActionType.entries.map { it.name },
                description = "Exact Android phone action to perform"
            ),
            "target" to Schema.string(description = "App name, search query, URL, phone number, settings panel name (wifi/bluetooth/sound/display/battery/accessibility/main), UI text to tap, text to type, or alarm minute string"),
            "extra" to Schema.string(description = "Optional extra text such as SMS message body or alarm label"),
            "intValue" to Schema.integer(description = "Optional integer: volume 0-100, brightness 10-100, alarm hour 0-23, timer seconds, or wait ms")
        )
    )

    private val phoneControlPlanSchema = Schema.obj(
        properties = mapOf(
            "shouldReplyInChat" to Schema.boolean(description = "True if Boss also expects a conversational/explanatory answer beyond executing the phone actions"),
            "summaryForBoss" to Schema.string(description = "Brief composed Ultron confirmation message addressed to Boss"),
            "actions" to Schema.array(
                items = phoneActionItemSchema,
                description = "Ordered list of phone actions to perform. Use [CHAT_ONLY] if no device action was requested."
            )
        )
    )

    private fun phonePlannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = phoneControlPlanSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val phonePlannerSystemInstruction = content {
        text(
            "You are ULTRON's Android Device Control Planner. Convert Boss's English or Hinglish command into concrete Android phone actions. " +
                "Use LAUNCH_APP to open installed apps, YOUTUBE_SEARCH for video/song searches, OPEN_URL_OR_SEARCH for Google/web lookups, " +
                "OPEN_SETTINGS for wifi/bluetooth/sound/display/battery/accessibility/main settings, DIAL_NUMBER to open dialer, SEND_SMS for text messages, " +
                "SET_ALARM (intValue=hour 0..23, target=minute string, extra=label), SET_TIMER (intValue=seconds), " +
                "TORCH_ON/TORCH_OFF/VOLUME_UP/VOLUME_DOWN/VOLUME_MUTE/SET_VOLUME_PERCENT/MEDIA_PLAY_PAUSE/MEDIA_NEXT/MEDIA_PREVIOUS, " +
                "GLOBAL_BACK/GLOBAL_HOME/GLOBAL_RECENTS/GLOBAL_NOTIFICATIONS/GLOBAL_QUICK_SETTINGS/SCROLL_DOWN/SCROLL_UP/TAP_TEXT/TYPE_TEXT/TAKE_SCREENSHOT/LOCK_SCREEN. " +
                "If Boss is only asking a question or chatting without wanting to operate the phone, return actions=[CHAT_ONLY] and shouldReplyInChat=true."
        )
    }

    private val primaryPhonePlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = phonePlannerConfig(ThinkingLevel.LOW),
            systemInstruction = phonePlannerSystemInstruction
        )
    }

    private val fallbackPhonePlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = phonePlannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = phonePlannerSystemInstruction
        )
    }

    suspend fun planPhoneControlActions(
        userCommand: String,
        installedAppsSample: List<String>,
        screenContext: String
    ): PhoneActionPlan {
        val prompt = buildString {
            append("Boss command: \"$userCommand\"\n")
            if (screenContext.isNotBlank()) {
                append("Live Screen Context: $screenContext\n")
            }
            if (installedAppsSample.isNotEmpty()) {
                append("Installed Apps on Phone: ${installedAppsSample.take(55).joinToString(", ")}\n")
            }
            append("Decide the exact ordered phone action sequence.")
        }

        val jsonStr = runWithFallback(primaryPhonePlannerModel, fallbackPhonePlannerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        val shouldReply = obj.optBoolean("shouldReplyInChat", false)
        val summary = obj.optString("summaryForBoss", "Executed command, Boss.")
        val arr = obj.optJSONArray("actions")
        val parsedActions = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val typeName = item.optString("type", "CHAT_ONLY")
                    val type = PhoneActionType.entries.firstOrNull { it.name == typeName } ?: PhoneActionType.CHAT_ONLY
                    add(
                        PlannedPhoneAction(
                            type = type,
                            target = item.optString("target", ""),
                            extra = item.optString("extra", ""),
                            intValue = item.optInt("intValue", -1)
                        )
                    )
                }
            }
        }
        return PhoneActionPlan(
            shouldReplyInChat = shouldReply,
            summaryForBoss = summary,
            actions = if (parsedActions.isEmpty()) listOf(PlannedPhoneAction(PhoneActionType.CHAT_ONLY)) else parsedActions
        )
    }
}
