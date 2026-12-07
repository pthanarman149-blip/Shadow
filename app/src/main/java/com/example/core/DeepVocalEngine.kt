package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

private const val TAG = "DeepVocalEngine"

enum class SoundEffect {
    SYSTEM_BOOT,
    REPULSOR_CHARGE,
    RED_ALERT_SIREN,
    SONAR_PING,
    CHASSIS_TEST
}

/**
 * Project Deep-Vocal & Audio Matrix:
 * - Configures TextToSpeech with James Spader Ultron pitch/rate warp.
 * - Synthesizes real PCM audio via AudioTrack with dual metallic comb filters (8.5ms + 13.2ms),
 *   sub-octave vibranium bass (65-95 Hz), and soft-knee tanh saturation.
 */
class DeepVocalEngine(
    context: Context,
    private val scope: CoroutineScope
) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var warpEnabled = true
    private var warpIntensity = 0.55f

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _vocalAmplitude = MutableStateFlow(0f)
    val vocalAmplitude: StateFlow<Float> = _vocalAmplitude.asStateFlow()

    private var amplitudePulseJob: Job? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.US)
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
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

    fun updateWarpSettings(enabled: Boolean, intensity: Float) {
        warpEnabled = enabled
        warpIntensity = intensity.coerceIn(0f, 1f)
        applyVocalWarpParams()
    }

    private fun applyVocalWarpParams() {
        val engine = tts ?: return
        if (warpEnabled) {
            // James Spader Ultron chilled deep pitch & measured theatrical cadence
            val pitch = 0.85f - (warpIntensity * 0.28f) // 0.85 down to 0.57
            val rate = 0.94f - (warpIntensity * 0.10f)
            engine.setPitch(pitch.coerceIn(0.55f, 1.0f))
            engine.setSpeechRate(rate.coerceIn(0.75f, 1.05f))
        } else {
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)
        }
    }

    fun speak(rawText: String) {
        if (!ttsReady) return
        // Strip markdown code blocks so Ultron speaks concise prose instead of reading raw braces
        val cleanText = rawText
            .replace(Regex("```[\\s\\S]*?```"), " Code payload transmitted to your terminal, Boss. ")
            .replace(Regex("[*_`#>]"), "")
            .trim()
            .take(900)

        if (cleanText.isBlank()) return
        applyVocalWarpParams()
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "ultron_utt_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
        stopEnvelopePulse()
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
                            // Sub-octave vibranium bass (74 Hz) + robotic formant harmonic
                            0.45f * sin(2.0 * PI * 74.0 * t).toFloat() +
                                0.35f * sin(2.0 * PI * 148.0 * t).toFloat() +
                                0.20f * sin(2.0 * PI * 440.0 * t).toFloat()
                        }
                    }
                    raw[i] = signal * env
                }

                // Dual-stage metallic comb filter (8.5ms + 13.2ms) + soft-knee analog saturation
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
