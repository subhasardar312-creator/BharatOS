package com.bharatos.launcher.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * BharatOS Organic System UI Sound Synthesizer:
 * Generates crisp, ultra-clean, zero-bloat soft acoustic tones on a background thread
 * (Toggle clicks, Folder liquid pop, Lock/Unlock chimes, Charging Tiranga chord, Camera shutter).
 */
object BharatSoundEngine {

    private val executor = Executors.newSingleThreadExecutor()
    private const val SAMPLE_RATE = 24000

    fun playToggleClick(enabled: Boolean) {
        if (!enabled) return
        playTone(freqHz = 520.0, durationMs = 14, gain = 0.05, sweepToHz = 460.0)
    }

    fun playFolderPop(enabled: Boolean) {
        if (!enabled) return
        playTone(freqHz = 440.0, durationMs = 18, gain = 0.06, sweepToHz = 520.0)
    }

    fun playLockChime(enabled: Boolean) {
        if (!enabled) return
        playDualChord(freq1 = 660.0, freq2 = 440.0, durationMs = 110, gain = 0.20)
    }

    fun playUnlockChime(enabled: Boolean) {
        if (!enabled) return
        playDualChord(freq1 = 523.25, freq2 = 783.99, durationMs = 130, gain = 0.22)
    }

    fun playChargeChord(enabled: Boolean) {
        if (!enabled) return
        executor.execute {
            synthesizeAndPlay(listOf(523.25 to 90, 659.25 to 90, 783.99 to 160), gain = 0.22)
        }
    }

    fun playShutter(enabled: Boolean) {
        if (!enabled) return
        playTone(freqHz = 1250.0, durationMs = 30, gain = 0.20, sweepToHz = 340.0)
    }

    fun playAlertChime(enabled: Boolean) {
        if (!enabled) return
        playDualChord(freq1 = 880.0, freq2 = 1174.66, durationMs = 160, gain = 0.22)
    }

    private fun playTone(freqHz: Double, durationMs: Int, gain: Double, sweepToHz: Double = freqHz) {
        executor.execute {
            try {
                val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(120)
                val samples = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / count
                    val env = sin(PI * t) * exp(-2.8 * t)
                    val curFreq = freqHz + (sweepToHz - freqHz) * t
                    phase += 2.0 * PI * curFreq / SAMPLE_RATE
                    samples[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                }
                emitPcm(samples)
            } catch (_: Throwable) {}
        }
    }

    private fun playDualChord(freq1: Double, freq2: Double, durationMs: Int, gain: Double) {
        executor.execute {
            synthesizeAndPlay(listOf(freq1 to (durationMs / 2), freq2 to durationMs), gain)
        }
    }

    private fun synthesizeAndPlay(notes: List<Pair<Double, Int>>, gain: Double) {
        try {
            val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second / 1000).coerceAtLeast(120) }
            val out = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, durMs) in notes) {
                val n = (SAMPLE_RATE * durMs / 1000).coerceAtLeast(120)
                for (i in 0 until n) {
                    val t = i.toDouble() / n
                    val env = sin(PI * t) * exp(-2.2 * t)
                    val s = sin(2.0 * PI * freq * i / SAMPLE_RATE) * env * gain * Short.MAX_VALUE
                    out[cursor++] = s.toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            emitPcm(out)
        } catch (_: Throwable) {}
    }

    private fun emitPcm(samples: ShortArray) {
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 35L)
        } finally {
            try { track.stop() } catch (_: Throwable) {}
            try { track.release() } catch (_: Throwable) {}
        }
    }
}
