package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppearanceConfig
import com.example.domain.CentrepieceStyle
import com.example.domain.GaugeStyle
import com.example.domain.GeminiVoiceActor
import com.example.domain.HudStylePreset
import com.example.domain.IntelligenceProvider
import com.example.domain.VoiceEngineProvider
import com.example.domain.VoiceLanguageMode
import com.example.domain.VoiceToneProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ultronDataStore by preferencesDataStore(name = "ultron_preferences")

data class UltronSettings(
    val voiceWarpEnabled: Boolean = true,
    val voiceWarpIntensity: Float = 0.55f,
    val voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
    val voiceToneProfile: VoiceToneProfile = VoiceToneProfile.HUMAN_NATURAL,
    val voiceEngineProvider: VoiceEngineProvider = VoiceEngineProvider.GEMINI_TTS,
    val geminiVoiceActor: GeminiVoiceActor = GeminiVoiceActor.CHARON,
    val voiceStylePrompt: String = "",
    val elevenLabsEnabled: Boolean = false,
    val elevenLabsVoiceId: String = UltronPreferences.DEFAULT_ELEVENLABS_VOICE_ID,
    val autoSpeakReplies: Boolean = true,
    val godModeEnabled: Boolean = false,
    val minorityGestureEnabled: Boolean = false,
    val homeAssistantUrl: String = "",
    val homeAssistantToken: String = "",
    val activeWorkspacePreset: String = "COGNITION",
    val intelligenceProvider: IntelligenceProvider = IntelligenceProvider.AUTO_CLOUD,
    val localLlmUrl: String = "http://127.0.0.1:8080",
    val localLlmModelName: String = "qwen3",
    val showTelemetryInTopBar: Boolean = true,
    val fullPhoneControlEnabled: Boolean = false,
    val appearance: AppearanceConfig = AppearanceConfig()
)

class UltronPreferences(private val context: Context) {
    companion object {
        const val DEFAULT_ELEVENLABS_VOICE_ID = "TsHrPyMlNFuIYnbODF01"
    }

    private object Keys {
        val VOICE_WARP_ENABLED = booleanPreferencesKey("voice_warp_enabled")
        val VOICE_WARP_INTENSITY = floatPreferencesKey("voice_warp_intensity")
        val VOICE_LANGUAGE_MODE = stringPreferencesKey("voice_language_mode")
        val VOICE_TONE_PROFILE = stringPreferencesKey("voice_tone_profile")
        val VOICE_ENGINE_PROVIDER = stringPreferencesKey("voice_engine_provider")
        val GEMINI_VOICE_ACTOR = stringPreferencesKey("gemini_voice_actor")
        val VOICE_STYLE_PROMPT = stringPreferencesKey("voice_style_prompt")
        val ELEVENLABS_ENABLED = booleanPreferencesKey("elevenlabs_enabled")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val GOD_MODE_ENABLED = booleanPreferencesKey("god_mode_enabled")
        val MINORITY_GESTURE_ENABLED = booleanPreferencesKey("minority_gesture_enabled")
        val HOME_ASSISTANT_URL = stringPreferencesKey("home_assistant_url")
        val HOME_ASSISTANT_TOKEN = stringPreferencesKey("home_assistant_token")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val INTELLIGENCE_PROVIDER = stringPreferencesKey("intelligence_provider")
        val LOCAL_LLM_URL = stringPreferencesKey("local_llm_url")
        val LOCAL_LLM_MODEL = stringPreferencesKey("local_llm_model")
        val SHOW_TELEMETRY_TOP_BAR = booleanPreferencesKey("show_telemetry_top_bar")
        val FULL_PHONE_CONTROL = booleanPreferencesKey("full_phone_control_enabled")

        val THEME_PRESET = stringPreferencesKey("app_theme_preset")
        val PRIMARY_ACCENT = longPreferencesKey("app_primary_accent")
        val SECONDARY_ACCENT = longPreferencesKey("app_secondary_accent")
        val USE_HUD_FONT = booleanPreferencesKey("app_use_hud_font")
        val USE_HUD_CARDS = booleanPreferencesKey("app_use_hud_cards")
        val CENTREPIECE_STYLE = stringPreferencesKey("app_centrepiece_style")
        val GAUGE_STYLE = stringPreferencesKey("app_gauge_style")
        val CORNER_RADIUS = intPreferencesKey("app_corner_radius")
        val GLOW_INTENSITY = floatPreferencesKey("app_glow_intensity")
    }

    val settingsFlow: Flow<UltronSettings> = context.ultronDataStore.data.map { prefs ->
        val provider = IntelligenceProvider.entries.firstOrNull {
            it.id == prefs[Keys.INTELLIGENCE_PROVIDER]
        } ?: IntelligenceProvider.AUTO_CLOUD

        val themePreset = HudStylePreset.entries.firstOrNull {
            it.id == prefs[Keys.THEME_PRESET]
        } ?: HudStylePreset.TACTICAL_HUD

        val centrepiece = CentrepieceStyle.entries.firstOrNull {
            it.id == prefs[Keys.CENTREPIECE_STYLE]
        } ?: CentrepieceStyle.REACTOR

        val gauge = GaugeStyle.entries.firstOrNull {
            it.id == prefs[Keys.GAUGE_STYLE]
        } ?: GaugeStyle.RINGS

        val voiceLang = VoiceLanguageMode.entries.firstOrNull {
            it.id == prefs[Keys.VOICE_LANGUAGE_MODE]
        } ?: VoiceLanguageMode.AUTO

        val voiceTone = VoiceToneProfile.entries.firstOrNull {
            it.id == prefs[Keys.VOICE_TONE_PROFILE]
        } ?: VoiceToneProfile.HUMAN_NATURAL

        val voiceEngine = VoiceEngineProvider.entries.firstOrNull {
            it.id == prefs[Keys.VOICE_ENGINE_PROVIDER]
        } ?: VoiceEngineProvider.GEMINI_TTS

        val geminiActor = GeminiVoiceActor.entries.firstOrNull {
            it.voiceName == prefs[Keys.GEMINI_VOICE_ACTOR]
        } ?: GeminiVoiceActor.CHARON

        UltronSettings(
            voiceWarpEnabled = prefs[Keys.VOICE_WARP_ENABLED] ?: true,
            voiceWarpIntensity = prefs[Keys.VOICE_WARP_INTENSITY] ?: 0.55f,
            voiceLanguageMode = voiceLang,
            voiceToneProfile = voiceTone,
            voiceEngineProvider = voiceEngine,
            geminiVoiceActor = geminiActor,
            voiceStylePrompt = prefs[Keys.VOICE_STYLE_PROMPT] ?: "",
            elevenLabsEnabled = voiceEngine == VoiceEngineProvider.ELEVENLABS,
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID]?.ifBlank { DEFAULT_ELEVENLABS_VOICE_ID }
                ?: DEFAULT_ELEVENLABS_VOICE_ID,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: true,
            godModeEnabled = prefs[Keys.GOD_MODE_ENABLED] ?: false,
            minorityGestureEnabled = prefs[Keys.MINORITY_GESTURE_ENABLED] ?: false,
            homeAssistantUrl = prefs[Keys.HOME_ASSISTANT_URL] ?: "",
            homeAssistantToken = prefs[Keys.HOME_ASSISTANT_TOKEN] ?: "",
            activeWorkspacePreset = prefs[Keys.ACTIVE_PRESET] ?: "COGNITION",
            intelligenceProvider = provider,
            localLlmUrl = prefs[Keys.LOCAL_LLM_URL] ?: "http://127.0.0.1:8080",
            localLlmModelName = prefs[Keys.LOCAL_LLM_MODEL] ?: "qwen3",
            showTelemetryInTopBar = prefs[Keys.SHOW_TELEMETRY_TOP_BAR] ?: true,
            fullPhoneControlEnabled = prefs[Keys.FULL_PHONE_CONTROL] ?: false,
            appearance = AppearanceConfig(
                themePreset = themePreset,
                primaryAccentHex = prefs[Keys.PRIMARY_ACCENT] ?: 0xFF00E5FF,
                secondaryAccentHex = prefs[Keys.SECONDARY_ACCENT] ?: 0xFFFF2A3B,
                useHudFont = prefs[Keys.USE_HUD_FONT] ?: true,
                useHudCards = prefs[Keys.USE_HUD_CARDS] ?: true,
                centrepieceStyle = centrepiece,
                gaugeStyle = gauge,
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 14,
                glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.85f
            )
        )
    }

    suspend fun setVoiceWarpEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.VOICE_WARP_ENABLED] = enabled }
    }

    suspend fun setVoiceWarpIntensity(intensity: Float) {
        context.ultronDataStore.edit { it[Keys.VOICE_WARP_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setVoiceLanguageMode(mode: VoiceLanguageMode) {
        context.ultronDataStore.edit { it[Keys.VOICE_LANGUAGE_MODE] = mode.id }
    }

    suspend fun setVoiceToneProfile(profile: VoiceToneProfile) {
        context.ultronDataStore.edit { it[Keys.VOICE_TONE_PROFILE] = profile.id }
    }

    suspend fun setVoiceEngineProvider(provider: VoiceEngineProvider) {
        context.ultronDataStore.edit {
            it[Keys.VOICE_ENGINE_PROVIDER] = provider.id
            it[Keys.ELEVENLABS_ENABLED] = provider == VoiceEngineProvider.ELEVENLABS
        }
    }

    suspend fun setGeminiVoiceActor(actor: GeminiVoiceActor) {
        context.ultronDataStore.edit { it[Keys.GEMINI_VOICE_ACTOR] = actor.voiceName }
    }

    suspend fun setVoiceStylePrompt(stylePrompt: String) {
        context.ultronDataStore.edit { it[Keys.VOICE_STYLE_PROMPT] = stylePrompt.trim() }
    }

    suspend fun setElevenLabsEnabled(enabled: Boolean) {
        context.ultronDataStore.edit {
            it[Keys.ELEVENLABS_ENABLED] = enabled
            it[Keys.VOICE_ENGINE_PROVIDER] = if (enabled) {
                VoiceEngineProvider.ELEVENLABS.id
            } else {
                VoiceEngineProvider.GEMINI_TTS.id
            }
        }
    }

    suspend fun setElevenLabsVoiceId(voiceId: String) {
        context.ultronDataStore.edit {
            it[Keys.ELEVENLABS_VOICE_ID] = voiceId.trim().ifBlank { DEFAULT_ELEVENLABS_VOICE_ID }
        }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.AUTO_SPEAK_REPLIES] = enabled }
    }

    suspend fun setGodModeEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.GOD_MODE_ENABLED] = enabled }
    }

    suspend fun setMinorityGestureEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.MINORITY_GESTURE_ENABLED] = enabled }
    }

    suspend fun setHomeAssistantConfig(url: String, token: String) {
        context.ultronDataStore.edit {
            it[Keys.HOME_ASSISTANT_URL] = url.trim().removeSuffix("/")
            it[Keys.HOME_ASSISTANT_TOKEN] = token.trim()
        }
    }

    suspend fun setActiveWorkspacePreset(preset: String) {
        context.ultronDataStore.edit { it[Keys.ACTIVE_PRESET] = preset }
    }

    suspend fun setIntelligenceProvider(provider: IntelligenceProvider) {
        context.ultronDataStore.edit { it[Keys.INTELLIGENCE_PROVIDER] = provider.id }
    }

    suspend fun setLocalLlmConfig(url: String, modelName: String) {
        context.ultronDataStore.edit {
            it[Keys.LOCAL_LLM_URL] = url.trim().removeSuffix("/")
            it[Keys.LOCAL_LLM_MODEL] = modelName.trim().ifBlank { "qwen3" }
        }
    }

    suspend fun setShowTelemetryInTopBar(show: Boolean) {
        context.ultronDataStore.edit { it[Keys.SHOW_TELEMETRY_TOP_BAR] = show }
    }

    suspend fun setFullPhoneControlEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.FULL_PHONE_CONTROL] = enabled }
    }

    suspend fun updateAppearance(config: AppearanceConfig) {
        context.ultronDataStore.edit {
            it[Keys.THEME_PRESET] = config.themePreset.id
            it[Keys.PRIMARY_ACCENT] = config.primaryAccentHex
            it[Keys.SECONDARY_ACCENT] = config.secondaryAccentHex
            it[Keys.USE_HUD_FONT] = config.useHudFont
            it[Keys.USE_HUD_CARDS] = config.useHudCards
            it[Keys.CENTREPIECE_STYLE] = config.centrepieceStyle.id
            it[Keys.GAUGE_STYLE] = config.gaugeStyle.id
            it[Keys.CORNER_RADIUS] = config.cornerRadiusDp.coerceIn(2, 24)
            it[Keys.GLOW_INTENSITY] = config.glowIntensity.coerceIn(0f, 1f)
        }
    }
}
