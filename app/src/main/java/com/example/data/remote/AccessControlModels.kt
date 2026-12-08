package com.example.data.remote

object UltronAiModelDefaults {
    val ALLOWED_MODELS = listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite")
}

data class GlobalAiConfig(
    val aiEnabled: Boolean = true,
    val maintenanceMessage: String = "Ultron Neural Core is paused.",
    val systemPromptOverride: String = "",
    val replaceDefaultPersona: Boolean = false,
    val defaultModel: String = "gemini-4-hydrogen",
    val allowGodMode: Boolean = true,
    val allowPhoneControl: Boolean = true,
    val forceVoiceEngine: String = "AUTO",
    val defaultGeminiVoice: String = "Charon",
    val voiceStyleDirective: String = "",
    val welcomeBanner: String = "",
    val updatedByEmail: String = ""
)
