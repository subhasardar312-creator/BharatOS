package com.bharatos.launcher.vajra.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * VAJRA Encrypted SQLite Database (Module 05)
 *
 * Manages local relational tables (`chat_history`, `personal_memory`, `automation_history`, `sync_checkpoints`)
 * with schema versioning & migration (v1 -> v2), transactional commits, AndroidKeyStore AES-256-GCM
 * record encryption (never storing keys in code/config), and integrity verification.
 */
data class EncryptedChatRow(
    val id: String,
    val sessionId: String,
    val role: String,
    val plaintextJson: String,
    val createdAtMs: Long,
    val version: Int = 1
)

object VajraDatabaseCrypto {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "bharatos_vajra_sqlite_key"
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

    fun encryptField(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptField(envelopeB64: String): String? = runCatching {
        val raw = Base64.decode(envelopeB64, Base64.NO_WRAP)
        if (raw.size < 14) return@runCatching null
        val ivLen = raw[0].toInt() and 0xFF
        if (raw.size <= 1 + ivLen) return@runCatching null
        val iv = raw.copyOfRange(1, 1 + ivLen)
        val cipherBytes = raw.copyOfRange(1 + ivLen, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrNull()

    fun sha256Hex(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}

object VajraDatabaseSchema {
    const val DB_NAME = "vajra_encrypted.db"
    const val DB_VERSION = 2

    val CREATE_CHAT_TABLE = """
        CREATE TABLE IF NOT EXISTS chat_history (
            id TEXT PRIMARY KEY,
            session_id TEXT NOT NULL,
            role TEXT NOT NULL,
            cipher_payload TEXT NOT NULL,
            created_at_ms INTEGER NOT NULL,
            version INTEGER NOT NULL DEFAULT 1,
            deleted INTEGER NOT NULL DEFAULT 0
        )
    """.trimIndent()

    val CREATE_MEMORY_TABLE = """
        CREATE TABLE IF NOT EXISTS personal_memory (
            id TEXT PRIMARY KEY,
            category TEXT NOT NULL,
            cipher_payload TEXT NOT NULL,
            retention_days INTEGER NOT NULL DEFAULT 0,
            use_count INTEGER NOT NULL DEFAULT 1,
            updated_at_ms INTEGER NOT NULL,
            version INTEGER NOT NULL DEFAULT 1,
            dirty_sync INTEGER NOT NULL DEFAULT 1,
            deleted INTEGER NOT NULL DEFAULT 0
        )
    """.trimIndent()

    val CREATE_AUTOMATION_HISTORY_TABLE = """
        CREATE TABLE IF NOT EXISTS automation_history (
            run_id TEXT PRIMARY KEY,
            routine_id TEXT NOT NULL,
            routine_name TEXT NOT NULL,
            status TEXT NOT NULL,
            executed_at_ms INTEGER NOT NULL,
            details TEXT NOT NULL
        )
    """.trimIndent()

    val CREATE_SYNC_CHECKPOINTS_TABLE = """
        CREATE TABLE IF NOT EXISTS sync_checkpoints (
            device_id TEXT PRIMARY KEY,
            last_sync_version INTEGER NOT NULL DEFAULT 0,
            last_backup_sha256 TEXT NOT NULL DEFAULT '',
            last_sync_at_ms INTEGER NOT NULL DEFAULT 0
        )
    """.trimIndent()
}

class VajraEncryptedDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, VajraDatabaseSchema.DB_NAME, null, VajraDatabaseSchema.DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL(VajraDatabaseSchema.CREATE_CHAT_TABLE)
            db.execSQL(VajraDatabaseSchema.CREATE_MEMORY_TABLE)
            db.execSQL(VajraDatabaseSchema.CREATE_AUTOMATION_HISTORY_TABLE)
            db.execSQL(VajraDatabaseSchema.CREATE_SYNC_CHECKPOINTS_TABLE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.beginTransaction()
        try {
            if (oldVersion < 2) {
                db.execSQL(VajraDatabaseSchema.CREATE_AUTOMATION_HISTORY_TABLE)
                db.execSQL(VajraDatabaseSchema.CREATE_SYNC_CHECKPOINTS_TABLE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun insertEncryptedChat(row: EncryptedChatRow): Boolean {
        return runCatching {
            val cipherPayload = VajraDatabaseCrypto.encryptField(row.plaintextJson)
            val db = writableDatabase
            db.beginTransaction()
            try {
                val cv = ContentValues().apply {
                    put("id", row.id)
                    put("session_id", row.sessionId)
                    put("role", row.role)
                    put("cipher_payload", cipherPayload)
                    put("created_at_ms", row.createdAtMs)
                    put("version", row.version)
                    put("deleted", 0)
                }
                db.insertWithOnConflict("chat_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            true
        }.getOrDefault(false)
    }

    fun loadRecentChats(sessionId: String, limit: Int = 60): List<EncryptedChatRow> {
        val out = mutableListOf<EncryptedChatRow>()
        runCatching {
            val db = readableDatabase
            db.rawQuery(
                "SELECT id, session_id, role, cipher_payload, created_at_ms, version FROM chat_history WHERE session_id=? AND deleted=0 ORDER BY created_at_ms DESC LIMIT ?",
                arrayOf(sessionId, limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val plain = VajraDatabaseCrypto.decryptField(c.getString(3)) ?: continue
                    out.add(
                        EncryptedChatRow(
                            id = c.getString(0),
                            sessionId = c.getString(1),
                            role = c.getString(2),
                            plaintextJson = plain,
                            createdAtMs = c.getLong(4),
                            version = c.getInt(5)
                        )
                    )
                }
            }
        }
        return out.reversed()
    }

    fun verifyDatabaseIntegrity(): Boolean = runCatching {
        readableDatabase.rawQuery("PRAGMA integrity_check", null).use { c ->
            c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
        }
    }.getOrDefault(false)

    fun countStoredChatRows(): Int = runCatching {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM chat_history WHERE deleted=0", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }.getOrDefault(0)

    fun wipeAllTables() {
        runCatching {
            val db = writableDatabase
            db.beginTransaction()
            try {
                db.delete("chat_history", null, null)
                db.delete("personal_memory", null, null)
                db.delete("automation_history", null, null)
                db.delete("sync_checkpoints", null, null)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
