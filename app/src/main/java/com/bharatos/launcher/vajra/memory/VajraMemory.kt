package com.bharatos.launcher.vajra.memory

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * VAJRA Personal Memory Engine
 *
 * Local-first, AES-256-GCM encrypted personal memory system backed by AndroidKeyStore.
 * Supports: User Preferences, Approved Personal Facts, Conversation Context, Frequent Commands,
 * Keyword Search Retrieval, Inline Edit, Delete, JSON Export, and Full Wipe.
 */
enum class MemoryCategory(val id: String, val labelEn: String, val labelBn: String) {
    PREFERENCE("pref", "User Preference", "পছন্দ"),
    USER_FACT("fact", "Approved Personal Info", "ব্যক্তিগত তথ্য"),
    CONVERSATION_SUMMARY("summary", "Conversation Summary", "সারাংশ"),
    ASSISTANT_SETTINGS("settings", "Assistant Settings", "সেটিংস"),
    FREQUENT_COMMAND("command", "Frequent Cmd", "প্রচলিত কমান্ড"),
    USER_ROUTINE("routine", "User Routine", "রুটিন"),
    CONTEXTUAL_INFO("context", "Contextual Info", "প্রসঙ্গিক তথ্য");

    companion object {
        fun fromId(id: String): MemoryCategory = when (id.lowercase()) {
            "pref" -> PREFERENCE
            "fact" -> USER_FACT
            "summary" -> CONVERSATION_SUMMARY
            "settings" -> ASSISTANT_SETTINGS
            "command" -> FREQUENT_COMMAND
            "routine" -> USER_ROUTINE
            "context" -> CONTEXTUAL_INFO
            else -> USER_FACT
        }
    }
}

data class VajraMemoryRecord(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String,
    val content: String,
    val category: MemoryCategory = MemoryCategory.USER_FACT,
    val useCount: Int = 1,
    val version: Int = 1,
    val retentionDays: Int = 0, // 0 = persist until user deletes
    val updatedAtMs: Long = System.currentTimeMillis()
)

object VajraMemoryStore {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "bharatos_vajra_memory_key"
    private const val PREF_NAME = "bharatos_vajra_encrypted_memory"
    private const val KEY_IV = "mem_iv"
    private const val KEY_DATA = "mem_cipher"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    fun isHardwareKeystoreReady(): Boolean = runCatching {
        KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        true
    }.getOrDefault(false)

    fun loadMemories(context: Context): List<VajraMemoryRecord> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val ivB64 = prefs.getString(KEY_IV, null) ?: return emptyList()
        val dataB64 = prefs.getString(KEY_DATA, null) ?: return emptyList()
        return runCatching {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(dataB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            pruneExpired(parseFromJson(plain))
        }.getOrDefault(emptyList())
    }

    fun saveMemories(context: Context, list: List<VajraMemoryRecord>): Boolean {
        return runCatching {
            val json = serializeToJson(list)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_DATA, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .apply()
            true
        }.getOrDefault(false)
    }

    fun addOrUpdate(context: Context, record: VajraMemoryRecord): List<VajraMemoryRecord> {
        val current = loadMemories(context).toMutableList()
        val idx = current.indexOfFirst { it.id == record.id }
        if (idx >= 0) {
            val prev = current[idx]
            current[idx] = record.copy(
                version = prev.version + 1,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            current.add(0, record.copy(updatedAtMs = System.currentTimeMillis()))
        }
        saveMemories(context, current)
        return current
    }

    fun recordFrequentCommand(context: Context, commandText: String) {
        val trimmed = commandText.trim()
        if (trimmed.length < 3) return
        val current = loadMemories(context).toMutableList()
        val idx = current.indexOfFirst {
            it.category == MemoryCategory.FREQUENT_COMMAND && it.content.equals(trimmed, ignoreCase = true)
        }
        if (idx >= 0) {
            val old = current[idx]
            current[idx] = old.copy(useCount = old.useCount + 1, version = old.version + 1, updatedAtMs = System.currentTimeMillis())
        } else {
            current.add(
                0,
                VajraMemoryRecord(
                    title = "Command",
                    content = trimmed,
                    category = MemoryCategory.FREQUENT_COMMAND,
                    useCount = 1
                )
            )
        }
        val trimmedList = current.sortedByDescending { it.updatedAtMs }.take(120)
        saveMemories(context, trimmedList)
    }

    fun deleteById(context: Context, id: String): List<VajraMemoryRecord> {
        val next = loadMemories(context).filterNot { it.id == id }
        saveMemories(context, next)
        return next
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    // ---- Pure functions testable on host JVM without KeyStore ----

    fun pruneExpired(records: List<VajraMemoryRecord>, nowMs: Long = System.currentTimeMillis()): List<VajraMemoryRecord> =
        records.filter { rec ->
            rec.retentionDays <= 0 || (nowMs - rec.updatedAtMs) <= rec.retentionDays * 86_400_000L
        }

    fun serializeToJson(list: List<VajraMemoryRecord>): String {
        val arr = JSONArray()
        list.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("title", rec.title)
                    .put("content", rec.content)
                    .put("category", rec.category.id)
                    .put("useCount", rec.useCount)
                    .put("version", rec.version)
                    .put("retentionDays", rec.retentionDays)
                    .put("updatedAtMs", rec.updatedAtMs)
            )
        }
        return arr.toString(2)
    }

    fun parseFromJson(json: String): List<VajraMemoryRecord> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                VajraMemoryRecord(
                    id = o.optString("id", UUID.randomUUID().toString().take(8)),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    category = MemoryCategory.fromId(o.optString("category", "fact")),
                    useCount = o.optInt("useCount", 1),
                    version = o.optInt("version", 1),
                    retentionDays = o.optInt("retentionDays", 0),
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Semantic trigram + token similarity scorer supporting offline retrieval across all 7 categories.
     */
    fun semanticSimilarityScore(query: String, record: VajraMemoryRecord): Int {
        val q = query.trim().lowercase()
        if (q.isBlank()) return 1
        val hay = "${record.title} ${record.content} ${record.category.labelEn}".lowercase()
        val tokens = q.split(Regex("\\s+")).filter { it.length >= 2 }
        val exactHits = tokens.count { hay.contains(it) } * 12
        val qGrams = q.windowed(3, 1, partialWindows = true).toSet()
        val hGrams = hay.windowed(3, 1, partialWindows = true).toSet()
        val overlap = qGrams.intersect(hGrams).size
        return exactHits + (overlap * 2) + (if (hay.contains(q)) 28 else 0) + record.useCount.coerceAtMost(5)
    }

    fun searchRelevant(records: List<VajraMemoryRecord>, query: String, limit: Int = 5): List<VajraMemoryRecord> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return records.sortedByDescending { it.updatedAtMs }.take(limit)
        return records.mapNotNull { r ->
            val score = semanticSimilarityScore(q, r)
            if (score >= 4) r to score else null
        }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
