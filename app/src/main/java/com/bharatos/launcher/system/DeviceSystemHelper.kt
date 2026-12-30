package com.bharatos.launcher.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

data class DeviceMetrics(
    val batteryPct: Int = 85,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 32.0f,
    val ramUsedGb: Float = 4.2f,
    val ramTotalGb: Float = 8.0f,
    val storageUsedGb: Float = 42.0f,
    val storageTotalGb: Float = 128.0f,
    val volumeFraction: Float = 0.65f,
    val isMusicActive: Boolean = false,
    val isBluetoothOn: Boolean = false,
    val isWifiOn: Boolean = true,
    val isRingerMuted: Boolean = false,
    val deviceModel: String = Build.MODEL ?: "Bharat Phone",
    val hardwareName: String = Build.HARDWARE ?: "Bharat SoC",
    val kernelVersion: String = System.getProperty("os.version") ?: "6.12-bharat-gki"
)

object DeviceSystemHelper {

    fun readMetrics(context: Context): DeviceMetrics {
        var pct = 85
        var charging = false
        var tempC = 32.0f
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) pct = (level * 100) / scale
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320)
                tempC = rawTemp / 10f
            }
        } catch (_: Throwable) {}

        var usedGb = 4.0f
        var totalGb = 8.0f
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                totalGb = (mi.totalMem / (1024f * 1024f * 1024f))
                val availGb = (mi.availMem / (1024f * 1024f * 1024f))
                usedGb = (totalGb - availGb).coerceAtLeast(0.5f)
            }
        } catch (_: Throwable) {}

        var storageUsed = 42.0f
        var storageTotal = 128.0f
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.blockCountLong * stat.blockSizeLong
            val availBytes = stat.availableBlocksLong * stat.blockSizeLong
            storageTotal = totalBytes / (1024f * 1024f * 1024f)
            storageUsed = ((totalBytes - availBytes) / (1024f * 1024f * 1024f)).coerceAtLeast(1f)
        } catch (_: Throwable) {}

        var volFrac = 0.65f
        var musicActive = false
        var ringerMuted = false
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null) {
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                volFrac = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                musicActive = audio.isMusicActive
                ringerMuted = audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
            }
        } catch (_: Throwable) {}

        var btOn = false
        try {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            btOn = bm?.adapter?.isEnabled == true
        } catch (_: Throwable) {}

        var wifiOn = true
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wm != null) wifiOn = wm.isWifiEnabled
        } catch (_: Throwable) {}

        val brand = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() }.orEmpty()
        val model = Build.MODEL.orEmpty()
        val fullModel = if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model".trim()

        return DeviceMetrics(
            batteryPct = pct,
            isCharging = charging,
            batteryTempC = tempC,
            ramUsedGb = usedGb,
            ramTotalGb = totalGb,
            storageUsedGb = storageUsed,
            storageTotalGb = storageTotal,
            volumeFraction = volFrac,
            isMusicActive = musicActive,
            isBluetoothOn = btOn,
            isWifiOn = wifiOn,
            isRingerMuted = ringerMuted,
            deviceModel = fullModel.ifBlank { "BharatOS Flagship" },
            hardwareName = Build.HARDWARE ?: "Bharat SoC",
            kernelVersion = (System.getProperty("os.version") ?: "6.12-bharat-gki").take(26)
        )
    }

    /** Direct in-place Bluetooth toggle without opening Settings whenever Android allows it. */
    @SuppressLint("MissingPermission")
    fun toggleBluetoothDirect(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    val act = context as? Activity
                    if (act != null) {
                        ActivityCompat.requestPermissions(
                            act,
                            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                            1042
                        )
                        Toast.makeText(context, "Allow Bluetooth permission & tap again", Toast.LENGTH_SHORT).show()
                        return false
                    }
                }
            }

            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter
            if (adapter == null) {
                Toast.makeText(context, "Bluetooth not supported", Toast.LENGTH_SHORT).show()
                return false
            }

            val currentlyOn = adapter.isEnabled
            if (!currentlyOn) {
                @Suppress("DEPRECATION")
                val enabledDirectly = try { adapter.enable() } catch (_: Throwable) { false }
                if (enabledDirectly) {
                    vibrateHaptic(context, 18L)
                    Toast.makeText(context, "Bluetooth ON", Toast.LENGTH_SHORT).show()
                    return true
                }
                // Android 13+: show inline system popup dialog instead of jumping to full Settings!
                val reqIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(reqIntent)
                true
            } else {
                @Suppress("DEPRECATION")
                val disabledDirectly = try { adapter.disable() } catch (_: Throwable) { false }
                if (disabledDirectly) {
                    vibrateHaptic(context, 18L)
                    Toast.makeText(context, "Bluetooth OFF", Toast.LENGTH_SHORT).show()
                    return true
                }
                // Android 13+ blocks silent disable for non-system apps; fallback gracefully
                openBluetoothSettings(context)
                false
            }
        } catch (_: Throwable) {
            openBluetoothSettings(context)
            false
        }
    }

    /** Direct in-place Silent / Vibrate / Normal Ring toggle right inside Control Center. */
    fun toggleRingerModeDirect(context: Context): Boolean {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val next = if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                AudioManager.RINGER_MODE_VIBRATE
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            audio.ringerMode = next
            vibrateHaptic(context, 16L)
            Toast.makeText(
                context,
                if (next == AudioManager.RINGER_MODE_NORMAL) "Sound: Ring ON" else "Sound: Vibrate / Silent",
                Toast.LENGTH_SHORT
            ).show()
            true
        } catch (_: Throwable) {
            openSoundSettings(context)
            false
        }
    }

    /** Direct Wi-Fi toggle on Android <=9 and floating inline Internet Bottom Sheet on Android 10+ (never opens full Settings). */
    fun toggleWifiDirect(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                if (wm != null) {
                    @Suppress("DEPRECATION")
                    val next = !wm.isWifiEnabled
                    @Suppress("DEPRECATION")
                    wm.isWifiEnabled = next
                    vibrateHaptic(context, 16L)
                    Toast.makeText(context, if (next) "Wi-Fi ON" else "Wi-Fi OFF", Toast.LENGTH_SHORT).show()
                    return true
                }
            }
            openInternetPanel(context)
            true
        } catch (_: Throwable) {
            openInternetPanel(context)
            false
        }
    }

    /** Request the phone's highest supported display refresh rate (90Hz / 120Hz / 144Hz) for ultra-silky animations. */
    fun requestMaxRefreshRate(activity: Activity) {
        try {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            } ?: return
            val bestMode = display.supportedModes.maxByOrNull { it.refreshRate } ?: return
            val lp = activity.window.attributes
            if (lp.preferredDisplayModeId != bestMode.modeId) {
                lp.preferredDisplayModeId = bestMode.modeId
                activity.window.attributes = lp
            }
        } catch (_: Throwable) {}
    }

    /** Paints BharatOS's exact HD Wallpaper (from 288+ WallpaperEngine catalog or custom gallery photo) onto Android's System & Lock Screen so stock OS wallpaper never flashes! */
    fun syncSystemWallpaper(context: Context, styleId: String) {
        try {
            val wm = android.app.WallpaperManager.getInstance(context)
            val bmp = WallpaperEngine.renderById(context, styleId, 1080, 2340)
            wm.setBitmap(
                bmp,
                null,
                true,
                android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK
            )
            bmp.recycle()
        } catch (_: Throwable) {}
    }

    fun setMediaVolumeFraction(context: Context, fraction: Float) {
        setStreamVolumeFraction(context, AudioManager.STREAM_MUSIC, fraction)
    }

    fun setStreamVolumeFraction(context: Context, streamType: Int, fraction: Float) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = audio.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val target = (fraction.coerceIn(0f, 1f) * max).toInt()
            audio.setStreamVolume(streamType, target, 0)
        } catch (_: Throwable) {}
    }

    fun getStreamVolumeFraction(context: Context, streamType: Int): Float {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.7f
            val max = audio.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val cur = audio.getStreamVolume(streamType)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0.7f
        }
    }

    fun getRingerMode(context: Context): Int {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return AudioManager.RINGER_MODE_NORMAL
            audio.ringerMode
        } catch (_: Throwable) {
            AudioManager.RINGER_MODE_NORMAL
        }
    }

    fun setRingerModeDirect(context: Context, targetMode: Int): Boolean {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            if (targetMode == AudioManager.RINGER_MODE_SILENT && nm != null && !nm.isNotificationPolicyAccessGranted) {
                audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            } else {
                audio.ringerMode = targetMode
            }
            vibrateHaptic(context, 16L)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun setWindowBrightness(context: Context, fraction: Float) {
        try {
            val activity = context as? Activity ?: return
            val lp = activity.window.attributes
            lp.screenBrightness = fraction.coerceIn(0.08f, 1.0f)
            activity.window.attributes = lp
        } catch (_: Throwable) {}
    }

    /** Dims OLED panel to near-zero (0.01f) during BharatOS Double-Tap Sleep/AOD, and restores brightness on Double-Tap Wake. */
    fun setAodSleepBrightness(activity: Activity?, sleeping: Boolean, restoreFraction: Float) {
        if (activity == null) return
        try {
            val lp = activity.window.attributes
            lp.screenBrightness = if (sleeping) 0.01f else restoreFraction.coerceIn(0.08f, 1.0f)
            activity.window.attributes = lp
        } catch (_: Throwable) {}
    }

    fun sendMediaKey(context: Context, keyCode: Int) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Throwable) {}
    }

    fun setTorch(context: Context, enable: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            } ?: cm.cameraIdList.firstOrNull() ?: return false
            cm.setTorchMode(cameraId, enable)
            vibrateHaptic(context, 16L)
            true
        } catch (_: Throwable) {
            Toast.makeText(context, "Flashlight unavailable on this device", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openCamera(context: Context) {
        try {
            context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            Toast.makeText(context, "Camera app not found", Toast.LENGTH_SHORT).show()
        }
    }

    fun openCalculatorApp(context: Context): Boolean {
        val calcPkgs = listOf(
            "com.google.android.calculator",
            "com.sec.android.app.popupcalculator",
            "com.miui.calculator",
            "com.oneplus.calculator",
            "com.android.calculator2"
        )
        for (pkg in calcPkgs) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            }
        }
        return false
    }

    fun openHotspotSettings(context: Context) {
        launchSystemIntent(context, "android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openLocationSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openCastSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_CAST_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS)
    }

    fun openBatterySaverSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY)
    }

    fun openHomeLauncherSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && context is Activity) {
            try {
                val rm = context.getSystemService(Context.ROLE_SERVICE) as? android.app.role.RoleManager
                if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) &&
                    !rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
                ) {
                    val intent = rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
                    context.startActivityForResult(intent, 2048)
                    return
                }
            } catch (_: Throwable) {}
        }
        launchSystemIntent(context, Settings.ACTION_HOME_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(intent, 0)
            resolved?.activityInfo?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    fun exitToOriginalOs(context: Context) {
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val others = context.packageManager.queryIntentActivities(homeIntent, 0)
                .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
            val original = others.firstOrNull()
            if (original != null) {
                val launch = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    setClassName(original.activityInfo.packageName, original.activityInfo.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(launch)
                return
            }
        } catch (_: Throwable) {}
        try {
            (context as? Activity)?.moveTaskToBack(true)
        } catch (_: Throwable) {
            openHomeLauncherSettings(context)
        }
    }

    fun openInternetPanel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            launchSystemIntent(context, Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
        } else {
            launchSystemIntent(context, Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_SETTINGS)
        }
    }

    fun openAirplaneSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openMobileDataSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openVolumePanel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            launchSystemIntent(context, Settings.Panel.ACTION_VOLUME, Settings.ACTION_SOUND_SETTINGS)
        } else {
            launchSystemIntent(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
        }
    }

    fun openSoundSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openBluetoothSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openDisplaySettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openBatterySettings(context: Context) {
        launchSystemIntent(context, Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_SETTINGS)
    }

    fun openSecuritySettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openAppsSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openSystemSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openVpnSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_VPN_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openDataUsageSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_DATA_USAGE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openDateSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_DATE_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openPrivacySettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_SECURITY_SETTINGS)
    }

    fun openStorageSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openDndPolicySettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, Settings.ACTION_SOUND_SETTINGS)
    }

    fun openDeveloperSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, Settings.ACTION_DEVICE_INFO_SETTINGS)
    }

    fun launchUpiApp(context: Context): Boolean {
        val upiPackages = listOf(
            "com.google.android.apps.nbu.paisa.user",
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "in.amazon.mShop.android.shopping"
        )
        for (pkg in upiPackages) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            }
        }
        Toast.makeText(context, "No UPI app installed (GPay / PhonePe / Paytm / BHIM)", Toast.LENGTH_SHORT).show()
        return false
    }

    fun vibrateHaptic(context: Context, durationMs: Long = 22L) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Throwable) {}
    }

    fun promptBiometric(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFallbackToPin()
            return
        }
        try {
            val executor = context.mainExecutor
            val prompt = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton("Use PIN", executor) { _, _ -> onFallbackToPin() }
                .build()
            prompt.authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onFallbackToPin()
                    }
                }
            )
        } catch (_: Throwable) {
            onFallbackToPin()
        }
    }

    private fun launchSystemIntent(context: Context, primaryAction: String, fallbackAction: String) {
        try {
            context.startActivity(Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            try {
                context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {}
        }
    }

    fun evaluateSimpleMath(raw: String): String? {
        val expr = raw.replace(" ", "").replace("×", "*").replace("÷", "/")
        if (expr.length < 3 || !expr.any { it in "+-*/" }) return null
        if (!expr.all { it in "0123456789.+-*/" }) return null
        return try {
            val tokens = mutableListOf<String>()
            var num = StringBuilder()
            for (ch in expr) {
                if (ch in "0123456789.") {
                    num.append(ch)
                } else {
                    if (num.isNotEmpty()) {
                        tokens.add(num.toString())
                        num = StringBuilder()
                    }
                    tokens.add(ch.toString())
                }
            }
            if (num.isNotEmpty()) tokens.add(num.toString())
            if (tokens.size < 3 || tokens.size % 2 == 0) return null

            val pass1 = mutableListOf<String>()
            var i = 0
            while (i < tokens.size) {
                val tk = tokens[i]
                if ((tk == "*" || tk == "/") && pass1.isNotEmpty() && i + 1 < tokens.size) {
                    val left = pass1.removeAt(pass1.lastIndex).toDouble()
                    val right = tokens[i + 1].toDouble()
                    if (tk == "/" && right == 0.0) return null
                    val res = if (tk == "*") left * right else left / right
                    pass1.add(res.toString())
                    i += 2
                } else {
                    pass1.add(tk)
                    i++
                }
            }

            var acc = pass1[0].toDouble()
            var j = 1
            while (j + 1 < pass1.size) {
                val op = pass1[j]
                val rhs = pass1[j + 1].toDouble()
                acc = if (op == "+") acc + rhs else acc - rhs
                j += 2
            }
            if (!acc.isFinite()) return null
            if (acc == acc.toLong().toDouble()) acc.toLong().toString()
            else String.format("%.4f", acc).trimEnd('0').trimEnd('.')
        } catch (_: Throwable) {
            null
        }
    }
}
