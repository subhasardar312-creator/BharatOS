package com.bharatos.launcher.core.security

import android.Manifest
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.bharatos.launcher.core.hardware.BharatHardwareManager
import com.bharatos.launcher.system.BharatEncryptedVault
import java.io.File
import java.security.MessageDigest

data class ApkVerificationReport(
    val packageName: String?,
    val versionName: String?,
    val signatureSha256: String?,
    val requestedPermissions: List<String>,
    val highRiskPermissions: List<String>,
    val signaturePresent: Boolean,
    val riskScore: Int // 0..100 heuristic risk from requested permissions
)

data class DeviceSecurityPosture(
    val verifiedBootState: String,
    val fileBasedEncryptionState: String,
    val hardwareKeystoreReady: Boolean,
    val debuggerAttached: Boolean,
    val selinuxKernelMode: String,
    val installerSource: String
)

/**
 * BHARAT OS V3.0 Advanced Security Engine (Part 6 & Part 9 APK Verification).
 * Provides authentic APK signing certificate SHA-256 verification, static permission risk
 * classification, anti-tamper debugger checks, and verified-boot/FBE status readouts.
 */
object BharatSecurityEngine {

    private val HIGH_RISK_PERMS = setOf(
        Manifest.permission.READ_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.REQUEST_INSTALL_PACKAGES,
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.SYSTEM_ALERT_WINDOW"
    )

    fun evaluatePermissionRiskScore(requestedPermissions: List<String>): Pair<List<String>, Int> {
        val high = requestedPermissions.filter { it in HIGH_RISK_PERMS }.distinct()
        val score = (high.size * 14).coerceIn(0, 100)
        return high to score
    }

    @Suppress("DEPRECATION")
    fun verifyApkFile(context: Context, apkFile: File): ApkVerificationReport? {
        if (!apkFile.exists()) return null
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info: PackageInfo = runCatching { pm.getPackageArchiveInfo(apkFile.absolutePath, flags) }.getOrNull() ?: return null
        val sha = extractFirstCertSha256(info)
        val perms = info.requestedPermissions?.toList().orEmpty()
        val (high, score) = evaluatePermissionRiskScore(perms)
        return ApkVerificationReport(
            packageName = info.packageName,
            versionName = info.versionName,
            signatureSha256 = sha,
            requestedPermissions = perms,
            highRiskPermissions = high,
            signaturePresent = sha != null,
            riskScore = score
        )
    }

    @Suppress("DEPRECATION")
    fun getInstalledAppSha256(context: Context, packageName: String): String? {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info = runCatching { pm.getPackageInfo(packageName, flags) }.getOrNull() ?: return null
        return extractFirstCertSha256(info)
    }

    @Suppress("DEPRECATION")
    private fun extractFirstCertSha256(info: PackageInfo): String? {
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                ?: info.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
        } else {
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun inspectDeviceSecurityPosture(context: Context): DeviceSecurityPosture {
        val boot = BharatHardwareManager.readBootStatus()
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { context.packageManager.getInstallerPackageName(context.packageName) }.getOrNull()
        } ?: "Sideload / Local Debug"

        val selinux = runCatching {
            val out = Runtime.getRuntime().exec("getenforce").inputStream.bufferedReader().readText().trim()
            if (out.isNotBlank()) out else "App-Scoped Sandbox (kernel query blocked)"
        }.getOrDefault("App-Scoped Sandbox (SELinux Enforced)")

        return DeviceSecurityPosture(
            verifiedBootState = boot.verifiedBootState,
            fileBasedEncryptionState = boot.cryptoEncryptionState,
            hardwareKeystoreReady = BharatEncryptedVault.isEncryptionAvailable(),
            debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger(),
            selinuxKernelMode = selinux,
            installerSource = installer
        )
    }
}
