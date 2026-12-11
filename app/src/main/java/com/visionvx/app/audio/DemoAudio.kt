package com.visionvx.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Training-mode cues only. These are generated tones and spoken labels. They are NOT
 * derived from the microphone, from game audio, or from any detected sound.
 */
enum class DemoDirection(val leftGain: Double, val rightGain: Double, val freqHz: Double) {
    LEFT(1.0, 0.12, 880.0),
    RIGHT(0.12, 1.0, 880.0),
    FRONT(1.0, 1.0, 880.0),
    // A lower tone for "rear" is a training convention chosen for this demo only.
    REAR(1.0, 1.0, 440.0),
}

class DemoAudio(context: Context) {

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    /** Speaks a short label. Silently does nothing if the speech engine is unavailable. */
    fun speak(text: String, languageTag: String) {
        val engine = tts ?: return
        if (!ttsReady) return
        engine.setLanguage(Locale.forLanguageTag(languageTag))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vx_demo_cue")
    }

    /** Plays one generated stereo cue for [direction] at the given volume (0 to 1). */
    fun playCue(direction: DemoDirection, volume: Float, sharpTone: Boolean) {
        val sampleRate = 22050
        val durationMs = 260
        val frames = sampleRate * durationMs / 1000
        val fadeFrames = frames / 10
        val amplitude = volume.coerceIn(0f, 1f) * 0.6

        val buffer = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            val wave = sin(2 * PI * direction.freqHz * t).let { s ->
                if (sharpTone) (if (s >= 0) 1.0 else -1.0) else s
            }
            val envelope = when {
                i < fadeFrames -> i.toDouble() / fadeFrames
                i > frames - fadeFrames -> (frames - i).toDouble() / fadeFrames
                else -> 1.0
            }
            val sample = wave * amplitude * envelope * Short.MAX_VALUE
            buffer[2 * i] = (sample * direction.leftGain).toInt().toShort()
            buffer[2 * i + 1] = (sample * direction.rightGain).toInt().toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
        handler.postDelayed({ track.release() }, durationMs + 150L)
    }

    fun shutdown() {
        handler.removeCallbacksAndMessages(null)
        tts?.shutdown()
        tts = null
    }
}
