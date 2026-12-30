package com.bharatos.launcher.system

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class EqBandInfo(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minMb: Short,
    val maxMb: Short
)

/**
 * Real Android Hardware Audio Effects Engine (Equalizer + BassBoost)
 * plus genuine TCP Socket Network Latency Ping for Bharat Game Space & Device Manager.
 */
object BharatAudioEffectsEngine {
    private const val PREF_NAME = "bharatos_audio_fx"
    private const val KEY_PRESET = "eq_preset_idx"
    private const val KEY_BASS = "eq_bass_strength"
    private const val KEY_ENABLED = "eq_enabled"

    val defaultPresets = listOf("Normal", "Classical", "Dance", "Flat", "Folk", "Rock", "Pop", "Jazz")

    @Volatile
    private var equalizer: Equalizer? = null

    @Volatile
    private var bassBoost: BassBoost? = null

    @Volatile
    var attachedSessionId: Int = -1
        private set

    @Volatile
    var isAttached: Boolean = false
        private set

    @Volatile
    var statusMessage: String = "Play audio in Bharat Music to attach DSP"
        private set

    fun attachToSession(context: Context, sessionId: Int) {
        if (sessionId <= 0) return
        if (attachedSessionId == sessionId && equalizer != null) return
        release()
        try {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val eqEnabled = prefs.getBoolean(KEY_ENABLED, true)
            val presetIdx = prefs.getInt(KEY_PRESET, 0)
            val bassStrength = prefs.getInt(KEY_BASS, 0).coerceIn(0, 1000)

            val eq = Equalizer(0, sessionId)
            eq.enabled = eqEnabled
            if (eq.numberOfPresets > 0) {
                val safePreset = presetIdx.coerceIn(0, eq.numberOfPresets.toInt() - 1).toShort()
                runCatching { eq.usePreset(safePreset) }
            }
            equalizer = eq

            runCatching {
                val bb = BassBoost(0, sessionId)
                bb.enabled = eqEnabled && bassStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(bassStrength.toShort())
                }
                bassBoost = bb
            }
            attachedSessionId = sessionId
            isAttached = true
            statusMessage = "Hardware DSP Attached (Session #$sessionId)"
        } catch (t: Throwable) {
            release()
            statusMessage = "Equalizer unavailable on this audio HAL (${t.javaClass.simpleName})"
        }
    }

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && getBassStrength(context) > 0 }
    }

    fun getSelectedPresetIndex(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_PRESET, 0)
    }

    fun getPresetNames(): List<String> {
        val eq = equalizer
        if (eq != null && eq.numberOfPresets > 0) {
            return (0 until eq.numberOfPresets.toInt()).map { idx ->
                runCatching { eq.getPresetName(idx.toShort()) }.getOrNull().orEmpty().ifBlank { "Preset $idx" }
            }
        }
        return defaultPresets
    }

    fun selectPreset(context: Context, index: Int): String {
        val names = getPresetNames()
        val safeIdx = index.coerceIn(0, (names.size - 1).coerceAtLeast(0))
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_PRESET, safeIdx).apply()
        val eq = equalizer
        if (eq != null && eq.numberOfPresets > 0) {
            runCatching { eq.usePreset(safeIdx.coerceIn(0, eq.numberOfPresets.toInt() - 1).toShort()) }
        }
        return names.getOrElse(safeIdx) { "Normal" }
    }

    fun cyclePreset(context: Context): String {
        val names = getPresetNames()
        val next = (getSelectedPresetIndex(context) + 1) % names.size.coerceAtLeast(1)
        return selectPreset(context, next)
    }

    fun getBassStrength(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_BASS, 0).coerceIn(0, 1000)
    }

    fun setBassStrength(context: Context, strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_BASS, clamped).apply()
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = isEnabled(context) && clamped > 0
                if (bb.strengthSupported) bb.setStrength(clamped.toShort())
            }
        }
    }

    fun getBands(): List<EqBandInfo> {
        val eq = equalizer ?: return emptyList()
        return runCatching {
            val range = eq.bandLevelRange
            val min = range.getOrElse(0) { (-1500).toShort() }
            val max = range.getOrElse(1) { 1500.toShort() }
            val count = eq.numberOfBands.toInt().coerceAtMost(8)
            (0 until count).map { i ->
                val idx = i.toShort()
                EqBandInfo(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx) / 1000,
                    levelMb = eq.getBandLevel(idx),
                    minMb = min,
                    maxMb = max
                )
            }
        }.getOrDefault(emptyList())
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        runCatching {
            equalizer?.setBandLevel(bandIndex, levelMb)
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        attachedSessionId = -1
        isAttached = false
    }

    /** Real TCP handshake latency ping to Cloudflare/Google DNS (returns ms or -1 if offline). */
    suspend fun measureNetworkLatencyMs(): Int = withContext(Dispatchers.IO) {
        val targets = listOf("1.1.1.1" to 53, "8.8.8.8" to 53)
        for ((host, port) in targets) {
            try {
                val startNs = System.nanoTime()
                Socket().use { sock ->
                    sock.connect(InetSocketAddress(host, port), 1500)
                }
                val ms = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                return@withContext ms
            } catch (_: Throwable) {
                // try next target
            }
        }
        -1
    }
}
