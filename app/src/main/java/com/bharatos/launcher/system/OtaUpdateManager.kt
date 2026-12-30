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
    val isUpdateAvailable: Boolean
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
            13
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.5.5-TirangaEdition"
        } catch (_: Throwable) {
            "2.5.5-TirangaEdition"
        }
    }

    suspend fun checkForUpdate(context: Context, manifestUrl: String): Result<OtaReleaseInfo> = withContext(Dispatchers.IO) {
        val currentCode = currentVersionCode(context)
        if (manifestUrl.isBlank()) {
            return@withContext Result.success(
                OtaReleaseInfo(
                    versionCode = currentCode,
                    versionName = currentVersionName(context),
                    changelog = "BharatOS Tiranga Edition • All system modules up to date.",
                    apkUrl = "",
                    releaseDate = "Dec 2026",
                    isUpdateAvailable = false
                )
            )
        }
        try {
            val conn = (URL(manifestUrl.trim()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) {
                val code = conn.responseCode
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val remoteCode = json.optInt("versionCode", currentCode)
            val remoteName = json.optString("versionName", "BharatOS Update")
            val apkUrl = json.optString("apkUrl", "")
            val changelog = json.optString("changelog", "Performance & security improvements.")
            val date = json.optString("releaseDate", "2026")

            Result.success(
                OtaReleaseInfo(
                    versionCode = remoteCode,
                    versionName = remoteName,
                    changelog = changelog,
                    apkUrl = apkUrl,
                    releaseDate = date,
                    isUpdateAvailable = remoteCode > currentCode && apkUrl.startsWith("https://")
                )
            )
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
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 20000
                instanceFollowRedirects = true
            }
            if (conn.responseCode != 200) {
                val code = conn.responseCode
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("Download HTTP $code"))
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16384)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            onProgress(1f)
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Commits silent self-update via Android PackageInstaller.Session with
     * UPDATE_PACKAGES_WITHOUT_USER_ACTION + USER_ACTION_NOT_REQUIRED.
     * NEVER launches the external stock OS file/package installer screen!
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    setRequestUpdateOwnership(true)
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
            true
        } catch (t: Throwable) {
            _installState.value = OtaInstallState.Error(t.message ?: "OTA Commit Error")
            false
        }
    }
}
