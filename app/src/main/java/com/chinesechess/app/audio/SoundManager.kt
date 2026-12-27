package com.chinesechess.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager(context: Context) {
    private val sampleRate = 22050
    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var ttsInitAttempted: Boolean = false

    private val selectPcm by lazy { synthesizeWoodClick(freq = 640.0, durationMs = 45, decay = 48.0, volume = 0.25) }
    private val movePcm by lazy { synthesizeWoodClick(freq = 410.0, durationMs = 70, decay = 32.0, volume = 0.45) }
    private val capturePcm by lazy { synthesizeCapture() }
    private val checkPcm by lazy { synthesizeChime(doubleArrayOf(587.33, 880.0), 110, 0.42) }
    private val winPcm by lazy { synthesizeChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 120, 0.38) }
    private val losePcm by lazy { synthesizeChime(doubleArrayOf(440.0, 392.0, 329.63), 160, 0.35) }

    var soundEnabled: Boolean = true
    var vibrationEnabled: Boolean = true
    var voiceEnabled: Boolean = true

    fun initVoiceIfNeeded() {
        if (ttsInitAttempted || !voiceEnabled) return
        ttsInitAttempted = true
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale.SIMPLIFIED_CHINESE)
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(1.1f)
                }
            }
        }
    }

    fun speak(text: String) {
        if (!voiceEnabled) return
        initVoiceIfNeeded()
        if (!ttsReady) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "xq_${System.currentTimeMillis()}")
        }
    }

    fun playSelect() {
        if (soundEnabled) playPcm(selectPcm)
        if (vibrationEnabled) vibrate(12L, 80)
    }

    fun playMove() {
        if (soundEnabled) playPcm(movePcm)
        if (vibrationEnabled) vibrate(18L, 110)
    }

    fun playCapture(announceVoice: Boolean = false) {
        if (soundEnabled) playPcm(capturePcm)
        if (vibrationEnabled) vibrate(32L, 180)
        if (announceVoice) speak("吃")
    }

    fun playCheck() {
        if (soundEnabled) playPcm(checkPcm)
        if (vibrationEnabled) vibratePattern(longArrayOf(0, 45, 50, 75))
        speak("将军")
    }

    fun playWin(isCheckmate: Boolean = false) {
        if (soundEnabled) playPcm(winPcm)
        if (vibrationEnabled) vibratePattern(longArrayOf(0, 40, 60, 40, 60, 90))
        if (isCheckmate) speak("绝杀")
    }

    fun playLose() {
        if (soundEnabled) playPcm(losePcm)
        if (vibrationEnabled) vibrate(90L, 160)
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    private fun synthesizeWoodClick(freq: Double, durationMs: Int, decay: Double, volume: Double): ShortArray {
        val count = sampleRate * durationMs / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t)
            val body = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 2.1 * t)
            (body * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeCapture(): ShortArray {
        val durationMs = 110
        val count = sampleRate * durationMs / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env1 = exp(-28.0 * t)
            val env2 = if (t > 0.015) exp(-35.0 * (t - 0.015)) else 0.0
            val s = 0.65 * sin(2.0 * PI * 280.0 * t) * env1 +
                0.55 * sin(2.0 * PI * 520.0 * t) * env2
            (s * 0.55 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeChime(freqs: DoubleArray, noteMs: Int, volume: Double): ShortArray {
        val noteSamples = sampleRate * noteMs / 1000
        val total = noteSamples * freqs.size
        return ShortArray(total) { i ->
            val nIdx = (i / noteSamples).coerceAtMost(freqs.lastIndex)
            val localT = (i % noteSamples).toDouble() / sampleRate
            val env = exp(-10.0 * localT) * (1.0 - exp(-220.0 * localT))
            val s = sin(2.0 * PI * freqs[nIdx] * localT) + 0.2 * sin(2.0 * PI * freqs[nIdx] * 2.0 * localT)
            (s * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun playPcm(data: ShortArray) {
        Thread {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                val sleepMs = (data.size * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            }
        }.start()
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        runCatching {
            vibrator?.let { v ->
                if (v.hasVibrator()) {
                    v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
                }
            }
        }
    }

    private fun vibratePattern(timings: LongArray) {
        runCatching {
            vibrator?.let { v ->
                if (v.hasVibrator()) {
                    v.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            }
        }
    }
}
