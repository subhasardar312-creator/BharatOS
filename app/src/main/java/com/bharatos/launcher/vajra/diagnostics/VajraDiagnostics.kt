package com.bharatos.launcher.vajra.diagnostics

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/**
 * VAJRA Performance & Diagnostics Engine (Module 15 / Section 16)
 *
 * Tracks authentic runtime metrics without faking device compatibility:
 * - First-token latency (ms) & Decode tok/s
 * - Model loading time (ms) & Peak RAM/Heap (MB)
 * - Voice recognition latency (ms)
 * - Encrypted Backup duration (ms) & Sync reliability percentage
 * - Error & crash count ring buffer
 * - Real Device Certification Posture (requires live device test per RAM tier)
 */
enum class TierCertificationState(val labelEn: String, val labelBn: String) {
    PROPOSED_UNVERIFIED("Proposed Profile (Pending Device Test)", "প্রস্তাবিত প্রোফাইল (ডিভাইস টেস্ট বাকি)"),
    HOST_JVM_VERIFIED("Host Unit Verified / Device Pending", "হোস্ট টেস্ট সম্পন্ন / ফোনে পরীক্ষা বাকি"),
    DEVICE_VERIFIED("Live Device Verified", "বাস্তব ডিভাইসে পরীক্ষিত")
}

data class VajraErrorEvent(
    val timestampMs: Long,
    val module: String,
    val message: String,
    val isFatal: Boolean = false
)

data class VajraDiagnosticsSnapshot(
    val lastFirstTokenLatencyMs: Long = 0L,
    val lastDecodeTokensPerSec: Float = 0f,
    val lastModelLoadMs: Long = 0L,
    val peakRamMb: Int = 0,
    val lastVoiceLatencyMs: Long = 0L,
    val lastBackupDurationMs: Long = 0L,
    val syncSuccessCount: Int = 0,
    val syncFailureCount: Int = 0,
    val crashCount: Int = 0,
    val tierStatus: TierCertificationState = TierCertificationState.HOST_JVM_VERIFIED,
    val recentErrors: List<VajraErrorEvent> = emptyList()
) {
    val syncReliabilityPct: Int
        get() {
            val total = syncSuccessCount + syncFailureCount
            if (total == 0) return 100
            return ((syncSuccessCount * 100f) / total).toInt().coerceIn(0, 100)
        }
}

object VajraDiagnosticsEngine {

    private const val PREF_NAME = "bharatos_vajra_diagnostics"
    private const val KEY_SNAPSHOT = "diag_snapshot_json"

    @Volatile
    private var inMemorySnapshot: VajraDiagnosticsSnapshot = VajraDiagnosticsSnapshot()

    fun getSnapshot(context: Context? = null): VajraDiagnosticsSnapshot {
        if (context != null) {
            val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_SNAPSHOT, null)
            if (!raw.isNullOrBlank()) {
                inMemorySnapshot = parseSnapshotJson(raw)
            }
        }
        return inMemorySnapshot
    }

    private fun updateSnapshot(context: Context?, transform: (VajraDiagnosticsSnapshot) -> VajraDiagnosticsSnapshot): VajraDiagnosticsSnapshot {
        val next = transform(getSnapshot(context))
        inMemorySnapshot = next
        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_SNAPSHOT, serializeSnapshotJson(next))
            ?.apply()
        return next
    }

    fun recordInferenceMetrics(context: Context?, firstTokenMs: Long, decodeTokPerSec: Float, peakRamMb: Int) {
        updateSnapshot(context) { cur ->
            cur.copy(
                lastFirstTokenLatencyMs = firstTokenMs.coerceAtLeast(1L),
                lastDecodeTokensPerSec = decodeTokPerSec.coerceAtLeast(0f),
                peakRamMb = max(cur.peakRamMb, peakRamMb)
            )
        }
    }

    fun recordModelLoad(context: Context?, loadDurationMs: Long, heapMb: Int) {
        updateSnapshot(context) { cur ->
            cur.copy(
                lastModelLoadMs = loadDurationMs.coerceAtLeast(1L),
                peakRamMb = max(cur.peakRamMb, heapMb)
            )
        }
    }

    fun recordVoiceLatency(context: Context?, voiceLatencyMs: Long) {
        updateSnapshot(context) { cur ->
            cur.copy(lastVoiceLatencyMs = voiceLatencyMs.coerceAtLeast(1L))
        }
    }

    fun recordBackupDuration(context: Context?, durationMs: Long) {
        updateSnapshot(context) { cur ->
            cur.copy(lastBackupDurationMs = durationMs.coerceAtLeast(1L))
        }
    }

    fun recordSyncAttempt(context: Context?, success: Boolean, errorDetail: String? = null) {
        updateSnapshot(context) { cur ->
            val errs = if (!success && !errorDetail.isNullOrBlank()) {
                (listOf(VajraErrorEvent(System.currentTimeMillis(), "VajraSync", errorDetail, false)) + cur.recentErrors).take(20)
            } else cur.recentErrors
            cur.copy(
                syncSuccessCount = cur.syncSuccessCount + if (success) 1 else 0,
                syncFailureCount = cur.syncFailureCount + if (success) 0 else 1,
                recentErrors = errs
            )
        }
    }

    fun recordError(context: Context?, module: String, message: String, isFatal: Boolean = false) {
        updateSnapshot(context) { cur ->
            val evt = VajraErrorEvent(System.currentTimeMillis(), module, message, isFatal)
            cur.copy(
                crashCount = cur.crashCount + if (isFatal) 1 else 0,
                recentErrors = (listOf(evt) + cur.recentErrors).take(20)
            )
        }
    }

    fun resetMetrics(context: Context? = null) {
        inMemorySnapshot = VajraDiagnosticsSnapshot()
        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)?.edit()?.clear()?.apply()
    }

    fun serializeSnapshotJson(s: VajraDiagnosticsSnapshot): String {
        val arr = JSONArray()
        s.recentErrors.forEach { e ->
            arr.put(
                JSONObject()
                    .put("timestampMs", e.timestampMs)
                    .put("module", e.module)
                    .put("message", e.message)
                    .put("isFatal", e.isFatal)
            )
        }
        return JSONObject()
            .put("lastFirstTokenLatencyMs", s.lastFirstTokenLatencyMs)
            .put("lastDecodeTokensPerSec", s.lastDecodeTokensPerSec.toDouble())
            .put("lastModelLoadMs", s.lastModelLoadMs)
            .put("peakRamMb", s.peakRamMb)
            .put("lastVoiceLatencyMs", s.lastVoiceLatencyMs)
            .put("lastBackupDurationMs", s.lastBackupDurationMs)
            .put("syncSuccessCount", s.syncSuccessCount)
            .put("syncFailureCount", s.syncFailureCount)
            .put("crashCount", s.crashCount)
            .put("tierStatus", s.tierStatus.name)
            .put("recentErrors", arr)
            .toString()
    }

    fun parseSnapshotJson(json: String): VajraDiagnosticsSnapshot = runCatching {
        val o = JSONObject(json)
        val arr = o.optJSONArray("recentErrors") ?: JSONArray()
        val errs = (0 until arr.length()).mapNotNull { i ->
            val eo = arr.optJSONObject(i) ?: return@mapNotNull null
            VajraErrorEvent(
                timestampMs = eo.optLong("timestampMs", 0L),
                module = eo.optString("module", "Vajra"),
                message = eo.optString("message", ""),
                isFatal = eo.optBoolean("isFatal", false)
            )
        }
        val state = runCatching { TierCertificationState.valueOf(o.optString("tierStatus")) }.getOrDefault(TierCertificationState.HOST_JVM_VERIFIED)
        VajraDiagnosticsSnapshot(
            lastFirstTokenLatencyMs = o.optLong("lastFirstTokenLatencyMs", 0L),
            lastDecodeTokensPerSec = o.optDouble("lastDecodeTokensPerSec", 0.0).toFloat(),
            lastModelLoadMs = o.optLong("lastModelLoadMs", 0L),
            peakRamMb = o.optInt("peakRamMb", 0),
            lastVoiceLatencyMs = o.optLong("lastVoiceLatencyMs", 0L),
            lastBackupDurationMs = o.optLong("lastBackupDurationMs", 0L),
            syncSuccessCount = o.optInt("syncSuccessCount", 0),
            syncFailureCount = o.optInt("syncFailureCount", 0),
            crashCount = o.optInt("crashCount", 0),
            tierStatus = state,
            recentErrors = errs
        )
    }.getOrDefault(VajraDiagnosticsSnapshot())
}
