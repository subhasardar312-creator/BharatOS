package com.bharatos.launcher.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

data class SystemBridgeStatus(
    val accessibilityActive: Boolean,
    val writeSettingsGranted: Boolean,
    val deviceAdminActive: Boolean,
    val notifListenerActive: Boolean,
    val shizukuInstalled: Boolean
)

data class WifiItemInfo(
    val ssid: String,
    val signalLevel: Int, // 1..4
    val isConnected: Boolean,
    val isSecured: Boolean
)

data class BtDeviceInfo(
    val name: String,
    val address: String,
    val isPaired: Boolean
)

data class ToggleOutcome(
    val newState: Boolean,
    val appliedDirectly: Boolean,
    val messageBn: String,
    val messageEn: String
)

/**
 * BharatOS Direct System Bridge (v2.5.8):
 * Integrates Accessibility Service, Write Settings, Device Admin, Notification Listener,
 * and Shizuku/ADB shell hooks to keep Control Center toggles in-place without forcing
 * jarring jumps to stock Android Settings!
 */
object BharatSystemBridge {

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    /** True only if kernel exposes writable battery input_suspend sysfs node (requires root/privileged HAL). */
    fun isBypassChargingSupported(): Boolean {
        return try {
            val f = File("/sys/class/power_supply/battery/input_suspend")
            f.exists() && f.canWrite()
        } catch (_: Throwable) {
            false
        }
    }

    fun readStatus(context: Context): SystemBridgeStatus {
        return SystemBridgeStatus(
            accessibilityActive = BharatLockAccessibilityService.isRunning(context),
            writeSettingsGranted = canWriteSettings(context),
            deviceAdminActive = BharatDeviceAdminReceiver.isActive(context),
            notifListenerActive = LiveMediaAndNotifBus.isListenerEnabled(context),
            shizukuInstalled = isPackageInstalled(context, "moe.shizuku.privileged.api")
        )
    }

    fun canWriteSettings(context: Context): Boolean {
        return try {
            Settings.System.canWrite(context)
        } catch (_: Throwable) {
            false
        }
    }

    fun openWriteSettings(context: Context) {
        try {
            val i = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(i)
        } catch (_: Throwable) {}
    }

    fun openShizukuApp(context: Context): Boolean {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                true
            } else {
                val market = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(market)
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun isPackageInstalled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Executes an elevated shell command if device grants ADB/su/Shizuku shell bridge; fails cleanly otherwise. */
    private fun tryPrivilegedCmd(cmd: String): Boolean {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            val exit = p.waitFor()
            exit == 0
        } catch (_: Throwable) {
            false
        }
    }

    // ==================== LIVE HARDWARE STATE READERS (100% REAL) ====================

    fun isAirplaneOn(context: Context): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        } catch (_: Throwable) { false }
    }

    fun isMobileDataOn(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val active = cm?.activeNetwork
            val caps = if (active != null) cm.getNetworkCapabilities(active) else null
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) return true
            Settings.Global.getInt(context.contentResolver, "mobile_data", 0) != 0
        } catch (_: Throwable) { false }
    }

    fun isHotspotOn(context: Context): Boolean {
        return runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return false
            val m = wm.javaClass.getDeclaredMethod("isWifiApEnabled")
            m.isAccessible = true
            (m.invoke(wm) as? Boolean) == true
        }.getOrDefault(false)
    }

    fun isHotspotOn(): Boolean = false

    fun isLocationOn(context: Context): Boolean {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        } catch (_: Throwable) { false }
    }

    fun isAutoRotateOn(context: Context): Boolean {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        } catch (_: Throwable) { false }
    }

    fun isAutoBrightnessOn(context: Context): Boolean {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Throwable) { false }
    }

    fun isPowerSaverOn(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        } catch (_: Throwable) { false }
    }

    fun isNfcOn(context: Context): Boolean {
        return try {
            NfcAdapter.getDefaultAdapter(context)?.isEnabled == true
        } catch (_: Throwable) { false }
    }

    fun isDndOn(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL
        } catch (_: Throwable) { false }
    }

    // ==================== HONEST DIRECT TOGGLES WITH REAL SYSTEM FALLBACKS ====================

    fun toggleWifiInPlace(context: Context): ToggleOutcome {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val current = try { wm?.isWifiEnabled == true } catch (_: Throwable) { false }
        val target = !current
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && wm != null) {
            try {
                @Suppress("DEPRECATION")
                if (wm.setWifiEnabled(target)) {
                    return ToggleOutcome(target, true, if (target) "Wi-Fi চালু হয়েছে" else "Wi-Fi বন্ধ হয়েছে", if (target) "Wi-Fi ON" else "Wi-Fi OFF")
                }
            } catch (_: Throwable) {}
        }
        val cmdOk = tryPrivilegedCmd("svc wifi ${if (target) "enable" else "disable"}")
        if (cmdOk) {
            return ToggleOutcome(target, true, if (target) "Wi-Fi চালু হয়েছে (Bridge)" else "Wi-Fi বন্ধ হয়েছে (Bridge)", if (target) "Wi-Fi ON (Bridge)" else "Wi-Fi OFF (Bridge)")
        }
        DeviceSystemHelper.openInternetPanel(context)
        return ToggleOutcome(current, false, "ইনলাইন Wi-Fi প্যানেল খোলা হয়েছে (Android 10+ ডিরেক্ট টগল সীমাবদ্ধ)", "Opened System Wi-Fi Panel (Android 10+ blocks silent toggle)")
    }

    @SuppressLint("MissingPermission")
    fun toggleBluetoothInPlace(context: Context): ToggleOutcome {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter
        if (adapter == null) {
            return ToggleOutcome(false, false, "এই ডিভাইসে ব্লুটুথ হার্ডওয়্যার নেই (Unavailable)", "Bluetooth hardware unavailable")
        }
        val current = try { adapter.isEnabled } catch (_: Throwable) { false }
        val target = !current
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            try {
                @Suppress("DEPRECATION")
                val ok = if (target) adapter.enable() else adapter.disable()
                if (ok) {
                    return ToggleOutcome(target, true, if (target) "ব্লুটুথ চালু হয়েছে" else "ব্লুটুথ বন্ধ হয়েছে", if (target) "Bluetooth ON" else "Bluetooth OFF")
                }
            } catch (_: Throwable) {}
        }
        if (tryPrivilegedCmd("cmd bluetooth_manager ${if (target) "enable" else "disable"}")) {
            return ToggleOutcome(target, true, if (target) "ব্লুটুথ চালু (Bridge)" else "ব্লুটুথ বন্ধ (Bridge)", if (target) "Bluetooth ON (Bridge)" else "Bluetooth OFF (Bridge)")
        }
        if (target) {
            try {
                context.startActivity(
                    Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
                DeviceSystemHelper.openBluetoothSettings(context)
            }
        } else {
            DeviceSystemHelper.openBluetoothSettings(context)
        }
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = if (target) "ব্লুটুথ চালু করার অনুমোদন দিন" else "ব্লুটুথ বন্ধ করতে সিস্টেম প্যানেল খোলা হয়েছে",
            messageEn = if (target) "Confirm Bluetooth ON in system dialog" else "Opened Bluetooth Settings (Android 13+ blocks silent disable)"
        )
    }

    fun toggleMobileDataInPlace(context: Context): ToggleOutcome {
        val current = isMobileDataOn(context)
        val target = !current
        if (tryPrivilegedCmd("svc data ${if (target) "enable" else "disable"}")) {
            return ToggleOutcome(target, true, if (target) "মোবাইল ডেটা চালু (Bridge)" else "মোবাইল ডেটা বন্ধ (Bridge)", if (target) "Mobile Data ON (Bridge)" else "Mobile Data OFF (Bridge)")
        }
        DeviceSystemHelper.openInternetPanel(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "সিস্টেম ডেটা প্যানেল খোলা হয়েছে (প্রিভিলেজড AOSP ছাড়া ডিরেক্ট ডেটা টগল সীমাবদ্ধ)",
            messageEn = "Opened System Internet Panel (Direct Mobile Data toggle requires AOSP privilege)"
        )
    }

    fun toggleHotspotInPlace(context: Context): ToggleOutcome {
        val current = isHotspotOn(context)
        val target = !current
        if (tryPrivilegedCmd("cmd wifi set-softap-enabled ${if (target) "enabled" else "disabled"}")) {
            return ToggleOutcome(target, true, if (target) "হটস্পট চালু (Bridge)" else "হটস্পট বন্ধ (Bridge)", if (target) "Hotspot ON (Bridge)" else "Hotspot OFF (Bridge)")
        }
        DeviceSystemHelper.openHotspotSettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "সিস্টেম হটস্পট পেজ খোলা হয়েছে",
            messageEn = "Opened System Hotspot Settings"
        )
    }

    fun toggleAirplaneInPlace(context: Context): ToggleOutcome {
        val current = isAirplaneOn(context)
        val target = !current
        if (tryPrivilegedCmd("cmd connectivity airplane-mode ${if (target) "enable" else "disable"}")) {
            return ToggleOutcome(target, true, if (target) "এয়ারপ্লেন মোড ON (Bridge)" else "এয়ারপ্লেন মোড OFF (Bridge)", if (target) "Airplane Mode ON (Bridge)" else "Airplane Mode OFF (Bridge)")
        }
        DeviceSystemHelper.openAirplaneSettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "এয়ারপ্লেন মোড সেটিংস খোলা হয়েছে",
            messageEn = "Opened Airplane Mode Settings"
        )
    }

    fun toggleLocationInPlace(context: Context): ToggleOutcome {
        val current = isLocationOn(context)
        val target = !current
        if (tryPrivilegedCmd("settings put secure location_mode ${if (target) 3 else 0}")) {
            return ToggleOutcome(target, true, if (target) "GPS লোকেশন চালু (Bridge)" else "GPS লোকেশন বন্ধ (Bridge)", if (target) "GPS Location ON (Bridge)" else "GPS Location OFF (Bridge)")
        }
        DeviceSystemHelper.openLocationSettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "লোকেশন সেটিংস খোলা হয়েছে",
            messageEn = "Opened Location Settings"
        )
    }

    fun toggleAutoRotateInPlace(context: Context): ToggleOutcome {
        val current = isAutoRotateOn(context)
        val target = !current
        val ok = try {
            if (canWriteSettings(context)) {
                Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (target) 1 else 0)
            } else {
                tryPrivilegedCmd("settings put system accelerometer_rotation ${if (target) 1 else 0}")
            }
        } catch (_: Throwable) { false }
        if (!ok) {
            openWriteSettings(context)
            return ToggleOutcome(current, false, "Modify System Settings (WRITE_SETTINGS) অনুমতি দিন", "Grant Modify System Settings permission to toggle directly")
        }
        return ToggleOutcome(
            newState = target,
            appliedDirectly = true,
            messageBn = if (target) "অটো-রোটেট চালু" else "স্ক্রিন রোটেশন লক",
            messageEn = if (target) "Auto-Rotate ON" else "Rotation Locked"
        )
    }

    fun toggleAutoBrightnessInPlace(context: Context): ToggleOutcome {
        val current = isAutoBrightnessOn(context)
        val target = !current
        val mode = if (target) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        val ok = try {
            if (canWriteSettings(context)) {
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
            } else {
                tryPrivilegedCmd("settings put system screen_brightness_mode $mode")
            }
        } catch (_: Throwable) { false }
        if (!ok) {
            openWriteSettings(context)
            return ToggleOutcome(current, false, "Modify System Settings (WRITE_SETTINGS) অনুমতি দিন", "Grant Modify System Settings permission to toggle directly")
        }
        return ToggleOutcome(
            newState = target,
            appliedDirectly = true,
            messageBn = if (target) "অটো-ব্রাইটনেস চালু (A)" else "ম্যানুয়াল ব্রাইটনেস",
            messageEn = if (target) "Auto-Brightness ON (A)" else "Manual Brightness"
        )
    }

    fun toggleDndInPlace(context: Context): ToggleOutcome {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val current = isDndOn(context)
        val target = !current
        if (nm != null && nm.isNotificationPolicyAccessGranted) {
            try {
                nm.setInterruptionFilter(
                    if (target) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
                return ToggleOutcome(target, true, if (target) "DND চালু হয়েছে" else "DND বন্ধ হয়েছে", if (target) "Do Not Disturb ON" else "Do Not Disturb OFF")
            } catch (_: Throwable) {}
        }
        DeviceSystemHelper.openDndPolicySettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "DND নিয়ন্ত্রণের জন্য Do Not Disturb Access অনুমতি দিন",
            messageEn = "Grant Do Not Disturb Policy Access to toggle DND"
        )
    }

    fun togglePowerSaverInPlace(context: Context): ToggleOutcome {
        val current = isPowerSaverOn(context)
        val target = !current
        if (tryPrivilegedCmd("settings put global low_power ${if (target) 1 else 0}")) {
            return ToggleOutcome(target, true, if (target) "পাওয়ার সেভার মোড ON (Bridge)" else "পাওয়ার সেভার মোড OFF (Bridge)", if (target) "Power Saver ON (Bridge)" else "Power Saver OFF (Bridge)")
        }
        DeviceSystemHelper.openBatterySaverSettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "ব্যাটারি সেভার সেটিংস খোলা হয়েছে",
            messageEn = "Opened Battery Saver Settings"
        )
    }

    fun toggleNfcInPlace(context: Context): ToggleOutcome {
        val adapter = try { NfcAdapter.getDefaultAdapter(context) } catch (_: Throwable) { null }
        if (adapter == null) {
            return ToggleOutcome(
                newState = false,
                appliedDirectly = false,
                messageBn = "এই ফোনে NFC হার্ডওয়্যার নেই (Unavailable)",
                messageEn = "NFC Unavailable on this device"
            )
        }
        val current = adapter.isEnabled
        val target = !current
        if (tryPrivilegedCmd("svc nfc ${if (target) "enable" else "disable"}")) {
            return ToggleOutcome(target, true, if (target) "NFC চালু (Bridge)" else "NFC বন্ধ (Bridge)", if (target) "NFC ON (Bridge)" else "NFC OFF (Bridge)")
        }
        DeviceSystemHelper.openNfcSettings(context)
        return ToggleOutcome(
            newState = current,
            appliedDirectly = false,
            messageBn = "NFC প্যানেল খোলা হয়েছে",
            messageEn = "Opened NFC Panel"
        )
    }

    // ==================== INLINE LONG-PRESS DEVICE LISTS (100% REAL) ====================

    @SuppressLint("MissingPermission")
    fun listNearbyWifiNetworks(context: Context): List<WifiItemInfo> {
        val out = mutableListOf<WifiItemInfo>()
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val hasLoc = hasFineLocationPermission(context)
            @Suppress("DEPRECATION")
            val currentSsid = wm?.connectionInfo?.ssid?.trim('"').orEmpty().takeIf { it != "<unknown ssid>" } ?: ""
            if (currentSsid.isNotBlank()) {
                out.add(WifiItemInfo(currentSsid, 4, true, true))
            }
            if (hasLoc && wm != null) {
                @Suppress("DEPRECATION")
                val scans = wm.scanResults.orEmpty()
                val seen = out.map { it.ssid }.toMutableSet()
                for (sr in scans.sortedByDescending { it.level }) {
                    @Suppress("DEPRECATION")
                    val ssid = sr.SSID?.trim().orEmpty()
                    if (ssid.isNotEmpty() && seen.add(ssid)) {
                        val bars = WifiManager.calculateSignalLevel(sr.level, 4).coerceIn(1, 4)
                        val secured = sr.capabilities.contains("WPA", true) || sr.capabilities.contains("WEP", true)
                        out.add(WifiItemInfo(ssid, bars, false, secured))
                    }
                    if (out.size >= 8) break
                }
            }
        } catch (_: Throwable) {}
        return out
    }

    @SuppressLint("MissingPermission")
    fun listPairedBluetoothDevices(context: Context): List<BtDeviceInfo> {
        val out = mutableListOf<BtDeviceInfo>()
        try {
            val canRead = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            if (canRead) {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val bonded = bm?.adapter?.bondedDevices.orEmpty()
                for (dev in bonded) {
                    val n = dev.name?.trim().orEmpty().ifBlank { dev.address ?: "Bluetooth Device" }
                    out.add(BtDeviceInfo(n, dev.address.orEmpty(), true))
                }
            }
        } catch (_: Throwable) {}
        return out
    }

    /** Instant Hardware Lock Screen: tries Accessibility Service -> Device Admin -> false (BharatOS AOD fallback). */
    fun lockScreenBestEffort(context: Context): Boolean {
        if (BharatLockAccessibilityService.lockHardwareScreen()) return true
        if (BharatDeviceAdminReceiver.lockScreenNow(context)) return true
        return false
    }

    /** Cleans temporary app cache directories and runs GC trim, returning real freed KB (0 if nothing removed). */
    fun cleanJunkCacheKb(context: Context): Long {
        var freed = 0L
        fun purge(dir: File?) {
            if (dir == null || !dir.exists()) return
            dir.listFiles()?.forEach { f ->
                if (f.isDirectory) {
                    purge(f)
                    runCatching { f.delete() }
                } else {
                    val sz = f.length()
                    if (runCatching { f.delete() }.getOrDefault(false)) freed += sz
                }
            }
        }
        purge(context.cacheDir)
        purge(context.externalCacheDir)
        System.gc()
        return freed / 1024L
    }
}
