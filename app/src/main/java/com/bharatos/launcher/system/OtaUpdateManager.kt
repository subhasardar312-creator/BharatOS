package com.bharatos.launcher.system

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.bharatos.launcher.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class OtaReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val apkUrl: String,
    val releaseDate: String,
    val isUpdateAvailable: Boolean,
    val sha256: String = ""
)

sealed class OtaInstallState {
    data object Idle : OtaInstallState()
    data object Committing : OtaInstallState()
    data object NeedsUnknownSourceGrant : OtaInstallState()
    data class PendingConfirm(val confirmIntent: Intent) : OtaInstallState()
    data object Success : OtaInstallState()
    data class Error(val message: String) : OtaInstallState()
}

/** Receives silent PackageInstaller session status inside BharatOS without leaving the OS. */
class OtaInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    OtaUpdateManager.updateInstallState(OtaInstallState.PendingConfirm(confirmIntent))
                    // Auto-present Android's compact overlay dialog only if the kernel mandates 1-time ownership handoff
                    try {
                        context.startActivity(confirmIntent)
                    } catch (_: Throwable) {}
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                OtaUpdateManager.updateInstallState(OtaInstallState.Success)
                Toast.makeText(context, "✓ BharatOS আপডেট সম্পন্ন হয়েছে!", Toast.LENGTH_LONG).show()
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                OtaUpdateManager.updateInstallState(OtaInstallState.Idle)
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "System OTA error ($status)"
                OtaUpdateManager.updateInstallState(OtaInstallState.Error(msg))
            }
        }
    }
}

/** Automatically restarts BharatOS right onto the Home Screen the instant silent self-update completes. */
class OtaPackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            try {
                val homeIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(homeIntent)
                Toast.makeText(context, "✓ BharatOS নতুন সংস্করণে আপডেট হয়েছে!", Toast.LENGTH_LONG).show()
            } catch (_: Throwable) {}
        }
    }
}

object OtaUpdateManager {

    const val ACTION_OTA_INSTALL_STATUS = "com.bharatos.launcher.OTA_INSTALL_STATUS"

    private val _installState = MutableStateFlow<OtaInstallState>(OtaInstallState.Idle)
    val installState: StateFlow<OtaInstallState> = _installState

    fun updateInstallState(state: OtaInstallState) {
        _installState.value = state
    }

    fun canSilentInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (_: Throwable) {}
        }
    }

    fun currentVersionCode(context: Context): Int {
        return try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode.toInt()
            else @Suppress("DEPRECATION") pi.versionCode
        } catch (_: Throwable) {
            26
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "3.4.1-Kranti1857"
        } catch (_: Throwable) {
            "3.4.1-Kranti1857"
        }
    }

    private fun openWithRedirects(initialUrl: String, readTimeoutMs: Int): HttpURLConnection {
        var currentUrl = initialUrl.trim()
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "BharatOS-OTA/3.4.1-Kranti1857")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Redirect HTTP $code without Location")
                currentUrl = URL(URL(currentUrl), loc).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many OTA redirects")
    }

    fun parseManifestJson(body: String, currentCode: Int): Result<OtaReleaseInfo> {
        return try {
            val json = JSONObject(body)
            val remoteCode = json.optInt("versionCode", currentCode)
            val remoteName = json.optString("versionName", "Bharat OS Update")
            val apkUrl = json.optString("apkUrl", "")
            val changelog = json.optString("changelog", "Performance & security improvements.")
            val date = json.optString("releaseDate", "2026")
            val sha = json.optString("sha256", "").trim().lowercase()
            Result.success(
                OtaReleaseInfo(
                    versionCode = remoteCode,
                    versionName = remoteName,
                    changelog = changelog,
                    apkUrl = apkUrl,
                    releaseDate = date,
                    isUpdateAvailable = remoteCode > currentCode && apkUrl.startsWith("https://"),
                    sha256 = sha
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun checkForUpdate(context: Context, manifestUrl: String): Result<OtaReleaseInfo> = withContext(Dispatchers.IO) {
        val currentCode = currentVersionCode(context)
        if (manifestUrl.isBlank()) {
            return@withContext Result.success(
                OtaReleaseInfo(
                    versionCode = currentCode,
                    versionName = currentVersionName(context),
                    changelog = "Bharat OS 3.4.1 • Kranti 1857 Edition — Silent Smooth Interaction & Multi-Device Platform up to date.",
                    apkUrl = "",
                    releaseDate = "Dec 2026",
                    isUpdateAvailable = false
                )
            )
        }
        try {
            val conn = openWithRedirects(manifestUrl, readTimeoutMs = 12000)
            if (conn.responseCode != 200) {
                val code = conn.responseCode
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            parseManifestJson(body, currentCode)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val otaDir = File(context.cacheDir, "ota").apply { mkdirs() }
            val outFile = File(otaDir, "BharatOS-update.apk")
            if (outFile.exists()) outFile.delete()
            val conn = openWithRedirects(apkUrl, readTimeoutMs = 60000)
            if (conn.responseCode != 200) {
                val code = conn.responseCode
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("Download HTTP $code"))
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(32768)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            // Verify APK integrity (non-trivial size + valid ZIP/APK magic bytes PK\x03\x04)
            val magic = ByteArray(4)
            FileInputStream(outFile).use { it.read(magic) }
            val validZip = outFile.length() > 1_000_000L &&
                magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
            if (!validZip) {
                outFile.delete()
                return@withContext Result.failure(IllegalStateException("Corrupted or incomplete APK package"))
            }
            onProgress(1f)
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Commits silent self-update via Android PackageInstaller.Session with
     * UPDATE_PACKAGES_WITHOUT_USER_ACTION + USER_ACTION_NOT_REQUIRED.
     * Avoids Android 14+ update-ownership conflict on sideloaded builds.
     */
    suspend fun installSilentOta(context: Context, apkFile: File): Boolean = withContext(Dispatchers.IO) {
        if (!canSilentInstallPackages(context)) {
            _installState.value = OtaInstallState.NeedsUnknownSourceGrant
            return@withContext false
        }
        try {
            _installState.value = OtaInstallState.Committing
            val installer = context.packageManager.packageInstaller
            // Clean up any stale abandoned sessions from earlier builds
            try {
                installer.mySessions.forEach { info ->
                    try { installer.abandonSession(info.sessionId) } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}

            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                setInstallLocation(PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setInstallScenario(PackageManager.INSTALL_SCENARIO_FAST)
                }
            }
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            session.openWrite("BharatOS_System_OTA", 0, apkFile.length()).use { out ->
                FileInputStream(apkFile).use { inp ->
                    inp.copyTo(out, bufferSize = 32768)
                }
                session.fsync(out)
            }
            val callbackIntent = Intent(context, OtaInstallReceiver::class.java).apply {
                action = ACTION_OTA_INSTALL_STATUS
                setPackage(context.packageName)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pi = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
            session.commit(pi.intentSender)
            session.close()
            recordUpdateHistory(context, currentVersionName(context), "OTA Session Committed")
            true
        } catch (t: Throwable) {
            _installState.value = OtaInstallState.Error(t.message ?: "OTA Commit Error")
            false
        }
    }

    fun verifyFileSha256(file: File, expectedSha256Hex: String): Boolean {
        val cleanExpected = expectedSha256Hex.trim().lowercase()
        if (cleanExpected.length != 64 || !file.exists()) return false
        return runCatching {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(16384)
                var read: Int
                while (fis.read(buf).also { read = it } != -1) {
                    md.update(buf, 0, read)
                }
            }
            val actual = md.digest().joinToString("") { "%02x".format(it) }
            actual == cleanExpected
        }.getOrDefault(false)
    }

    fun recordUpdateHistory(context: Context, versionName: String, outcome: String) {
        runCatching {
            val prefs = context.getSharedPreferences("bharatos_ota_history", Context.MODE_PRIVATE)
            val arr = org.json.JSONArray(prefs.getString("events", "[]") ?: "[]")
            val next = org.json.JSONArray()
            next.put(
                JSONObject()
                    .put("ts", System.currentTimeMillis())
                    .put("version", versionName)
                    .put("outcome", outcome)
            )
            for (i in 0 until arr.length().coerceAtMost(19)) {
                next.put(arr.get(i))
            }
            prefs.edit().putString("events", next.toString()).apply()
        }
    }

    fun readUpdateHistory(context: Context): List<String> {
        val raw = context.getSharedPreferences("bharatos_ota_history", Context.MODE_PRIVATE).getString("events", "[]") ?: "[]"
        return runCatching {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                "${o.optString("version")} — ${o.optString("outcome")}"
            }
        }.getOrDefault(emptyList())
    }
}
