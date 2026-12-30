package com.bharatos.launcher.system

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

data class VaultCredential(
    val id: String,
    val title: String,
    val username: String,
    val password: String,
    val siteUrl: String,
    val notes: String,
    val updatedAt: Long
)

/**
 * Hardware-backed AndroidKeyStore AES-256-GCM encrypted password manager storage.
 * Keys never leave the Android Keystore TEE/StrongBox where supported.
 */
object BharatEncryptedVault {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "bharatos_pwd_vault_key"
    private const val PREF_NAME = "bharatos_encrypted_vault"
    private const val KEY_IV = "vault_iv"
    private const val KEY_DATA = "vault_cipher"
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

    fun loadCredentials(context: Context): List<VaultCredential> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val ivB64 = prefs.getString(KEY_IV, null) ?: return emptyList()
        val dataB64 = prefs.getString(KEY_DATA, null) ?: return emptyList()
        return runCatching {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(dataB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            val arr = JSONArray(plain)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                VaultCredential(
                    id = o.optString("id", UUID.randomUUID().toString().take(8)),
                    title = o.optString("title", ""),
                    username = o.optString("username", ""),
                    password = o.optString("password", ""),
                    siteUrl = o.optString("siteUrl", ""),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCredentials(context: Context, list: List<VaultCredential>): Boolean {
        return runCatching {
            val arr = JSONArray()
            list.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("title", c.title)
                        .put("username", c.username)
                        .put("password", c.password)
                        .put("siteUrl", c.siteUrl)
                        .put("notes", c.notes)
                        .put("updatedAt", c.updatedAt)
                )
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(arr.toString().toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_IV, ivB64)
                .putString(KEY_DATA, dataB64)
                .apply()
            true
        }.getOrDefault(false)
    }

    fun isEncryptionAvailable(): Boolean {
        return runCatching {
            getOrCreateKey()
            true
        }.getOrDefault(false)
    }

    fun generateStrongPassword(length: Int = 16, includeSymbols: Boolean = true): String {
        val base = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        val symbols = "!@#$%^&*()-_=+?"
        val pool = if (includeSymbols) base + symbols else base
        val rng = SecureRandom()
        return buildString {
            repeat(length.coerceIn(8, 32)) {
                append(pool[rng.nextInt(pool.length)])
            }
        }
    }
}
