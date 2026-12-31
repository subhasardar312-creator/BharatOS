package com.bharatos.launcher.vajra.security

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

/**
 * VAJRA Privacy & Security Engine
 *
 * Enforces local-first defaults:
 * - Cloud processing strictly DISABLED by default
 * - Microphone & Camera software privacy switches (no hidden background capture)
 * - Outbound event auditor showing transparently whenever user opt-in cloud telemetry is triggered
 */
data class VajraPrivacyPosture(
    val localFirstMode: Boolean = true,
    val cloudOptInEnabled: Boolean = false, // Strictly DISABLED by default — separate from Backup!
    val backupEnabled: Boolean = false,     // Client-side zero-knowledge encrypted backup toggle
    val cloudDataMinimization: Boolean = true,
    val cloudZeroRetentionRequested: Boolean = true,
    val micPrivacyAllowed: Boolean = true,
    val cameraPrivacyAllowed: Boolean = true,
    val encryptPersonalMemory: Boolean = true
)

data class VajraSecurityAuditEntry(
    val id: String,
    val timestampMs: Long,
    val module: String,
    val actionSummary: String,
    val leftDevice: Boolean
)

object VajraSecurityEngine {

    private const val PREF_NAME = "bharatos_vajra_security_prefs"
    private const val KEY_POSTURE = "privacy_posture_json"
    private const val KEY_AUDIT = "security_audit_json"
    private const val MAX_AUDIT_ROWS = 80

    fun loadPosture(context: Context): VajraPrivacyPosture {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_POSTURE, null)
            ?: return VajraPrivacyPosture()
        return parsePostureJson(raw)
    }

    fun savePosture(context: Context, posture: VajraPrivacyPosture) {
        val enforced = posture.copy(localFirstMode = true)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_POSTURE, serializePostureJson(enforced))
            .apply()
    }

    fun parsePostureJson(raw: String): VajraPrivacyPosture = runCatching {
        val o = JSONObject(raw)
        VajraPrivacyPosture(
            localFirstMode = o.optBoolean("localFirstMode", true),
            cloudOptInEnabled = o.optBoolean("cloudOptInEnabled", false),
            backupEnabled = o.optBoolean("backupEnabled", false),
            cloudDataMinimization = o.optBoolean("cloudDataMinimization", true),
            cloudZeroRetentionRequested = o.optBoolean("cloudZeroRetentionRequested", true),
            micPrivacyAllowed = o.optBoolean("micPrivacyAllowed", true),
            cameraPrivacyAllowed = o.optBoolean("cameraPrivacyAllowed", true),
            encryptPersonalMemory = o.optBoolean("encryptPersonalMemory", true)
        )
    }.getOrDefault(VajraPrivacyPosture())

    fun serializePostureJson(p: VajraPrivacyPosture): String = JSONObject()
        .put("localFirstMode", p.localFirstMode)
        .put("cloudOptInEnabled", p.cloudOptInEnabled)
        .put("backupEnabled", p.backupEnabled)
        .put("cloudDataMinimization", p.cloudDataMinimization)
        .put("cloudZeroRetentionRequested", p.cloudZeroRetentionRequested)
        .put("micPrivacyAllowed", p.micPrivacyAllowed)
        .put("cameraPrivacyAllowed", p.cameraPrivacyAllowed)
        .put("encryptPersonalMemory", p.encryptPersonalMemory)
        .toString()

    /**
     * Cloud inference requires separate explicit user consent (never implicitly unlocked by Backup!).
     */
    fun canSendRemoteInference(posture: VajraPrivacyPosture): Boolean =
        posture.cloudOptInEnabled

    /**
     * Strips sensitive identifiers (emails, long digit phone/ID strings) before any optional cloud inference.
     */
    fun minimizePromptForCloud(rawPrompt: String, enabled: Boolean): String {
        if (!enabled) return rawPrompt
        var out = rawPrompt.replace(Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"), "[EMAIL_REDACTED]")
        out = out.replace(Regex("\\b\\+?\\d[\\d\\s-]{8,14}\\d\\b"), "[NUMBER_REDACTED]")
        return out.trim()
    }

    fun loadAuditLog(context: Context): List<VajraSecurityAuditEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_AUDIT, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                VajraSecurityAuditEntry(
                    id = o.optString("id"),
                    timestampMs = o.optLong("timestampMs"),
                    module = o.optString("module"),
                    actionSummary = o.optString("actionSummary"),
                    leftDevice = o.optBoolean("leftDevice", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendAudit(context: Context, module: String, summary: String, leftDevice: Boolean = false) {
        val current = loadAuditLog(context)
        val entry = VajraSecurityAuditEntry(
            id = "aud_${System.currentTimeMillis()}_${(current.size + 1)}",
            timestampMs = System.currentTimeMillis(),
            module = module,
            actionSummary = summary,
            leftDevice = leftDevice
        )
        val updated = (listOf(entry) + current).take(MAX_AUDIT_ROWS)
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("timestampMs", e.timestampMs)
                    .put("module", e.module)
                    .put("actionSummary", e.actionSummary)
                    .put("leftDevice", e.leftDevice)
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AUDIT, arr.toString())
            .apply()
    }

    fun wipeAuditAndPrivacy(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun isPermissionGranted(context: Context, permission: String): Boolean =
        runCatching {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
}
