package com.personal.limoplay.map

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import com.personal.limoplay.diagnostics.CrashLogger
import java.util.Locale

/**
 * Speaks Vietnamese speed/camera alerts via TTS with a short ToneGenerator fallback
 * when Chinese HyperOS ROM lacks a Vietnamese TTS voice pack.
 */
class VoiceAlertPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var toneGenerator: ToneGenerator? = null
    @Volatile
    private var ttsReady = false

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("vi", "VN"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }.onFailure { ex ->
            CrashLogger.recordError("VoiceAlert", "TTS init failed", ex)
        }
    }

    fun speak(message: String) {
        if (ttsReady) {
            runCatching {
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "limoplay_alert")
            }.onFailure { playFallbackBeep() }
        } else {
            playFallbackBeep()
        }
    }

    private fun playFallbackBeep() {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75).also { toneGenerator = it }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        tts = null
        ttsReady = false
    }
}
