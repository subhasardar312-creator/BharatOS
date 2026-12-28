package com.bharatos.launcher.system

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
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

object OtaUpdateManager {

    fun currentVersionCode(context: Context): Int {
        return try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode.toInt()
            else @Suppress("DEPRECATION") pi.versionCode
        } catch (_: Throwable) {
            3
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0-BharatOS"
        } catch (_: Throwable) {
            "2.0.0-BharatOS"
        }
    }

    /**
     * Checks a remote HTTPS JSON manifest with format:
     * { "versionCode": 4, "versionName": "2.1.0-BharatOS", "apkUrl": "https://.../BharatOS.apk", "changelog": "...", "releaseDate": "2027-01" }
     */
    suspend fun checkForUpdate(context: Context, manifestUrl: String): Result<OtaReleaseInfo> = withContext(Dispatchers.IO) {
        val currentCode = currentVersionCode(context)
        if (manifestUrl.isBlank()) {
            return@withContext Result.success(
                OtaReleaseInfo(
                    versionCode = currentCode,
                    versionName = currentVersionName(context),
                    changelog = "BharatOS 2.0 Tiranga Edition • All system modules up to date.",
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

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
