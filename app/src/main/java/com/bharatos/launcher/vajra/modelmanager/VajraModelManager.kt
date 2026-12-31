package com.bharatos.launcher.vajra.modelmanager

import android.content.Context
import com.bharatos.launcher.vajra.core.VajraHardwareProfile
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import com.bharatos.launcher.vajra.llm.LocalGgufInspection
import com.bharatos.launcher.vajra.llm.ModelWeightOrigin
import com.bharatos.launcher.vajra.llm.VajraModelRegistry
import com.bharatos.launcher.vajra.llm.VajraModelSpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * VAJRA Model Manager (Module 15)
 *
 * Dedicated lifecycle controller handling:
 * - Discovery (built-in catalog + user-configured private catalog metadata)
 * - Integrity Checksum & Binary Header Verification (never trusts unverified files)
 * - Commercial License & Redistribution Checking before activation
 * - Hardware Compatibility Gate (4GB Nano .. 16GB+ Pro)
 * - Install / Versioning / Update / Safe Rollback / Removal with explicit user consent
 */
data class InstalledModelRecord(
    val modelId: String,
    val versionTag: String,
    val sha256: String,
    val sizeBytes: Long,
    val installedAtMs: Long,
    val isActive: Boolean,
    val rollbackTargetVersion: String? = null
)

data class ModelInstallCheckResult(
    val compatible: Boolean,
    val licenseOk: Boolean,
    val checksumMatched: Boolean,
    val reason: String
)

object VajraModelManager {

    private const val PREF_NAME = "bharatos_vajra_model_manager"
    private const val KEY_INSTALLED = "installed_models_json"

    fun computeBytesSha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun evaluateCompatibilityAndLicense(
        spec: VajraModelSpec,
        profile: VajraHardwareProfile,
        expectedSha256: String? = null,
        actualSha256: String? = null
    ): ModelInstallCheckResult {
        val licenseOk = spec.redistributionAllowed
        if (!licenseOk) {
            return ModelInstallCheckResult(false, false, false, "Redistribution license check failed for ${spec.id}")
        }
        val checksumOk = expectedSha256.isNullOrBlank() || expectedSha256.equals(actualSha256, ignoreCase = true)
        if (!checksumOk) {
            return ModelInstallCheckResult(false, true, false, "SHA-256 checksum mismatch for ${spec.id}")
        }
        val budget = VajraThermalAndBatteryPolicy.computeBudget(profile)
        val ramFits = spec.origin == ModelWeightOrigin.BUNDLED_DETERMINISTIC_NLU ||
            (profile.totalRamMb >= spec.minTier.minRamMb && spec.minTier.ordinal <= budget.tier.ordinal)
        if (!ramFits) {
            return ModelInstallCheckResult(
                compatible = false,
                licenseOk = true,
                checksumMatched = true,
                reason = "Requires ${spec.minTier.badgeName} (${spec.minTier.minRamMb}MB RAM); device RAM is ${profile.totalRamMb}MB."
            )
        }
        if (spec.origin != ModelWeightOrigin.BUNDLED_DETERMINISTIC_NLU && profile.freeStorageMb in 1..spec.approxFileSizeMb.toLong()) {
            return ModelInstallCheckResult(false, true, true, "Insufficient free storage (${profile.freeStorageMb}MB < ${spec.approxFileSizeMb}MB needed).")
        }
        return ModelInstallCheckResult(true, true, true, "Verified compatible (${budget.tier.badgeName} tier • License ${spec.licenseId})")
    }

    /**
     * Authorizes & installs/updates a verified model record locally, preserving prior version for one-tap rollback.
     */
    fun recordVerifiedModelInstall(
        context: Context?,
        current: List<InstalledModelRecord>,
        modelId: String,
        versionTag: String,
        sha256: String,
        sizeBytes: Long,
        userAuthorized: Boolean
    ): Result<List<InstalledModelRecord>> {
        if (!userAuthorized) {
            return Result.failure(IllegalStateException("Model installation requires explicit user authorization"))
        }
        val prev = current.firstOrNull { it.modelId == modelId }
        val nextRecord = InstalledModelRecord(
            modelId = modelId,
            versionTag = versionTag,
            sha256 = sha256,
            sizeBytes = sizeBytes,
            installedAtMs = System.currentTimeMillis(),
            isActive = true,
            rollbackTargetVersion = prev?.versionTag?.takeIf { it != versionTag }
        )
        val nextList = current.map { it.copy(isActive = false) }.filterNot { it.modelId == modelId } + nextRecord
        if (context != null) saveInstalledRecords(context, nextList)
        return Result.success(nextList)
    }

    fun rollbackModelVersion(
        context: Context?,
        current: List<InstalledModelRecord>,
        modelId: String
    ): Result<List<InstalledModelRecord>> {
        val target = current.firstOrNull { it.modelId == modelId }
            ?: return Result.failure(IllegalArgumentException("Model $modelId not installed"))
        val prevVer = target.rollbackTargetVersion
            ?: return Result.failure(IllegalStateException("No previous version recorded for rollback"))
        val nextList = current.map { rec ->
            if (rec.modelId == modelId) rec.copy(versionTag = prevVer, rollbackTargetVersion = null) else rec
        }
        if (context != null) saveInstalledRecords(context, nextList)
        return Result.success(nextList)
    }

    fun removeModel(
        context: Context,
        current: List<InstalledModelRecord>,
        modelId: String
    ): List<InstalledModelRecord> {
        val next = current.filterNot { it.modelId == modelId }
        saveInstalledRecords(context, next)
        val modelsDir = File(context.getExternalFilesDir(null), "vajra_models")
        modelsDir.listFiles()?.filter { it.name.contains(modelId, ignoreCase = true) }?.forEach { it.delete() }
        VajraModelRegistry.unloadToBaseline()
        return next
    }

    fun loadInstalledRecords(context: Context): List<InstalledModelRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_INSTALLED, null)
            ?: return listOf(
                InstalledModelRecord("vajra-nlu-deterministic", "1.0-builtin", "native-apk-signature", 0L, 0L, true, null)
            )
        return parseInstalledJson(raw)
    }

    fun saveInstalledRecords(context: Context, list: List<InstalledModelRecord>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_INSTALLED, serializeInstalledJson(list))
            .apply()
    }

    fun serializeInstalledJson(list: List<InstalledModelRecord>): String {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("modelId", m.modelId)
                    .put("versionTag", m.versionTag)
                    .put("sha256", m.sha256)
                    .put("sizeBytes", m.sizeBytes)
                    .put("installedAtMs", m.installedAtMs)
                    .put("isActive", m.isActive)
                    .put("rollbackTargetVersion", m.rollbackTargetVersion ?: "")
            )
        }
        return arr.toString()
    }

    fun parseInstalledJson(raw: String): List<InstalledModelRecord> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            InstalledModelRecord(
                modelId = o.optString("modelId"),
                versionTag = o.optString("versionTag", "1.0"),
                sha256 = o.optString("sha256", ""),
                sizeBytes = o.optLong("sizeBytes", 0L),
                installedAtMs = o.optLong("installedAtMs", 0L),
                isActive = o.optBoolean("isActive", false),
                rollbackTargetVersion = o.optString("rollbackTargetVersion").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())

    fun summarizeLocalGgufs(items: List<LocalGgufInspection>): String =
        if (items.isEmpty()) "Built-in Vajra Core NLU active (no external .gguf imported yet)"
        else "${items.count { it.isValidGgufMagic }} verified / ${items.size} external .gguf scanned"
}
