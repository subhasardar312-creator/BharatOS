package com.bharatos.launcher.vajra.cloud

import android.content.Context
import com.bharatos.launcher.system.cloud.BharatCloudClient
import com.bharatos.launcher.vajra.backup.VajraBackupEnvelope
import com.bharatos.launcher.vajra.backup.VajraBackupEngine
import com.bharatos.launcher.vajra.diagnostics.VajraDiagnosticsEngine
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * VAJRA Private Cloud Client (Module 07)
 *
 * Connects to BharatOS Private Server endpoints (/v1/auth and /v1/vajra REST routes) over HTTPS/HTTP:
 * - Strictly checks `posture.cloudOptInEnabled` BEFORE sending any inference query
 * - Enforces Data Minimization before outbound cloud inference requests
 * - Uploads ONLY client-side encrypted AES-256-GCM backups (zero-knowledge)
 * - Gracefully degrades without blocking local AI whenever offline or unconfigured
 */
data class CloudApiResult(
    val ok: Boolean,
    val httpCode: Int,
    val bodyJson: String,
    val errorNote: String = ""
)

data class CloudBackupSummary(
    val backupId: String,
    val createdAtMs: Long,
    val sha256: String,
    val sizeChars: Int
)

object VajraCloudClient {

    private const val PREF_NAME = "bharatos_vajra_cloud_client"
    private const val KEY_TOKEN = "auth_bearer_token"

    fun getBearerToken(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_TOKEN, "")?.trim().orEmpty()

    fun saveBearerToken(context: Context, token: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_TOKEN, token.trim()).apply()
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().remove(KEY_TOKEN).apply()
    }

    private fun postJsonBlocking(baseUrl: String, path: String, payload: JSONObject, token: String? = null): CloudApiResult {
        if (baseUrl.isBlank()) return CloudApiResult(false, 0, "", "No Private Cloud server URL configured")
        return runCatching {
            val conn = (URL("${baseUrl.trimEnd('/')}$path").openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 10000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            CloudApiResult(code in 200..299, code, text, if (code in 200..299) "" else "HTTP $code")
        }.getOrElse {
            CloudApiResult(false, 0, "", it.message ?: "Network unreachable")
        }
    }

    private fun getJsonBlocking(baseUrl: String, path: String, token: String? = null): CloudApiResult {
        if (baseUrl.isBlank()) return CloudApiResult(false, 0, "", "No Private Cloud server URL configured")
        return runCatching {
            val conn = (URL("${baseUrl.trimEnd('/')}$path").openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 10000
                requestMethod = "GET"
                if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            CloudApiResult(code in 200..299, code, text, if (code in 200..299) "" else "HTTP $code")
        }.getOrElse {
            CloudApiResult(false, 0, "", it.message ?: "Network unreachable")
        }
    }

    suspend fun loginOrRegister(context: Context, email: String, password: String, register: Boolean, displayName: String = ""): CloudApiResult =
        withContext(Dispatchers.IO) {
            val base = BharatCloudClient.getServerUrl(context)
            val body = JSONObject().put("email", email).put("password", password)
            if (register) body.put("displayName", displayName)
            val res = postJsonBlocking(base, if (register) "/v1/auth/register" else "/v1/auth/login", body)
            if (res.ok) {
                val tok = runCatching { JSONObject(res.bodyJson).optString("token") }.getOrDefault("")
                if (tok.isNotBlank()) {
                    saveBearerToken(context, tok)
                    BharatCloudClient.setAccountEmail(context, email)
                }
            }
            res
        }

    suspend fun sendConsentGatedCloudInference(
        context: Context,
        rawPrompt: String,
        posture: VajraPrivacyPosture
    ): CloudApiResult = withContext(Dispatchers.IO) {
        if (!VajraSecurityEngine.canSendRemoteInference(posture)) {
            return@withContext CloudApiResult(false, 403, "", "Blocked locally: Cloud AI Consent is OFF")
        }
        val base = BharatCloudClient.getServerUrl(context)
        val token = getBearerToken(context)
        val minimized = VajraSecurityEngine.minimizePromptForCloud(rawPrompt, posture.cloudDataMinimization)
        val body = JSONObject()
            .put("query", minimized)
            .put("zeroRetention", posture.cloudZeroRetentionRequested)
            .put("consentGranted", true)
        val res = postJsonBlocking(base, "/v1/vajra/ai/infer", body, token)
        VajraSecurityEngine.appendAudit(context, "VajraCloud", "Optional cloud inference (ok=${res.ok}, zeroRetention=${posture.cloudZeroRetentionRequested})", leftDevice = res.ok)
        res
    }

    suspend fun uploadEncryptedBackup(context: Context, envelope: VajraBackupEnvelope): CloudApiResult =
        withContext(Dispatchers.IO) {
            val base = BharatCloudClient.getServerUrl(context)
            val token = getBearerToken(context)
            if (token.isBlank()) return@withContext CloudApiResult(false, 401, "", "Sign in inside Cloud Settings first")
            val payload = JSONObject(VajraBackupEngine.serializeEnvelopeJson(envelope))
            val res = postJsonBlocking(base, "/v1/vajra/backup/upload", payload, token)
            VajraDiagnosticsEngine.recordSyncAttempt(context, res.ok, if (res.ok) null else res.errorNote)
            VajraSecurityEngine.appendAudit(context, "VajraBackup", "Uploaded AES-256-GCM ciphertext backup (${envelope.backupId})", leftDevice = res.ok)
            res
        }

    suspend fun listCloudBackups(context: Context): Result<List<CloudBackupSummary>> = withContext(Dispatchers.IO) {
        val base = BharatCloudClient.getServerUrl(context)
        val token = getBearerToken(context)
        val res = getJsonBlocking(base, "/v1/vajra/backup/list", token)
        if (!res.ok) return@withContext Result.failure(IllegalStateException(res.errorNote.ifBlank { "HTTP ${res.httpCode}" }))
        runCatching {
            val arr = JSONObject(res.bodyJson).optJSONArray("backups") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CloudBackupSummary(
                    backupId = o.optString("backup_id"),
                    createdAtMs = o.optLong("created_at_ms", 0L),
                    sha256 = o.optString("payload_sha256"),
                    sizeChars = o.optInt("cipher_len", 0)
                )
            }
        }
    }

    suspend fun registerDevice(context: Context, deviceId: String, modelName: String, ramMb: Int, tierId: String): CloudApiResult =
        withContext(Dispatchers.IO) {
            val base = BharatCloudClient.getServerUrl(context)
            val token = getBearerToken(context)
            val body = JSONObject()
                .put("deviceId", deviceId)
                .put("modelName", modelName)
                .put("totalRamMb", ramMb)
                .put("tierId", tierId)
            postJsonBlocking(base, "/v1/vajra/devices/register", body, token)
        }
}
