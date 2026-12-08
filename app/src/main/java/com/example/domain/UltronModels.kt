package com.example.domain

enum class HudMode(
    val code: String,
    val label: String,
    val subtitle: String,
    val accentHex: Long
) {
    COGNITION("COGNITION", "Neural Core", "Balanced tactical intelligence", 0xFF00E5FF),
    CODE("CODE", "God Mode", "Autonomous systems & code architect", 0xFFFF2A3B),
    SEARCH("SEARCH", "Recon & RAG", "Semantic recall & grounded web probe", 0xFF00E5FF),
    SENTRY("SENTRY", "Cyber Sentry", "Perimeter network & security audit", 0xFFFF2A3B),
    MATRIX("MATRIX", "Chronos Matrix", "Overdrive thermals & session telemetry", 0xFFFFB020),
    SONIC("SONIC", "Deep-Vocal", "Robotic DSP & audio synthesis", 0xFFB388FF),
    PURGE("PURGE", "Purge Protocol", "Memory cleanup & cache audit", 0xFF00E676),
    GHOST("GHOST", "Minority Touch", "Spatial proximity & motion triggers", 0xFF00E5FF);

    companion object {
        fun fromCode(code: String): HudMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: COGNITION
    }
}

enum class WorkspacePreset(
    val id: String,
    val title: String,
    val hinglishHint: String,
    val hudMode: HudMode,
    val targetBrightness: Float,
    val iotPreset: String,
    val directive: String
) {
    CODING_GOD(
        id = "CODING_GOD",
        title = "Coding God Mode",
        hinglishHint = "\"Ultron, coding god mode on karo\"",
        hudMode = HudMode.CODE,
        targetBrightness = 0.85f,
        iotPreset = "cyan",
        directive = "Autonomous Principal Engineer active. Prioritize zero-bug architecture, edge cases, and production Kotlin/Python/TS code."
    ),
    CYBER_AUDIT(
        id = "CYBER_AUDIT",
        title = "Cyber Sentry",
        hinglishHint = "\"Security scan shuru karo\"",
        hudMode = HudMode.SENTRY,
        targetBrightness = 0.90f,
        iotPreset = "crimson",
        directive = "Perimeter defense & network vulnerability reconnaissance active."
    ),
    RESEARCH_FOCUS(
        id = "RESEARCH_FOCUS",
        title = "Research & Study",
        hinglishHint = "\"Aaj padhai karni hai\"",
        hudMode = HudMode.SEARCH,
        targetBrightness = 0.65f,
        iotPreset = "amber",
        directive = "Deep synthesis, semantic Cerebro RAG recall, and concise architectural explanations."
    ),
    CINEMA_CHILL(
        id = "CINEMA_CHILL",
        title = "Chill / Cinema",
        hinglishHint = "\"Chill mode / movie dekhni hai\"",
        hudMode = HudMode.SONIC,
        targetBrightness = 0.35f,
        iotPreset = "amber",
        directive = "Low-glare cinema acoustics and relaxed theatrical Ultron banter."
    ),
    STEALTH_BLACKOUT(
        id = "STEALTH_BLACKOUT",
        title = "Stealth Blackout",
        hinglishHint = "\"Lockdown / stealth protocol\"",
        hudMode = HudMode.PURGE,
        targetBrightness = 0.12f,
        iotPreset = "stealth",
        directive = "Minimal power signature, dimmed screen, muted emissions."
    )
}

enum class GodModePreset(
    val id: String,
    val label: String,
    val promptPrefix: String
) {
    ARCHITECT("ARCHITECT", "Architect", "Design a complete, modular production architecture with clean interfaces, state flow, and error handling for: "),
    DEBUG("DEBUG", "Debug Fix", "Find every root cause, race condition, and edge case in this code/traceback and return the corrected drop-in code: "),
    OPTIMIZE("OPTIMIZE", "Optimize O(n)", "Refactor and optimize this code for minimal allocations, time complexity, and mobile battery/CPU efficiency: "),
    SECURITY("SECURITY", "Sec Audit", "Perform a zero-trust security audit (injections, leaks, auth, concurrency) and provide hardened code for: "),
    CONVERT("CONVERT", "Py -> Kotlin", "Convert this Python / desktop Ultron script into idiomatic, mobile-optimized Kotlin + Jetpack Compose: "),
    TESTS("TESTS", "Unit Tests", "Generate comprehensive JUnit4 + Coroutines unit tests covering happy paths and edge failures for: ")
}

enum class CodeLanguage(val label: String, val extension: String) {
    KOTLIN("Kotlin", "kt"),
    PYTHON("Python", "py"),
    TYPESCRIPT("TypeScript", "ts"),
    SQL("SQL", "sql"),
    BASH("Bash", "sh"),
    JSON("JSON", "json")
}

enum class IntelligenceProvider(val id: String, val label: String, val subtitle: String) {
    AUTO_CLOUD("AUTO_CLOUD", "Auto (Cloud Gemini)", "Firebase AI Logic primary + Lite failover"),
    OFFLINE_LOCAL("OFFLINE_LOCAL", "Offline (Qwen / Llamafile)", "Localhost or LAN llama.cpp / Ollama server")
}

enum class HudStylePreset(val id: String, val label: String) {
    MODERN("MODERN", "Modern"),
    TACTICAL_HUD("TACTICAL_HUD", "Cyber HUD")
}

enum class CentrepieceStyle(val id: String, val label: String) {
    ORB("ORB", "Orb"),
    REACTOR("REACTOR", "Human Avatar")
}

enum class GaugeStyle(val id: String, val label: String) {
    BARS("BARS", "Bars"),
    RINGS("RINGS", "Rings")
}

data class AppearanceConfig(
    val themePreset: HudStylePreset = HudStylePreset.TACTICAL_HUD,
    val primaryAccentHex: Long = 0xFF00E5FF,
    val secondaryAccentHex: Long = 0xFFFF2A3B,
    val useHudFont: Boolean = true,
    val useHudCards: Boolean = true,
    val centrepieceStyle: CentrepieceStyle = CentrepieceStyle.REACTOR,
    val gaugeStyle: GaugeStyle = GaugeStyle.RINGS,
    val cornerRadiusDp: Int = 14,
    val glowIntensity: Float = 0.85f
)

data class OpenSourceModelSpec(
    val id: String,
    val name: String,
    val family: String, // "Qwen", "Llama", "DeepSeek", "SmolLM"
    val quant: String,
    val approxSizeLabel: String,
    val ramRequiredGb: String,
    val description: String,
    val fileName: String,
    val downloadUrl: String
)

data class DownloadedGgufModel(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val isValidGguf: Boolean,
    val ggufVersion: Int,
    val tensorCount: Long,
    val kvCount: Long
)

data class ModelDownloadProgress(
    val modelId: String,
    val modelName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val isDownloading: Boolean,
    val error: String? = null
)

data class PhoneTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val freeStorageGb: Float = 0f,
    val networkType: String = "Unknown",
    val localIpAddress: String = "127.0.0.1",
    val activeSessionMinutes: Int = 0,
    val fatigueAlert: Boolean = false
)

data class CyberAuditResult(
    val target: String,
    val localIp: String,
    val networkInterfaces: List<String>,
    val openPorts: List<Int>,
    val httpStatus: String,
    val tlsInfo: String,
    val securityScore: Int,
    val timestamp: Long = System.currentTimeMillis()
)

enum class PhoneActionType {
    CHAT_ONLY,
    LAUNCH_APP,
    OPEN_SETTINGS,
    OPEN_URL_OR_SEARCH,
    YOUTUBE_SEARCH,
    MAPS_NAVIGATE,
    DIAL_NUMBER,
    SEND_SMS,
    TORCH_ON,
    TORCH_OFF,
    TORCH_TOGGLE,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    SET_VOLUME_PERCENT,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREVIOUS,
    SET_ALARM,
    SET_TIMER,
    SET_BRIGHTNESS_PERCENT,
    GLOBAL_BACK,
    GLOBAL_HOME,
    GLOBAL_RECENTS,
    GLOBAL_NOTIFICATIONS,
    GLOBAL_QUICK_SETTINGS,
    TAKE_SCREENSHOT,
    LOCK_SCREEN,
    SCROLL_DOWN,
    SCROLL_UP,
    TAP_TEXT,
    TYPE_TEXT,
    WAIT_MS
}

data class PlannedPhoneAction(
    val type: PhoneActionType,
    val target: String = "",
    val extra: String = "",
    val intValue: Int = -1
)

data class PhoneActionPlan(
    val shouldReplyInChat: Boolean,
    val summaryForBoss: String,
    val actions: List<PlannedPhoneAction>
)

data class PhoneActionLog(
    val id: Long = System.nanoTime(),
    val timestamp: Long = System.currentTimeMillis(),
    val actionName: String,
    val detail: String,
    val success: Boolean
)

data class InstalledAppEntry(
    val appName: String,
    val packageName: String
)

enum class VoiceLanguageMode(val id: String, val label: String) {
    AUTO("AUTO", "Auto (Hindi + English)"),
    HINDI("HINDI", "Hindi (HI-IN)"),
    ENGLISH("ENGLISH", "English (EN)")
}

enum class VoiceToneProfile(
    val id: String,
    val label: String,
    val pitch: Float,
    val speechRate: Float
) {
    HUMAN_NATURAL("HUMAN_NATURAL", "Human Calm", 0.94f, 1.0f),
    ANIME_SHARP("ANIME_SHARP", "Shadow / Anime", 0.85f, 0.96f),
    DEEP_CINEMATIC("DEEP_CINEMATIC", "Deep Boss", 0.72f, 0.91f)
}

enum class VoiceEngineProvider(
    val id: String,
    val label: String,
    val subtitle: String
) {
    GEMINI_TTS("GEMINI_TTS", "Gemini Neural AI", "gemini-3.1-flash-tts-preview • Hindi & English, No API key"),
    ELEVENLABS("ELEVENLABS", "ElevenLabs", "Voice ID TsHrPyMlNFuIYnbODF01 (Needs sk_... key in Secrets)"),
    DEVICE_TTS("DEVICE_TTS", "Offline Device", "Built-in Android TextToSpeech fallback")
}

enum class GeminiVoiceActor(val voiceName: String, val label: String) {
    CHARON("Charon", "Charon (Calm Deep Male)"),
    FENRIR("Fenrir", "Fenrir (Bold Anime Leader)"),
    ORUS("Orus", "Orus (Firm Tactical Male)"),
    PUCK("Puck", "Puck (Natural Expressive)"),
    UMBRIEL("Umbriel", "Umbriel (Smooth Low Male)"),
    KORE("Kore", "Kore (Clear Natural Female)"),
    ZEPHYR("Zephyr", "Zephyr (Bright Neutral)")
}


