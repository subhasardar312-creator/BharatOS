package com.bharatos.launcher.core.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File

data class CpuCoreSample(
    val coreIndex: Int,
    val curFreqKhz: Long?,
    val maxFreqKhz: Long?,
    val governor: String?
)

data class SensorProbeRecord(
    val type: Int,
    val category: String,
    val name: String,
    val vendor: String,
    val powerMa: Float
)

data class CameraModuleInfo(
    val cameraId: String,
    val facingLabel: String,
    val hasFlash: Boolean
)

data class BootAndSystemPropStatus(
    val activeSlot: String,
    val verifiedBootState: String,
    val cryptoEncryptionState: String,
    val bharatInitStage: String,
    val safeModeActive: Boolean,
    val aospPropAccessRestricted: Boolean
)

data class HardwareInventorySnapshot(
    val cpuCores: List<CpuCoreSample>,
    val cameras: List<CameraModuleInfo>,
    val audioOutputs: List<String>,
    val audioInputs: List<String>,
    val hasVibrator: Boolean,
    val vibratorAmplitudeControl: Boolean,
    val biometricCapability: String,
    val sensors: List<SensorProbeRecord>,
    val thermalStatusLabel: String,
    val bootStatus: BootAndSystemPropStatus
)

/**
 * BHARAT OS V3.0 Hardware Management Engine (Part 2 + Part 1 Boot Properties).
 * Queries genuine kernel sysfs nodes (when permitted), Camera2, AudioManager, Vibrator,
 * BiometricManager, SensorManager, and AOSP system properties honestly.
 */
object BharatHardwareManager {

    fun readSystemProperty(key: String): String? {
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java, String::class.java)
            val v = (get.invoke(null, key, "") as? String)?.trim()
            if (v.isNullOrEmpty()) null else v
        } catch (_: Throwable) {
            null
        }
    }

    fun readBootStatus(): BootAndSystemPropStatus {
        val slot = readSystemProperty("ro.boot.slot_suffix")
        val vb = readSystemProperty("ro.boot.verifiedbootstate")
        val enc = readSystemProperty("ro.crypto.state")
        val stage = readSystemProperty("ro.bharatos.init.stage")
        val safe = readSystemProperty("persist.sys.safemode") == "1"
        val restricted = (slot == null && vb == null && stage == null)
        return BootAndSystemPropStatus(
            activeSlot = slot ?: "Unavailable (Non-AOSP Sandbox)",
            verifiedBootState = vb ?: "Unavailable (SELinux Hidden)",
            cryptoEncryptionState = enc ?: "Unavailable",
            bharatInitStage = stage ?: "Standard Launcher Runtime",
            safeModeActive = safe,
            aospPropAccessRestricted = restricted
        )
    }

    fun readCpuCores(sysfsPrefix: String = "/sys"): List<CpuCoreSample> {
        val count = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
        return (0 until count).map { idx ->
            val base = "$sysfsPrefix/devices/system/cpu/cpu$idx/cpufreq"
            val cur = readSmallIntFile("$base/scaling_cur_freq")
            val max = readSmallIntFile("$base/cpuinfo_max_freq")
            val gov = runCatching { File("$base/scaling_governor").takeIf { it.canRead() }?.readText()?.trim() }.getOrNull()
            CpuCoreSample(idx, cur, max, gov)
        }
    }

    private fun readSmallIntFile(path: String): Long? = runCatching {
        val f = File(path)
        if (f.exists() && f.canRead()) f.readText().trim().toLongOrNull() else null
    }.getOrNull()

    fun probeSensors(context: Context): List<SensorProbeRecord> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return emptyList()
        return runCatching {
            sm.getSensorList(Sensor.TYPE_ALL).map { s ->
                SensorProbeRecord(
                    type = s.type,
                    category = classifySensorType(s.type),
                    name = s.name,
                    vendor = s.vendor,
                    powerMa = s.power
                )
            }
        }.getOrDefault(emptyList())
    }

    fun classifySensorType(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_MAGNETIC_FIELD -> "Compass (Magnetometer)"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_LIGHT -> "Light Sensor"
        Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_STEP_DETECTOR -> "Step / Pedometer"
        Sensor.TYPE_PRESSURE -> "Barometer"
        else -> "Other ($type)"
    }

    fun collectInventory(context: Context): HardwareInventorySnapshot {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val cameras = runCatching {
            cm?.cameraIdList.orEmpty().map { id ->
                val ch = cm!!.getCameraCharacteristics(id)
                val facing = when (ch.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "Back"
                    CameraCharacteristics.LENS_FACING_FRONT -> "Front"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
                    else -> "Unknown"
                }
                CameraModuleInfo(
                    cameraId = id,
                    facingLabel = facing,
                    hasFlash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                )
            }
        }.getOrDefault(emptyList())

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outputs = runCatching {
            am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
                .map { "${describeAudioDeviceType(it.type)} (${it.productName})" }.distinct()
        }.getOrDefault(emptyList())
        val inputs = runCatching {
            am?.getDevices(AudioManager.GET_DEVICES_INPUTS).orEmpty()
                .map { "${describeAudioDeviceType(it.type)} (${it.productName})" }.distinct()
        }.getOrDefault(emptyList())

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        val hasVib = vibrator?.hasVibrator() == true
        val ampCtrl = vibrator?.hasAmplitudeControl() == true

        val bioStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            when (bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
                BiometricManager.BIOMETRIC_SUCCESS -> "Hardware Biometric Ready"
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Hardware Present (None Enrolled)"
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No Biometric Hardware"
                else -> "Biometric Status Unavailable"
            }
        } else {
            "Legacy Keyguard/Fingerprint API"
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal (No Throttling)"
                PowerManager.THERMAL_STATUS_LIGHT -> "Warm (Light)"
                PowerManager.THERMAL_STATUS_MODERATE -> "Hot (Moderate)"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe Throttling"
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "CRITICAL Overheat!"
                else -> "Normal"
            }
        } else "Unavailable (API < 29)"

        return HardwareInventorySnapshot(
            cpuCores = readCpuCores(),
            cameras = cameras,
            audioOutputs = outputs,
            audioInputs = inputs,
            hasVibrator = hasVib,
            vibratorAmplitudeControl = ampCtrl,
            biometricCapability = bioStatus,
            sensors = probeSensors(context),
            thermalStatusLabel = thermal,
            bootStatus = readBootStatus()
        )
    }

    private fun describeAudioDeviceType(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Builtin Speaker"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Builtin Mic"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Audio"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired 3.5mm"
        else -> "AudioDev #$type"
    }
}
