package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class FeedbackKind {
    DIGIT,
    OPERATOR,
    EQUALS,
    CLEAR,
    SCIENTIFIC
}

/**
 * Provides crisp haptic ticks and synthesized damped-sine PCM click sounds.
 */
class FeedbackManager(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val sampleRate = 44100
    private val blipEquals by lazy { synthesizeBlip(baseFreq = 680.0, gain = 0.055) }
    private val blipOperator by lazy { synthesizeBlip(baseFreq = 520.0, gain = 0.03) }
    private val blipDigit by lazy { synthesizeBlip(baseFreq = 440.0, gain = 0.03) }
    private val blipClear by lazy { synthesizeBlip(baseFreq = 320.0, gain = 0.03) }

    fun trigger(kind: FeedbackKind, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled) vibrate(kind)
        if (soundEnabled) playBlip(kind)
    }

    private fun vibrate(kind: FeedbackKind) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val durationMs = when (kind) {
            FeedbackKind.EQUALS -> 14L
            FeedbackKind.CLEAR -> 10L
            FeedbackKind.DIGIT, FeedbackKind.OPERATOR, FeedbackKind.SCIENTIFIC -> 6L
        }
        val amplitude = when (kind) {
            FeedbackKind.EQUALS -> 160
            FeedbackKind.CLEAR -> 115
            else -> 80
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Gracefully ignore devices without vibrator access
        }
    }

    private fun playBlip(kind: FeedbackKind) {
        val pcm = when (kind) {
            FeedbackKind.EQUALS -> blipEquals
            FeedbackKind.OPERATOR -> blipOperator
            FeedbackKind.CLEAR -> blipClear
            FeedbackKind.DIGIT, FeedbackKind.SCIENTIFIC -> blipDigit
        }
        scope.launch {
            try {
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                // Release after short playback window
                kotlinx.coroutines.delay(90L)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // AudioTrack may be unavailable in headless tests
            }
        }
    }

    /**
     * Synthesizes a 48ms damped sine blip:
     * - 4ms linear attack
     * - 42ms exponential decay
     * - pitch glides down to 0.65x over 32ms
     */
    private fun synthesizeBlip(baseFreq: Double, gain: Double): ShortArray {
        val durationSec = 0.048
        val numSamples = (sampleRate * durationSec).toInt()
        val samples = ShortArray(numSamples)
        var phase = 0.0
        val attackSec = 0.004
        val decayTau = 0.014
        val glideSec = 0.032
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val glideProgress = min(1.0, t / glideSec)
            val freq = baseFreq * (1.0 - 0.35 * glideProgress)
            phase += 2.0 * PI * freq / sampleRate

            val env = if (t < attackSec) {
                t / attackSec
            } else {
                exp(-(t - attackSec) / decayTau)
            }
            val sample = sin(phase) * env * gain
            samples[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return samples
    }
}
