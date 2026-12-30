package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time PCM sound synthesizer using Android AudioTrack,
 * mirroring the Web Audio API SynthSFX from Jewel Infinite without external MP3 assets.
 */
class SynthSfx {

    @Volatile
    var enabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    private enum class WaveType { SINE, TRIANGLE, SAWTOOTH }

    private fun playTone(
        startFreq: Double,
        durationSec: Double,
        wave: WaveType = WaveType.SINE,
        volume: Double = 0.22,
        endFreq: Double? = null,
        delayMs: Long = 0L,
    ) {
        if (!enabled) return
        scope.launch {
            if (delayMs > 0L) delay(delayMs)
            if (!enabled) return@launch
            val numSamples = max(1, (sampleRate * durationSec).toInt())
            val pcm = ShortArray(numSamples)
            var phase = 0.0
            val attackSamples = max(1, (sampleRate * 0.012).toInt())
            val targetEnd = max(40.0, endFreq ?: startFreq)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val freq = if (endFreq != null) {
                    startFreq * (targetEnd / startFreq).pow(t)
                } else {
                    startFreq
                }
                phase += 2.0 * PI * freq / sampleRate
                val raw = when (wave) {
                    WaveType.SINE -> sin(phase)
                    WaveType.TRIANGLE -> {
                        val norm = (phase / (2.0 * PI)) % 1.0
                        1.0 - 4.0 * abs(norm - 0.5)
                    }
                    WaveType.SAWTOOTH -> {
                        val norm = (phase / (2.0 * PI)) % 1.0
                        2.0 * norm - 1.0
                    }
                }
                val env = if (i < attackSamples) {
                    i.toDouble() / attackSamples
                } else {
                    exp(-5.0 * (i - attackSamples).toDouble() / max(1, numSamples - attackSamples))
                }
                val sample = (raw * env * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun playNoise(
        durationSec: Double,
        volume: Double = 0.18,
        lowPassAlpha: Double = 0.35,
    ) {
        if (!enabled) return
        scope.launch {
            if (!enabled) return@launch
            val numSamples = max(1, (sampleRate * durationSec).toInt())
            val pcm = ShortArray(numSamples)
            var filtered = 0.0
            for (i in 0 until numSamples) {
                val white = Random.nextDouble(-1.0, 1.0)
                filtered += lowPassAlpha * (white - filtered)
                val env = exp(-4.8 * i.toDouble() / numSamples)
                val sample = (filtered * env * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }
            emitPcm(pcm)
        }
    }

    private fun emitPcm(pcm: ShortArray) {
        val byteLen = pcm.size * 2
        if (byteLen <= 0) return
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteLen)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 45L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
            // Safely ignore audio failures on restricted devices or unit test JVMs
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun swap() {
        playTone(360.0, 0.08, WaveType.TRIANGLE, 0.22, 520.0)
    }

    fun invalid() {
        playTone(210.0, 0.10, WaveType.SAWTOOTH, 0.14, 150.0)
        playTone(175.0, 0.12, WaveType.SAWTOOTH, 0.14, 120.0, delayMs = 90L)
    }

    fun match(combo: Int) {
        val scale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66, 1318.5)
        val base = scale[min(max(0, combo - 1), scale.lastIndex)]
        playTone(base, 0.16, WaveType.TRIANGLE, 0.28, base * 1.15)
        playTone(base * 1.5, 0.14, WaveType.SINE, 0.16, delayMs = 30L)
    }

    fun ice() {
        playNoise(0.11, 0.22, lowPassAlpha = 0.72)
        playTone(1800.0, 0.07, WaveType.SINE, 0.14, 2400.0)
    }

    fun bomb() {
        playNoise(0.30, 0.36, lowPassAlpha = 0.14)
        playTone(145.0, 0.28, WaveType.SINE, 0.38, 38.0)
    }

    fun laser() {
        playTone(980.0, 0.18, WaveType.SAWTOOTH, 0.20, 260.0)
        playNoise(0.15, 0.18, lowPassAlpha = 0.55)
    }

    fun rainbow() {
        val freqs = doubleArrayOf(523.0, 659.0, 784.0, 1046.0, 1318.0, 1568.0)
        freqs.forEachIndexed { idx, f ->
            playTone(f, 0.20, WaveType.SINE, 0.20, f * 1.04, delayMs = idx * 35L)
        }
    }

    fun win() {
        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        freqs.forEachIndexed { idx, f ->
            playTone(f, 0.32, WaveType.TRIANGLE, 0.28, f * 1.02, delayMs = idx * 110L)
        }
    }

    fun lose() {
        val freqs = doubleArrayOf(392.0, 349.23, 311.13, 261.63)
        freqs.forEachIndexed { idx, f ->
            playTone(f, 0.26, WaveType.TRIANGLE, 0.25, f * 0.96, delayMs = idx * 130L)
        }
    }

    fun release() {
        scope.cancel()
    }
}
