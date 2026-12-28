package com.bharatos.launcher.system

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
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

/** Receives PackageInstaller status and shows Android's compact inline update confirmation right over BharatOS. */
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
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(confirmIntent)
                    } catch (_: Throwable) {}
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "✓ BharatOS Updated Successfully!", Toast.LENGTH_LONG).show()
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                Toast.makeText(context, "Update cancelled", Toast.LENGTH_SHORT).show()
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Update failed"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

object OtaUpdateManager {

    const val ACTION_OTA_INSTALL_STATUS = "com.bharatos.launcher.OTA_INSTALL_STATUS"

    fun currentVersionCode(context: Context): Int {
        return try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode.toInt()
            else @Suppress("DEPRECATION") pi.versionCode
        } catch (_: Throwable) {
            9
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.4.0-TirangaEdition"
        } catch (_: Throwable) {
            "2.4.0-TirangaEdition"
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
                connectTimeout = 7000
                readTimeout = 7000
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
                readTimeout = 30000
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
                    val buf = ByteArray(8192)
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
     * Installs downloaded APK via Android PackageInstaller.Session so the update confirmation
     * pops up cleanly right over BharatOS instead of switching away to the stock OS file installer.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        // Primary: In-app PackageInstaller Session (keeps user inside BharatOS task!)
        try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            session.openWrite("BharatOS_Update", 0, apkFile.length()).use { out ->
                FileInputStream(apkFile).use { inp ->
                    inp.copyTo(out)
                }
                session.fsync(out)
            }
            val callbackIntent = Intent(context, OtaInstallReceiver::class.java).apply {
                action = ACTION_OTA_INSTALL_STATUS
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pi = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
            session.commit(pi.intentSender)
            session.close()
            return true
        } catch (_: Throwable) {
            // Fallback: Launch inside same Activity task (NO NEW_TASK jump to stock OS)
            return try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
