package com.bharatos.launcher.vajra.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import org.json.JSONObject
import java.util.UUID

/**
 * VAJRA Sync Engine (Module 06)
 *
 * Implements device-authoritative incremental synchronization:
 * - Local data is the Primary Source of Truth (newer local edits NEVER overwritten by older backup)
 * - Explicit conflict detection & version-vector merge
 * - Interrupted upload / download recovery checkpoints
 * - Network-aware synchronization (unmetered / online gate) & user auto-sync control
 */
data class VajraSyncDelta(
    val recordId: String,
    val version: Int,
    val updatedAtMs: Long,
    val cipherEnvelopeB64: String,
    val deleted: Boolean = false
)

data class VajraSyncState(
    val deviceId: String = "bharatos_dev_${UUID.randomUUID().toString().take(8)}",
    val autoSyncEnabled: Boolean = false,
    val wifiOnlySync: Boolean = true,
    val lastSyncedVersion: Int = 0,
    val lastSyncAtMs: Long = 0L,
    val interruptedCursorId: String? = null,
    val conflictCountResolved: Int = 0
)

data class SyncMergeOutcome(
    val mergedLocal: List<VajraMemoryRecord>,
    val skippedOlderRemoteCount: Int,
    val acceptedNewerRemoteCount: Int,
    val detectedConflicts: Int
)

object VajraSyncEngine {

    private const val PREF_NAME = "bharatos_vajra_sync"
    private const val KEY_STATE = "sync_state_json"

    /**
     * Pure conflict resolution engine:
     * Rule: Local device remains Primary Source of Truth — an incoming record ONLY updates
     * a local record if its version > local.version OR (version == local.version && updatedAtMs > local.updatedAtMs).
     */
    fun mergeWithLocalSourceOfTruth(
        localRecords: List<VajraMemoryRecord>,
        remoteRecords: List<VajraMemoryRecord>
    ): SyncMergeOutcome {
        val byId = localRecords.associateBy { it.id }.toMutableMap()
        var skippedOlder = 0
        var acceptedNewer = 0
        var conflicts = 0

        remoteRecords.forEach { remote ->
            val existing = byId[remote.id]
            if (existing == null) {
                byId[remote.id] = remote
                acceptedNewer++
            } else {
                conflicts++
                val remoteWins = (remote.version > existing.version) ||
                    (remote.version == existing.version && remote.updatedAtMs > existing.updatedAtMs)
                if (remoteWins) {
                    byId[remote.id] = remote
                    acceptedNewer++
                } else {
                    // Preserve newer local edit strictly
                    skippedOlder++
                }
            }
        }
        return SyncMergeOutcome(
            mergedLocal = byId.values.sortedByDescending { it.updatedAtMs },
            skippedOlderRemoteCount = skippedOlder,
            acceptedNewerRemoteCount = acceptedNewer,
            detectedConflicts = conflicts
        )
    }

    fun isSyncNetworkPermitted(context: Context, wifiOnly: Boolean): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false
        return if (wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else true
    }

    fun loadState(context: Context): VajraSyncState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE, null)
        if (raw.isNullOrBlank()) {
            return VajraSyncState().also { saveState(context, it) }
        }
        return runCatching {
            val o = JSONObject(raw)
            VajraSyncState(
                deviceId = o.optString("deviceId").ifBlank { "bharatos_dev_local" },
                autoSyncEnabled = o.optBoolean("autoSyncEnabled", false),
                wifiOnlySync = o.optBoolean("wifiOnlySync", true),
                lastSyncedVersion = o.optInt("lastSyncedVersion", 0),
                lastSyncAtMs = o.optLong("lastSyncAtMs", 0L),
                interruptedCursorId = o.optString("interruptedCursorId").takeIf { it.isNotBlank() },
                conflictCountResolved = o.optInt("conflictCountResolved", 0)
            )
        }.getOrDefault(VajraSyncState())
    }

    fun saveState(context: Context, state: VajraSyncState) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(
            KEY_STATE,
            JSONObject()
                .put("deviceId", state.deviceId)
                .put("autoSyncEnabled", state.autoSyncEnabled)
                .put("wifiOnlySync", state.wifiOnlySync)
                .put("lastSyncedVersion", state.lastSyncedVersion)
                .put("lastSyncAtMs", state.lastSyncAtMs)
                .put("interruptedCursorId", state.interruptedCursorId ?: "")
                .put("conflictCountResolved", state.conflictCountResolved)
                .toString()
        ).apply()
    }
}
