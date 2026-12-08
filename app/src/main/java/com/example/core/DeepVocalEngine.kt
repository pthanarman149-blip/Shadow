package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.UltronPreferences
import com.example.domain.GeminiVoiceActor
import com.example.domain.VoiceEngineProvider
import com.example.domain.VoiceLanguageMode
import com.example.domain.VoiceToneProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

private const val TAG = "DeepVocalEngine"
private const val ELEVENLABS_KEY_PLACEHOLDER = "ELEVENLABS_API_KEY_DEFAULT_VALUE"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val GEMINI_TTS_TIMEOUT_MS = 22_000L

enum class SoundEffect {
    SYSTEM_BOOT,
    REPULSOR_CHARGE,
    RED_ALERT_SIREN,
    SONAR_PING,
    CHASSIS_TEST
}

/**
 * Project Deep-Vocal & Neural Audio Matrix:
 * 1. Gemini Neural TTS (`gemini-3.1-flash-tts-preview` via Firebase AI Logic — zero extra API key,
 *    natural bilingual Hindi/English speech + director style prompting).
 * 2. ElevenLabs (`eleven_multilingual_v2`) with custom Voice ID when a valid `sk_...` key is
 *    configured in AI Studio Secrets.
 * 3. Offline Android TextToSpeech (`hi-IN` / `en-IN` / `en-US`) fallback.
 */
class DeepVocalEngine(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var warpEnabled = true
    private var warpIntensity = 0.35f
    private var languageMode = VoiceLanguageMode.AUTO
    private var toneProfile = VoiceToneProfile.HUMAN_NATURAL
    private var voiceEngineProvider = VoiceEngineProvider.GEMINI_TTS
    private var geminiVoiceActor = GeminiVoiceActor.CHARON
    private var voiceStylePrompt = ""
    private var elevenLabsVoiceId = UltronPreferences.DEFAULT_ELEVENLABS_VOICE_ID

    private var hindiLocaleAvailable = false
    private var indianEnglishAvailable = false

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private var activeMediaPlayer: MediaPlayer? = null
    private var activePcmTrack: AudioTrack? = null
    private var activeTempAudioFile: File? = null
    private var activeCloudVoiceJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _vocalAmplitude = MutableStateFlow(0f)
    val vocalAmplitude: StateFlow<Float> = _vocalAmplitude.asStateFlow()

    private val _lastVoiceStatus = MutableStateFlow<String?>(null)
    val lastVoiceStatus: StateFlow<String?> = _lastVoiceStatus.asStateFlow()

    private val _voiceStatusNotice = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val voiceStatusNotice: SharedFlow<String> = _voiceStatusNotice.asSharedFlow()

    private var amplitudePulseJob: Job? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val usRes = tts?.setLanguage(Locale.US)
                ttsReady = usRes != TextToSpeech.LANG_MISSING_DATA && usRes != TextToSpeech.LANG_NOT_SUPPORTED
                val hiRes = tts?.isLanguageAvailable(Locale("hi", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                hindiLocaleAvailable = hiRes >= TextToSpeech.LANG_AVAILABLE
                val inRes = tts?.isLanguageAvailable(Locale("en", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                indianEnglishAvailable = inRes >= TextToSpeech.LANG_AVAILABLE

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startEnvelopePulse()
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopEnvelopePulse()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopEnvelopePulse()
                    }
                })
                applyVocalWarpParams()
            } else {
                Log.w(TAG, "TTS initialization status: $status")
            }
        }
    }

    fun isElevenLabsKeyConfigured(): Boolean {
        val key = BuildConfig.ELEVENLABS_API_KEY.trim()
        if (key.isEmpty() || key == ELEVENLABS_KEY_PLACEHOLDER) return false
        // ElevenLabs Voice IDs are 20-char alphanumeric strings; API keys begin with sk_
        if (key.length == 20 && !key.startsWith("sk_")) return false
        return true
    }

    fun elevenLabsKeyDiagnostic(): String {
        val key = BuildConfig.ELEVENLABS_API_KEY.trim()
        return when {
            key.isEmpty() || key == ELEVENLABS_KEY_PLACEHOLDER ->
                "Add ELEVENLABS_API_KEY (starts with sk_...) in AI Studio Secrets."
            key.length == 20 && !key.startsWith("sk_") ->
                "ELEVENLABS_API_KEY starts with '${key.take(3)}' (20 chars) — looks like a Voice ID, not an sk_... API key."
            else -> "ElevenLabs sk_... key active • Voice ID $elevenLabsVoiceId"
        }
    }

    fun updateWarpSettings(
        enabled: Boolean,
        intensity: Float,
        langMode: VoiceLanguageMode = languageMode,
        tone: VoiceToneProfile = toneProfile,
        engineProvider: VoiceEngineProvider = voiceEngineProvider,
        geminiActor: GeminiVoiceActor = geminiVoiceActor,
        stylePrompt: String = voiceStylePrompt,
        voiceId: String = elevenLabsVoiceId
    ) {
        warpEnabled = enabled
        warpIntensity = intensity.coerceIn(0f, 1f)
        languageMode = langMode
        toneProfile = tone
        voiceEngineProvider = engineProvider
        geminiVoiceActor = geminiActor
        voiceStylePrompt = stylePrompt.trim()
        elevenLabsVoiceId = voiceId.trim().ifBlank { UltronPreferences.DEFAULT_ELEVENLABS_VOICE_ID }
        applyVocalWarpParams()
    }

    private fun applyVocalWarpParams() {
        val engine = tts ?: return
        if (warpEnabled) {
            val offset = (warpIntensity - 0.5f) * 0.14f
            val pitch = (toneProfile.pitch - offset).coerceIn(0.62f, 1.10f)
            val rate = toneProfile.speechRate.coerceIn(0.82f, 1.12f)
            engine.setPitch(pitch)
            engine.setSpeechRate(rate)
        } else {
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)
        }
    }

    fun speak(rawText: String, forceHindi: Boolean? = null) {
        val cleanText = rawText
            .replace(Regex("```[\\s\\S]*?```"), " Code payload transmitted to your terminal, Boss. ")
            .replace(Regex("[*_`#>]"), "")
            .trim()
            .take(850)

        if (cleanText.isBlank()) return

        stopSpeaking()

        when (voiceEngineProvider) {
            VoiceEngineProvider.GEMINI_TTS -> {
                speakWithGeminiTts(cleanText, forceHindi)
            }
            VoiceEngineProvider.ELEVENLABS -> {
                if (!isElevenLabsKeyConfigured()) {
                    val msg = "${elevenLabsKeyDiagnostic()} Using Gemini Neural AI."
                    _lastVoiceStatus.value = msg
                    _voiceStatusNotice.tryEmit(msg)
                    speakWithGeminiTts(cleanText, forceHindi)
                } else {
                    speakWithElevenLabs(cleanText, forceHindi)
                }
            }
            VoiceEngineProvider.DEVICE_TTS -> {
                _lastVoiceStatus.value = "Playing offline device voice"
                speakWithDeviceTts(cleanText, forceHindi)
            }
        }
    }

    private fun buildGeminiSpeechPrompt(cleanText: String, forceHindi: Boolean?): String {
        val customDir = voiceStylePrompt.trim()
        val toneDir = when {
            customDir.isNotEmpty() -> customDir
            toneProfile == VoiceToneProfile.ANIME_SHARP ->
                "Speak with a sharp, charismatic, composed anime-king voice, crisp pacing, and natural human emotion"
            toneProfile == VoiceToneProfile.DEEP_CINEMATIC ->
                "Speak with a deep, calm, resonant, cinematic AI sovereign voice and confident pacing"
            else ->
                "Speak in a natural, calm, warm human voice with smooth conversational pacing"
        }
        val langHint = when {
            forceHindi == true || languageMode == VoiceLanguageMode.HINDI ->
                "Use natural Hindi pronunciation cleanly"
            forceHindi == false || languageMode == VoiceLanguageMode.ENGLISH ->
                "Use natural English pronunciation cleanly"
            else ->
                "Pronounce Hindi, Hinglish, and English words naturally as spoken"
        }
        return "$toneDir. $langHint: $cleanText"
    }

    @OptIn(PublicPreviewAPI::class)
    private fun speakWithGeminiTts(cleanText: String, forceHindi: Boolean?) {
        val actorSnapshot = geminiVoiceActor
        val promptText = buildGeminiSpeechPrompt(cleanText, forceHindi)
        _lastVoiceStatus.value = "Synthesizing Gemini Neural Voice (${actorSnapshot.voiceName})..."

        activeCloudVoiceJob = scope.launch {
            var tempFile: File? = null
            try {
                val (audioBytes, mimeType) = withTimeout(GEMINI_TTS_TIMEOUT_MS) {
                    val ttsModel = Firebase.ai.generativeModel(
                        modelName = GEMINI_TTS_MODEL,
                        generationConfig = generationConfig {
                            responseModalities = listOf(ResponseModality.AUDIO)
                            speechConfig = SpeechConfig(
                                voice = com.google.firebase.ai.type.Voice(actorSnapshot.voiceName)
                            )
                        }
                    )
                    val response = ttsModel.generateContent(promptText)
                    val part = response.inlineDataParts.firstOrNull()
                        ?: throw IllegalStateException("Gemini TTS returned no audio stream.")
                    part.inlineData to part.mimeType.lowercase()
                }

                _lastVoiceStatus.value = "Gemini Neural AI active (${actorSnapshot.voiceName})"

                if ("wav" in mimeType || "mp3" in mimeType || "mpeg" in mimeType || "ogg" in mimeType || "aac" in mimeType) {
                    val ext = when {
                        "mp3" in mimeType || "mpeg" in mimeType -> "mp3"
                        "ogg" in mimeType -> "ogg"
                        else -> "wav"
                    }
                    tempFile = withContext(Dispatchers.IO) {
                        File(appContext.cacheDir, "ultron_gemini_${System.currentTimeMillis()}.$ext").apply {
                            writeBytes(audioBytes)
                        }
                    }
                    activeTempAudioFile = tempFile
                    playAudioFileWithMediaPlayer(tempFile, cleanText, forceHindi)
                } else {
                    val sampleRate = Regex("rate=(\\d+)").find(mimeType)
                        ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
                    playRawPcm16(audioBytes, sampleRate)
                }
            } catch (e: CancellationException) {
                tempFile?.delete()
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini TTS failed, falling back to device TTS: ${e.message}", e)
                tempFile?.delete()
                val errMsg = "Gemini TTS error: ${e.localizedMessage ?: "Network/App Check error"} — using offline voice."
                _lastVoiceStatus.value = errMsg
                _voiceStatusNotice.tryEmit(errMsg)
                speakWithDeviceTts(cleanText, forceHindi)
            }
        }
    }

    private suspend fun playRawPcm16(pcmBytes: ByteArray, sampleRate: Int) {
        if (pcmBytes.size < 4) return
        releaseAudioPlaybackOnly()
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcmBytes.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        activePcmTrack = track
        track.write(pcmBytes, 0, pcmBytes.size)
        track.play()
        _isSpeaking.value = true
        startEnvelopePulse()

        val durationMs = ((pcmBytes.size.toLong() * 1000L) / (sampleRate * 2L)).coerceAtLeast(250L) + 180L
        try {
            delay(durationMs)
        } finally {
            _isSpeaking.value = false
            stopEnvelopePulse()
            releaseAudioPlaybackOnly()
        }
    }

    private fun speakWithElevenLabs(cleanText: String, forceHindi: Boolean?) {
        val voiceIdSnapshot = elevenLabsVoiceId
        val apiKey = BuildConfig.ELEVENLABS_API_KEY.trim()
        val toneSnapshot = toneProfile
        _lastVoiceStatus.value = "Synthesizing ElevenLabs ($voiceIdSnapshot)..."

        activeCloudVoiceJob = scope.launch {
            var tempFile: File? = null
            try {
                val mp3Bytes = withContext(Dispatchers.IO) {
                    val stability = when (toneSnapshot) {
                        VoiceToneProfile.HUMAN_NATURAL -> 0.48
                        VoiceToneProfile.ANIME_SHARP -> 0.36
                        VoiceToneProfile.DEEP_CINEMATIC -> 0.62
                    }
                    val style = when (toneSnapshot) {
                        VoiceToneProfile.HUMAN_NATURAL -> 0.28
                        VoiceToneProfile.ANIME_SHARP -> 0.55
                        VoiceToneProfile.DEEP_CINEMATIC -> 0.42
                    }
                    val bodyJson = JSONObject().apply {
                        put("text", cleanText)
                        put("model_id", "eleven_multilingual_v2")
                        put(
                            "voice_settings",
                            JSONObject().apply {
                                put("stability", stability)
                                put("similarity_boost", 0.78)
                                put("style", style)
                                put("use_speaker_boost", true)
                            }
                        )
                    }.toString()

                    val encodedVoiceId = URLEncoder.encode(voiceIdSnapshot, "UTF-8")
                    val request = Request.Builder()
                        .url("https://api.elevenlabs.io/v1/text-to-speech/$encodedVoiceId?output_format=mp3_44100_128")
                        .addHeader("xi-api-key", apiKey)
                        .addHeader("Accept", "audio/mpeg")
                        .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    httpClient.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val errMsg = when (resp.code) {
                                401 -> "ElevenLabs rejected key (401). Check sk_... ELEVENLABS_API_KEY in Secrets."
                                404 -> "ElevenLabs Voice ID '$voiceIdSnapshot' not found (404)."
                                429 -> "ElevenLabs quota/rate limit reached (429)."
                                else -> "ElevenLabs TTS failed (HTTP ${resp.code})."
                            }
                            throw IllegalStateException(errMsg)
                        }
                        resp.body?.bytes() ?: throw IllegalStateException("Empty ElevenLabs audio payload.")
                    }
                }

                tempFile = withContext(Dispatchers.IO) {
                    File(appContext.cacheDir, "ultron_11labs_${System.currentTimeMillis()}.mp3").apply {
                        writeBytes(mp3Bytes)
                    }
                }
                activeTempAudioFile = tempFile
                _lastVoiceStatus.value = "ElevenLabs active ($voiceIdSnapshot)"
                playAudioFileWithMediaPlayer(tempFile, cleanText, forceHindi)
            } catch (e: CancellationException) {
                tempFile?.delete()
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "ElevenLabs voiceover failed, switching to Gemini TTS: ${e.message}")
                tempFile?.delete()
                val msg = "${e.message ?: "ElevenLabs failed"} — switched to Gemini Neural AI."
                _lastVoiceStatus.value = msg
                _voiceStatusNotice.tryEmit(msg)
                speakWithGeminiTts(cleanText, forceHindi)
            }
        }
    }

    private fun playAudioFileWithMediaPlayer(file: File, fallbackText: String, forceHindi: Boolean?) {
        try {
            releaseAudioPlaybackOnly()
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _isSpeaking.value = false
                    stopEnvelopePulse()
                    releaseAudioPlaybackOnly()
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                    _isSpeaking.value = false
                    stopEnvelopePulse()
                    releaseAudioPlaybackOnly()
                    speakWithDeviceTts(fallbackText, forceHindi)
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = mp
            _isSpeaking.value = true
            startEnvelopePulse()
        } catch (e: Exception) {
            Log.w(TAG, "Audio playback failed: ${e.message}")
            releaseAudioPlaybackOnly()
            speakWithDeviceTts(fallbackText, forceHindi)
        }
    }

    private fun speakWithDeviceTts(cleanText: String, forceHindi: Boolean?) {
        if (!ttsReady) return
        val engine = tts ?: return

        val targetLocale = resolveLocaleForText(cleanText, forceHindi)
        try {
            engine.language = targetLocale
            pickBestVoiceForLocale(engine, targetLocale)?.let { preferredVoice ->
                engine.voice = preferredVoice
            }
        } catch (e: Exception) {
            Log.w(TAG, "Locale/voice selection fallback: ${e.message}")
        }

        applyVocalWarpParams()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "ultron_utt_${System.currentTimeMillis()}")
    }

    fun testVoiceSample(hindiSample: Boolean) {
        if (hindiSample) {
            speak(
                "नमस्ते बॉस। मैं शैडो अल्ट्रॉन हूँ, हिंदी और इंग्लिश वॉइसओवर अब एक्टिव है।",
                forceHindi = true
            )
        } else {
            speak(
                "Systems online, Boss. Neural voice synthesis calibrated and ready for your command.",
                forceHindi = false
            )
        }
    }

    private fun resolveLocaleForText(text: String, forceHindi: Boolean?): Locale {
        if (forceHindi == true) {
            return when {
                hindiLocaleAvailable -> Locale("hi", "IN")
                indianEnglishAvailable -> Locale("en", "IN")
                else -> Locale.US
            }
        }
        if (forceHindi == false) {
            return Locale.US
        }

        return when (languageMode) {
            VoiceLanguageMode.HINDI -> {
                when {
                    hindiLocaleAvailable && containsDevanagari(text) -> Locale("hi", "IN")
                    indianEnglishAvailable -> Locale("en", "IN")
                    hindiLocaleAvailable -> Locale("hi", "IN")
                    else -> Locale.US
                }
            }
            VoiceLanguageMode.ENGLISH -> Locale.US
            VoiceLanguageMode.AUTO -> {
                when {
                    containsDevanagari(text) && hindiLocaleAvailable -> Locale("hi", "IN")
                    looksLikeHinglish(text) && indianEnglishAvailable -> Locale("en", "IN")
                    else -> Locale.US
                }
            }
        }
    }

    private fun containsDevanagari(text: String): Boolean {
        return text.any { it in '\u0900'..'\u097F' }
    }

    private fun looksLikeHinglish(text: String): Boolean {
        val lower = " ${text.lowercase()} "
        val markers = listOf(
            " hai ", " hain ", " karo ", " kar ", " kya ", " aap ", " main ",
            " mein ", " nahi ", " haan ", " chalu ", " kholo ", " band ", " baje ", " namaste "
        )
        return markers.any { it in lower }
    }

    private fun pickBestVoiceForLocale(engine: TextToSpeech, locale: Locale): Voice? {
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (voices.isEmpty()) return null

        val matching = voices.filter { v ->
            v.locale.language.equals(locale.language, ignoreCase = true) &&
                (locale.country.isBlank() || v.locale.country.equals(locale.country, ignoreCase = true))
        }.ifEmpty {
            voices.filter { it.locale.language.equals(locale.language, ignoreCase = true) }
        }
        if (matching.isEmpty()) return null

        return matching.maxByOrNull { v ->
            var score = 0
            if (!v.isNetworkConnectionRequired) score += 20
            if (v.quality >= Voice.QUALITY_HIGH) score += 15
            val n = v.name.lowercase()
            if ("-hid-" in n || "-hie-" in n || "-ene-" in n || "-iom-" in n || "-tpf-" in n || "male" in n) score += 25
            score
        }
    }

    fun stopSpeaking() {
        activeCloudVoiceJob?.cancel()
        activeCloudVoiceJob = null
        releaseAudioPlaybackOnly()
        tts?.stop()
        _isSpeaking.value = false
        stopEnvelopePulse()
    }

    private fun releaseAudioPlaybackOnly() {
        try {
            activeMediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }
        try {
            activePcmTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            activePcmTrack = null
        }
        try {
            activeTempAudioFile?.delete()
        } catch (_: Exception) {
        } finally {
            activeTempAudioFile = null
        }
    }

    private fun startEnvelopePulse() {
        amplitudePulseJob?.cancel()
        amplitudePulseJob = scope.launch {
            var phase = 0f
            while (isActive && _isSpeaking.value) {
                phase += 0.35f
                val envelope = (0.45f + 0.35f * kotlin.math.abs(sin(phase.toDouble())).toFloat() +
                    0.20f * kotlin.math.abs(sin((phase * 2.3f).toDouble())).toFloat()).coerceIn(0.15f, 1f)
                _vocalAmplitude.value = envelope
                delay(33L)
            }
            _vocalAmplitude.value = 0f
        }
    }

    private fun stopEnvelopePulse() {
        amplitudePulseJob?.cancel()
        _vocalAmplitude.value = 0f
    }

    fun playEffect(effect: SoundEffect) {
        scope.launch(Dispatchers.Default) {
            try {
                val sampleRate = 22050
                val durationSec = when (effect) {
                    SoundEffect.SYSTEM_BOOT -> 0.55f
                    SoundEffect.REPULSOR_CHARGE -> 0.65f
                    SoundEffect.RED_ALERT_SIREN -> 0.75f
                    SoundEffect.SONAR_PING -> 0.50f
                    SoundEffect.CHASSIS_TEST -> 0.90f
                }
                val numSamples = (sampleRate * durationSec).toInt()
                val raw = FloatArray(numSamples)

                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val env = when (effect) {
                        SoundEffect.SONAR_PING -> kotlin.math.exp((-4.5f * t).toDouble()).toFloat()
                        else -> {
                            val fadeIn = (t / 0.04f).coerceAtMost(1f)
                            val fadeOut = ((durationSec - t) / 0.08f).coerceIn(0f, 1f)
                            fadeIn * fadeOut
                        }
                    }

                    val signal = when (effect) {
                        SoundEffect.SYSTEM_BOOT -> {
                            val freq = 140f + t * 520f
                            0.45f * sin(2.0 * PI * freq * t).toFloat() +
                                0.30f * sin(2.0 * PI * 72.0 * t).toFloat()
                        }
                        SoundEffect.REPULSOR_CHARGE -> {
                            val freq = 180f + (t * t) * 2400f
                            0.55f * sin(2.0 * PI * freq * t).toFloat() +
                                0.25f * sin(2.0 * PI * (freq * 0.5f) * t).toFloat()
                        }
                        SoundEffect.RED_ALERT_SIREN -> {
                            val mod = sin(2.0 * PI * 4.5 * t).toFloat()
                            val freq = 520f + 240f * mod
                            0.55f * sin(2.0 * PI * freq * t).toFloat()
                        }
                        SoundEffect.SONAR_PING -> {
                            0.65f * sin(2.0 * PI * 1180.0 * t).toFloat() +
                                0.20f * sin(2.0 * PI * 590.0 * t).toFloat()
                        }
                        SoundEffect.CHASSIS_TEST -> {
                            0.45f * sin(2.0 * PI * 74.0 * t).toFloat() +
                                0.35f * sin(2.0 * PI * 148.0 * t).toFloat() +
                                0.20f * sin(2.0 * PI * 440.0 * t).toFloat()
                        }
                    }
                    raw[i] = signal * env
                }

                val d1 = (0.0085f * sampleRate).toInt()
                val d2 = (0.0132f * sampleRate).toInt()
                val feedback = 0.28f + warpIntensity * 0.30f
                val pcm = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    var s = raw[i]
                    if (warpEnabled || effect == SoundEffect.CHASSIS_TEST) {
                        if (i >= d1) s += raw[i - d1] * feedback
                        if (i >= d2) s += raw[i - d2] * (feedback * 0.72f)
                        s = tanh((s * (1.2f + warpIntensity * 0.8f)).toDouble()).toFloat()
                    }
                    pcm[i] = (s.coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay((durationSec * 1000f).toLong() + 120L)
                track.stop()
                track.release()
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack synthesis skipped: ${e.message}")
            }
        }
    }

    fun release() {
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }
}
