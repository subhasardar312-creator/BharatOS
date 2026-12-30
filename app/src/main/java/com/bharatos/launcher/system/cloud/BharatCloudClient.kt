package com.bharatos.launcher.system.cloud

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CloudHealthStatus(
    val configured: Boolean,
    val reachable: Boolean,
    val endpoint: String,
    val message: String
)

/**
 * BHARAT OS V3.0 Cloud Client (Part 13).
 * Connects to a user-configured self-hosted or production Bharat Cloud Server (`backend/bharat_cloud_server.py`)
 * over HTTPS/HTTP cleanly, without pretending an unconfigured cloud backend succeeded.
 */
object BharatCloudClient {
    private const val PREF_CLOUD = "bharatos_cloud_client"
    private const val KEY_URL = "server_url"
    private const val KEY_EMAIL = "account_email"

    fun getServerUrl(context: Context): String =
        context.getSharedPreferences(PREF_CLOUD, Context.MODE_PRIVATE).getString(KEY_URL, "")?.trim().orEmpty()

    fun setServerUrl(context: Context, url: String) {
        context.getSharedPreferences(PREF_CLOUD, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_URL, url.trim().trimEnd('/'))
            .apply()
    }

    fun getAccountEmail(context: Context): String =
        context.getSharedPreferences(PREF_CLOUD, Context.MODE_PRIVATE).getString(KEY_EMAIL, "")?.trim().orEmpty()

    fun setAccountEmail(context: Context, email: String) {
        context.getSharedPreferences(PREF_CLOUD, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EMAIL, email.trim())
            .apply()
    }

    suspend fun checkHealth(context: Context): CloudHealthStatus = withContext(Dispatchers.IO) {
        val base = getServerUrl(context)
        if (base.isBlank()) {
            return@withContext CloudHealthStatus(
                configured = false,
                reachable = false,
                endpoint = "",
                message = "No self-hosted Bharat Cloud URL configured — using local encrypted snapshots & Android SAF Drive"
            )
        }
        return@withContext try {
            val conn = (URL("$base/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            val body = runCatching { conn.inputStream.bufferedReader().readText() }.getOrDefault("")
            conn.disconnect()
            if (code == 200) {
                val obj = JSONObject(body)
                CloudHealthStatus(
                    configured = true,
                    reachable = true,
                    endpoint = base,
                    message = "Connected (${obj.optString("status", "ok")} • SQLite=${obj.optString("db", "ok")})"
                )
            } else {
                CloudHealthStatus(true, false, base, "Server returned HTTP $code")
            }
        } catch (t: Throwable) {
            CloudHealthStatus(true, false, base, "Unreachable: ${t.message ?: t.javaClass.simpleName}")
        }
    }
}
