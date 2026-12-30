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
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.Display
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

data class DeviceMetrics(
    val batteryPct: Int = 0,
    val isCharging: Boolean = false,
    val chargingWatts: Float = 0f,
    val batteryTempC: Float = 0f,
    val batteryHealthEn: String = "Unknown",
    val batteryHealthBn: String = "অজানা",
    val batteryVoltageMv: Int = 0,
    val batteryTech: String = "Unavailable",
    val batteryPlugType: String = "Battery",
    val batteryCycleCount: Int = -1,
    val thermalStatusLabel: String = "Unavailable",
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val volumeFraction: Float = 0.65f,
    val isMusicActive: Boolean = false,
    val isBluetoothOn: Boolean = false,
    val isWifiOn: Boolean = false,
    val isRingerMuted: Boolean = false,
    val netSpeedText: String = "0 KB/s",
    val isMicInUse: Boolean = false,
    val hasNextAlarm: Boolean = false,
    val currentRefreshHz: Int = 60,
    val maxSupportedRefreshHz: Int = 60,
    val supportedRefreshRates: List<Int> = listOf(60),
    val screenResolutionText: String = "Unavailable",
    val androidRelease: String = Build.VERSION.RELEASE ?: "Android",
    val androidSdkInt: Int = Build.VERSION.SDK_INT,
    val securityPatch: String = Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "Unavailable" },
    val cpuAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val hasNfcHardware: Boolean = false,
    val hasStepSensor: Boolean = false,
    val hasCompassSensor: Boolean = false,
    val isPrivilegedSystemApp: Boolean = false,
    val deviceModel: String = Build.MODEL ?: "Android Device",
    val hardwareName: String = Build.HARDWARE ?: "Unknown SoC",
    val kernelVersion: String = System.getProperty("os.version") ?: "Unavailable"
)

object DeviceSystemHelper {

    private var lastTrafficBytes: Long = -1L
    private var lastTrafficMs: Long = 0L

    private fun readLiveNetSpeed(): String {
        return try {
            val rx = android.net.TrafficStats.getTotalRxBytes()
            val tx = android.net.TrafficStats.getTotalTxBytes()
            if (rx == android.net.TrafficStats.UNSUPPORTED.toLong() || tx == android.net.TrafficStats.UNSUPPORTED.toLong()) {
                return "0 KB/s"
            }
            val total = rx + tx
            val now = System.currentTimeMillis()
            if (lastTrafficBytes < 0L || now <= lastTrafficMs) {
                lastTrafficBytes = total
                lastTrafficMs = now
                return "0 KB/s"
            }
            val dtSec = ((now - lastTrafficMs) / 1000.0).coerceAtLeast(0.5)
            val delta = (total - lastTrafficBytes).coerceAtLeast(0L)
            lastTrafficBytes = total
            lastTrafficMs = now
            val bps = delta / dtSec
            when {
                bps >= 1024 * 1024 -> String.format("%.1f MB/s", bps / (1024.0 * 1024.0))
                bps >= 1024 -> String.format("%.0f KB/s", bps / 1024.0)
                else -> "${bps.toInt()} B/s"
            }
        } catch (_: Throwable) {
            "0 KB/s"
        }
    }

    fun readMetrics(context: Context): DeviceMetrics {
        var pct = 0
        var charging = false
        var tempC = 0f
        var watts = 0f
        var healthEn = "Unknown"
        var healthBn = "অজানা"
        var voltageMv = 0
        var tech = "Unavailable"
        var plugType = "Battery"
        var cycleCount = -1
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) pct = (level * 100) / scale
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                tempC = rawTemp / 10f
                voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Unavailable"
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                plugType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                    BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
                    else -> "Battery"
                }
                cycleCount = intent.getIntExtra("android.os.extra.CYCLE_COUNT", -1)
                when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> { healthEn = "Good"; healthBn = "ভালো (Good)" }
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> { healthEn = "Overheat"; healthBn = "অতিরিক্ত গরম" }
                    BatteryManager.BATTERY_HEALTH_DEAD -> { healthEn = "Dead"; healthBn = "নষ্ট" }
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> { healthEn = "Over Voltage"; healthBn = "ওভার ভোল্টেজ" }
                    BatteryManager.BATTERY_HEALTH_COLD -> { healthEn = "Cold"; healthBn = "অতিরিক্ত ঠান্ডা" }
                    BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> { healthEn = "Failure"; healthBn = "ত্রুটি" }
                    else -> { healthEn = "Unknown"; healthBn = "অজানা" }
                }
                if (charging && voltageMv > 0) {
                    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                    val rawCurrent = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
                    val absCurrent = kotlin.math.abs(rawCurrent)
                    val currentAmps = if (absCurrent > 20_000) absCurrent / 1_000_000f else absCurrent / 1_000f
                    val computedW = (voltageMv / 1000f) * currentAmps
                    watts = if (computedW in 0.5f..240f) computedW else 0f
                }
            }
        } catch (_: Throwable) {}

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                when (pm?.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "Normal"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Light Warm"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                    else -> "Unavailable"
                }
            } catch (_: Throwable) { "Unavailable" }
        } else {
            "Unavailable (< Android 10)"
        }

        var usedGb = 0f
        var totalGb = 0f
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                totalGb = (mi.totalMem / (1024f * 1024f * 1024f))
                val availGb = (mi.availMem / (1024f * 1024f * 1024f))
                usedGb = (totalGb - availGb).coerceAtLeast(0f)
            }
        } catch (_: Throwable) {}

        var storageUsed = 0f
        var storageTotal = 0f
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.blockCountLong * stat.blockSizeLong
            val availBytes = stat.availableBlocksLong * stat.blockSizeLong
            storageTotal = totalBytes / (1024f * 1024f * 1024f)
            storageUsed = ((totalBytes - availBytes) / (1024f * 1024f * 1024f)).coerceAtLeast(0f)
        } catch (_: Throwable) {}

        var volFrac = 0f
        var musicActive = false
        var ringerMuted = false
        var micInUse = false
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null) {
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                volFrac = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                musicActive = audio.isMusicActive
                ringerMuted = audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
                micInUse = audio.activeRecordingConfigurations.isNotEmpty()
            }
        } catch (_: Throwable) {}

        var hasAlarm = false
        try {
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
            hasAlarm = alarmMgr?.nextAlarmClock != null
        } catch (_: Throwable) {}

        var btOn = false
        try {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            btOn = bm?.adapter?.isEnabled == true
        } catch (_: Throwable) {}

        var wifiOn = false
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wm != null) wifiOn = wm.isWifiEnabled
        } catch (_: Throwable) {}

        var currentHz = 60
        var maxHz = 60
        var supportedRates = listOf(60)
        var resolutionText = "Unavailable"
        try {
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display: Display? = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: if (context is Activity && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display
                } else {
                    @Suppress("DEPRECATION")
                    (context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager)?.defaultDisplay
                }
            if (display != null) {
                val curMode = display.mode
                currentHz = display.refreshRate.roundToInt().coerceAtLeast(1)
                val modes = display.supportedModes.orEmpty()
                if (modes.isNotEmpty()) {
                    supportedRates = modes.map { it.refreshRate.roundToInt() }.filter { it > 0 }.distinct().sorted()
                    maxHz = supportedRates.maxOrNull() ?: currentHz
                } else {
                    maxHz = currentHz
                    supportedRates = listOf(currentHz)
                }
                val dpi = context.resources.displayMetrics.densityDpi
                resolutionText = "${curMode.physicalWidth}×${curMode.physicalHeight} (${dpi} dpi)"
            }
        } catch (_: Throwable) {}

        val hasNfc = try { NfcAdapter.getDefaultAdapter(context) != null } catch (_: Throwable) { false }
        var hasStep = false
        var hasCompass = false
        try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            hasStep = sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null || sm?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
            hasCompass = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null && sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        } catch (_: Throwable) {}

        val isSystemApp = (context.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

        val brand = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() }.orEmpty()
        val model = Build.MODEL.orEmpty()
        val fullModel = if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model".trim()

        return DeviceMetrics(
            batteryPct = pct,
            isCharging = charging,
            chargingWatts = watts,
            batteryTempC = tempC,
            batteryHealthEn = healthEn,
            batteryHealthBn = healthBn,
            batteryVoltageMv = voltageMv,
            batteryTech = tech,
            batteryPlugType = plugType,
            batteryCycleCount = cycleCount,
            thermalStatusLabel = thermalLabel,
            ramUsedGb = usedGb,
            ramTotalGb = totalGb,
            storageUsedGb = storageUsed,
            storageTotalGb = storageTotal,
            volumeFraction = volFrac,
            isMusicActive = musicActive,
            isBluetoothOn = btOn,
            isWifiOn = wifiOn,
            isRingerMuted = ringerMuted,
            netSpeedText = readLiveNetSpeed(),
            isMicInUse = micInUse,
            hasNextAlarm = hasAlarm,
            currentRefreshHz = currentHz,
            maxSupportedRefreshHz = maxHz,
            supportedRefreshRates = supportedRates,
            screenResolutionText = resolutionText,
            androidRelease = Build.VERSION.RELEASE ?: "Android",
            androidSdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "Unavailable" },
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            cpuCores = Runtime.getRuntime().availableProcessors(),
            hasNfcHardware = hasNfc,
            hasStepSensor = hasStep,
            hasCompassSensor = hasCompass,
            isPrivilegedSystemApp = isSystemApp,
            deviceModel = fullModel.ifBlank { "Android Device" },
            hardwareName = Build.HARDWARE ?: "Unknown SoC",
            kernelVersion = (System.getProperty("os.version") ?: "Unavailable").take(32)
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

    /** Request the phone's highest supported display refresh rate (only if hardware supports it). */
    fun requestMaxRefreshRate(activity: Activity) {
        applyPreferredRefreshRate(activity, -1)
    }

    /**
     * Applies user's chosen display refresh rate on the window using real Display.supportedModes:
     * preferredHz == 0 -> Adaptive system default (modeId 0)
     * preferredHz == -1 -> Highest supported mode on this hardware panel
     * preferredHz > 0 -> Exact matching supported mode (or closest supported rate)
     */
    fun applyPreferredRefreshRate(activity: Activity, preferredHz: Int) {
        try {
            val lp = activity.window.attributes
            if (preferredHz == 0) {
                if (lp.preferredDisplayModeId != 0) {
                    lp.preferredDisplayModeId = 0
                    activity.window.attributes = lp
                }
                return
            }
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            } ?: return
            val modes = display.supportedModes.orEmpty()
            if (modes.isEmpty()) return
            val curW = display.mode.physicalWidth
            val curH = display.mode.physicalHeight
            val sameRes = modes.filter { it.physicalWidth == curW && it.physicalHeight == curH }.ifEmpty { modes.toList() }
            val targetMode = if (preferredHz < 0) {
                sameRes.maxByOrNull { it.refreshRate }
            } else {
                sameRes.minByOrNull { kotlin.math.abs(it.refreshRate - preferredHz) }
            } ?: return
            if (lp.preferredDisplayModeId != targetMode.modeId) {
                lp.preferredDisplayModeId = targetMode.modeId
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

    fun openPrivateDnsSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openNfcSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            launchSystemIntent(context, Settings.Panel.ACTION_NFC, Settings.ACTION_NFC_SETTINGS)
        } else {
            launchSystemIntent(context, Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
        }
    }

    fun openAccessibilitySystemSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_ACCESSIBILITY_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openCaptionSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_CAPTIONING_SETTINGS, Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun openLocaleSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_LOCALE_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openUsageAccessSettings(context: Context) {
        launchSystemIntent(context, Settings.ACTION_USAGE_ACCESS_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openNearbyShare(context: Context) {
        try {
            val intent = Intent("com.google.android.gms.nearby.sharing.ACTION_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            try {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Shared from Bharat OS 3.0.1 — Kranti 1857")
                }
                context.startActivity(Intent.createChooser(share, "Share Nearby").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {}
        }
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

    /** Offline Spot Search Currency Converter (USD, EUR, GBP, AED, JPY, BDT, AUD, CAD <-> INR ₹). */
    fun evaluateCurrencyConversion(raw: String): String? {
        val q = raw.trim().lowercase()
        val m = Regex("^(\\d+(?:\\.\\d+)?)\\s*(usd|eur|gbp|aed|jpy|bdt|aud|cad|inr)(?:\\s+(?:to|in)\\s+(inr|usd|eur|gbp|bdt))?$").find(q)
            ?: return null
        val amount = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = m.groupValues[2]
        val to = m.groupValues[3].ifBlank { if (from == "inr") "usd" else "inr" }
        val toInr = mapOf(
            "inr" to 1.0,
            "usd" to 85.4,
            "eur" to 91.8,
            "gbp" to 108.5,
            "aed" to 23.25,
            "jpy" to 0.56,
            "bdt" to 0.71,
            "aud" to 54.6,
            "cad" to 60.2
        )
        val inrVal = amount * (toInr[from] ?: return null)
        val outVal = inrVal / (toInr[to] ?: return null)
        val sym = when (to) {
            "inr" -> "₹"
            "usd" -> "$"
            "eur" -> "€"
            "gbp" -> "£"
            "bdt" -> "৳"
            else -> to.uppercase() + " "
        }
        return "$sym${String.format("%.2f", outVal)} ${to.uppercase()}"
    }

    /** Real Hardware Flashlight Brightness Control (Low=1, Mid=2, High=3 via API 33+ CameraManager strength level). */
    fun setTorchWithLevel(context: Context, enable: Boolean, level: Int): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull() ?: return false
            if (!enable) {
                cm.setTorchMode(cameraId, false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val chars = cm.getCameraCharacteristics(cameraId)
                val maxLevel = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                if (maxLevel > 1) {
                    val target = when (level.coerceIn(1, 3)) {
                        1 -> (maxLevel * 0.30f).toInt().coerceIn(1, maxLevel)
                        2 -> (maxLevel * 0.65f).toInt().coerceIn(1, maxLevel)
                        else -> maxLevel
                    }
                    cm.turnOnTorchWithStrengthLevel(cameraId, target)
                } else {
                    cm.setTorchMode(cameraId, true)
                }
            } else {
                cm.setTorchMode(cameraId, true)
            }
            vibrateHaptic(context, 16L)
            true
        } catch (_: Throwable) {
            setTorch(context, enable)
        }
    }

    /** Captures a crisp bitmap of the active BharatOS screen for 3-finger full & partial screenshots! */
    fun captureScreenBitmap(activity: Activity?): android.graphics.Bitmap? {
        val view = activity?.window?.decorView?.rootView ?: return null
        if (view.width <= 0 || view.height <= 0) return null
        return try {
            val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            view.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    /** Saves a screenshot bitmap into Pictures/BharatOS/Screenshots via MediaStore and returns its content Uri. */
    fun saveScreenshotPng(context: Context, bmp: android.graphics.Bitmap): Uri? {
        return try {
            val fileName = "BharatOS_SS_${System.currentTimeMillis()}.png"
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BharatOS/Screenshots")
                }
            }
            val uri = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            uri
        } catch (_: Throwable) {
            null
        }
    }

    fun shareText(context: Context, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }

    fun shareAppInfo(context: Context, appLabel: String, pkg: String) {
        shareText(context, "$appLabel — https://play.google.com/store/apps/details?id=$pkg")
    }

    fun openTranslateText(context: Context, text: String) {
        try {
            val encoded = java.net.URLEncoder.encode(text, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/?sl=auto&tl=bn&text=$encoded&op=translate"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {}
    }

    fun openWebSearch(context: Context, query: String) {
        try {
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {}
    }
}
