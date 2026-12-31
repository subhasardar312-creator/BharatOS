package com.bharatos.launcher.vajra.backup

import android.content.Context
import com.bharatos.launcher.vajra.diagnostics.VajraDiagnosticsEngine
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import com.bharatos.launcher.vajra.memory.VajraMemoryStore
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * VAJRA Encrypted Backup Engine (Module 08)
 *
 * Implements strict Client-Side Zero-Knowledge Encryption:
 * - Key derived solely from user recovery passphrase via PBKDF2WithHmacSHA256 (100,000 iterations)
 * - Authenticated AES-256-GCM encryption with unique random salt & IV per snapshot
 * - Server NEVER receives or holds the user's decryption key or plaintext
 * - Uses java.util.Base64 so both Android runtime (API 26+) and Host JVM security tests execute identically
 */
data class VajraBackupEnvelope(
    val formatVersion: Int = 1,
    val backupId: String,
    val createdAtMs: Long,
    val deviceId: String,
    val recordCount: Int,
    val saltB64: String,
    val ivB64: String,
    val cipherB64: String,
    val payloadSha256: String
)

data class VajraBackupSchedule(
    val enabled: Boolean = false,
    val intervalHours: Int = 24,
    val lastBackupMs: Long = 0L,
    val lastBackupSha256: String = ""
)

object VajraBackupEngine {

    private const val PREF_NAME = "bharatos_vajra_backup"
    private const val KEY_SCHED = "schedule_json"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun computeSha256Hex(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private fun deriveAes256Key(passphrase: String, salt: ByteArray): SecretKeySpec {
        require(passphrase.length >= 6) { "Recovery passphrase must be at least 6 characters" }
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Encrypts memories + settings payload client-side BEFORE local file write or optional cloud upload.
     */
    fun createEncryptedSnapshot(
        memories: List<VajraMemoryRecord>,
        settingsJson: String,
        passphrase: String,
        deviceId: String
    ): VajraBackupEnvelope {
        val rng = SecureRandom()
        val salt = ByteArray(16).apply { rng.nextBytes(this) }
        val iv = ByteArray(12).apply { rng.nextBytes(this) }
        val aesKey = deriveAes256Key(passphrase, salt)

        val now = System.currentTimeMillis()
        val plaintextObj = JSONObject()
            .put("schema", "vajra.backup.v1")
            .put("createdAtMs", now)
            .put("deviceId", deviceId)
            .put("memoriesJson", VajraMemoryStore.serializeToJson(memories))
            .put("settingsJson", settingsJson)
            .toString()

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plaintextObj.toByteArray(Charsets.UTF_8))

        val cipherB64 = Base64.getEncoder().encodeToString(encrypted)
        val sha = computeSha256Hex(cipherB64)

        return VajraBackupEnvelope(
            formatVersion = 1,
            backupId = "vjbk_${now}_${sha.take(6)}",
            createdAtMs = now,
            deviceId = deviceId,
            recordCount = memories.size,
            saltB64 = Base64.getEncoder().encodeToString(salt),
            ivB64 = Base64.getEncoder().encodeToString(iv),
            cipherB64 = cipherB64,
            payloadSha256 = sha
        )
    }

    /**
     * Verifies SHA-256 envelope integrity and decrypts snapshot ONLY with the user's passphrase.
     * Rejects tampered payloads and wrong passphrases via GCM auth-tag verification.
     */
    fun restoreFromEncryptedSnapshot(
        envelope: VajraBackupEnvelope,
        passphrase: String
    ): Result<Pair<List<VajraMemoryRecord>, String>> = runCatching {
        val actualSha = computeSha256Hex(envelope.cipherB64)
        require(actualSha == envelope.payloadSha256) {
            "Backup integrity check failed (SHA-256 mismatch)"
        }
        val salt = Base64.getDecoder().decode(envelope.saltB64)
        val iv = Base64.getDecoder().decode(envelope.ivB64)
        val cipherBytes = Base64.getDecoder().decode(envelope.cipherB64)
        val aesKey = deriveAes256Key(passphrase, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        val obj = JSONObject(plain)
        val memories = VajraMemoryStore.parseFromJson(obj.optString("memoriesJson", "[]"))
        val settings = obj.optString("settingsJson", "{}")
        memories to settings
    }

    fun serializeEnvelopeJson(e: VajraBackupEnvelope): String = JSONObject()
        .put("formatVersion", e.formatVersion)
        .put("backupId", e.backupId)
        .put("createdAtMs", e.createdAtMs)
        .put("deviceId", e.deviceId)
        .put("recordCount", e.recordCount)
        .put("saltB64", e.saltB64)
        .put("ivB64", e.ivB64)
        .put("cipherB64", e.cipherB64)
        .put("payloadSha256", e.payloadSha256)
        .toString(2)

    fun parseEnvelopeJson(raw: String): VajraBackupEnvelope? = runCatching {
        val o = JSONObject(raw)
        VajraBackupEnvelope(
            formatVersion = o.optInt("formatVersion", 1),
            backupId = o.optString("backupId", ""),
            createdAtMs = o.optLong("createdAtMs", 0L),
            deviceId = o.optString("deviceId", ""),
            recordCount = o.optInt("recordCount", 0),
            saltB64 = o.optString("saltB64", ""),
            ivB64 = o.optString("ivB64", ""),
            cipherB64 = o.optString("cipherB64", ""),
            payloadSha256 = o.optString("payloadSha256", "")
        )
    }.getOrNull()

    fun saveLocalBackupFile(context: Context, envelope: VajraBackupEnvelope): File {
        val start = System.currentTimeMillis()
        val dir = File(context.getExternalFilesDir(null), "vajra_backups").apply { mkdirs() }
        val file = File(dir, "${envelope.backupId}.vajra.enc")
        file.writeText(serializeEnvelopeJson(envelope), Charsets.UTF_8)
        saveSchedule(
            context,
            loadSchedule(context).copy(
                lastBackupMs = envelope.createdAtMs,
                lastBackupSha256 = envelope.payloadSha256
            )
        )
        VajraDiagnosticsEngine.recordBackupDuration(context, (System.currentTimeMillis() - start).coerceAtLeast(1L))
        return file
    }

    fun listLocalBackupFiles(context: Context): List<File> {
        val dir = File(context.getExternalFilesDir(null), "vajra_backups")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()?.filter { it.isFile && it.name.endsWith(".vajra.enc") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun deleteLocalBackupFile(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)

    fun loadSchedule(context: Context): VajraBackupSchedule {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_SCHED, null)
            ?: return VajraBackupSchedule()
        return runCatching {
            val o = JSONObject(raw)
            VajraBackupSchedule(
                enabled = o.optBoolean("enabled", false),
                intervalHours = o.optInt("intervalHours", 24).coerceIn(1, 168),
                lastBackupMs = o.optLong("lastBackupMs", 0L),
                lastBackupSha256 = o.optString("lastBackupSha256", "")
            )
        }.getOrDefault(VajraBackupSchedule())
    }

    fun saveSchedule(context: Context, sched: VajraBackupSchedule) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(
            KEY_SCHED,
            JSONObject()
                .put("enabled", sched.enabled)
                .put("intervalHours", sched.intervalHours)
                .put("lastBackupMs", sched.lastBackupMs)
                .put("lastBackupSha256", sched.lastBackupSha256)
                .toString()
        ).apply()
    }
}
