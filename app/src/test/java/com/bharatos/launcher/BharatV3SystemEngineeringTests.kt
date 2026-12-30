package com.bharatos.launcher

import android.hardware.Sensor
import android.telephony.TelephonyManager
import android.view.InputDevice
import com.bharatos.launcher.core.hardware.BharatHardwareManager
import com.bharatos.launcher.core.security.BharatSecurityEngine
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.OtaUpdateManager
import com.bharatos.launcher.system.accessibility.BharatAccessibilityEngine
import com.bharatos.launcher.system.accessibility.BharatColorCorrectionMode
import com.bharatos.launcher.system.backup.BackupCategory
import com.bharatos.launcher.system.backup.BackupScheduleConfig
import com.bharatos.launcher.system.backup.BharatBackupEngine
import com.bharatos.launcher.system.connectivity.BharatDeviceConnectivityEngine
import com.bharatos.launcher.system.i18n.BharatI18nEngine
import com.bharatos.launcher.system.network.BharatNetworkEngine
import com.bharatos.launcher.system.power.BharatPowerEngine
import com.bharatos.launcher.system.telephony.BharatTelephonyEngine
import com.bharatos.launcher.ui.Strings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * Automated JVM unit test suite verifying BHARAT OS V3.0 System Engineering modules:
 * - Telephony emergency compliance & 5G/4G/VoWiFi classification
 * - Network human-readable byte formatting
 * - Thermal overheating protection & profile selection
 * - Static APK permission risk scoring
 * - Modular backup bundle SHA-256 tamper detection & auto-backup schedule
 * - Accessibility color correction matrices (Daltonizer)
 * - Peripheral input classification (Keyboard, Mouse, Gamepad, Stylus)
 * - Regional internationalization (Indian Lakh/Crore numbers, Currency, Dates)
 * - Signed OTA file SHA-256 digest verification
 * - Hardware CPU sysfs & Sensor classification
 */
class BharatV3SystemEngineeringTests {

    @Test
    fun telephony_emergencyComplianceAndNetworkGenerations() {
        assertTrue(BharatTelephonyEngine.isEmergencyNumber("112"))
        assertTrue(BharatTelephonyEngine.isEmergencyNumber(" 100 "))
        assertTrue(BharatTelephonyEngine.isEmergencyNumber("911"))
        assertFalse(BharatTelephonyEngine.isEmergencyNumber("+91 98300 12345"))

        assertEquals("5G NR", BharatTelephonyEngine.classifyNetworkGeneration(TelephonyManager.NETWORK_TYPE_NR))
        assertEquals("4G LTE", BharatTelephonyEngine.classifyNetworkGeneration(TelephonyManager.NETWORK_TYPE_LTE))
        assertEquals("VoWiFi (IWLAN)", BharatTelephonyEngine.classifyNetworkGeneration(TelephonyManager.NETWORK_TYPE_IWLAN))
        assertEquals("3G", BharatTelephonyEngine.classifyNetworkGeneration(TelephonyManager.NETWORK_TYPE_HSPA))
        assertEquals("2G", BharatTelephonyEngine.classifyNetworkGeneration(TelephonyManager.NETWORK_TYPE_EDGE))
    }

    @Test
    fun network_formatBytesReadableFormatsAllOrdersCorrectly() {
        assertEquals("512 B", BharatNetworkEngine.formatBytesReadable(512L))
        assertEquals("2.0 KB", BharatNetworkEngine.formatBytesReadable(2048L))
        assertEquals("1.0 MB", BharatNetworkEngine.formatBytesReadable(1024L * 1024L))
        assertEquals("1.50 GB", BharatNetworkEngine.formatBytesReadable((1.5 * 1024L * 1024L * 1024L).toLong()))
    }

    @Test
    fun power_assessThermalRiskDetectsNominalWarmAndCriticalStates() {
        val nominal = BharatPowerEngine.assessThermalRisk(34.0f, isCharging = true)
        assertFalse(nominal.isOverheating)
        assertEquals("balanced", nominal.recommendedProfile)

        val warm = BharatPowerEngine.assessThermalRisk(43.2f, isCharging = true)
        assertTrue(warm.isOverheating)
        assertEquals("powersave", warm.recommendedProfile)

        val critical = BharatPowerEngine.assessThermalRisk(47.0f, isCharging = false)
        assertTrue(critical.isOverheating)
        assertEquals("emergency_thermal", critical.recommendedProfile)
    }

    @Test
    fun security_evaluatePermissionRiskScoreIdentifiesSensitiveFlags() {
        val (noneHigh, noneScore) = BharatSecurityEngine.evaluatePermissionRiskScore(listOf(android.Manifest.permission.INTERNET))
        assertTrue(noneHigh.isEmpty())
        assertEquals(0, noneScore)

        val (high, score) = BharatSecurityEngine.evaluatePermissionRiskScore(
            listOf(
                android.Manifest.permission.READ_SMS,
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.REQUEST_INSTALL_PACKAGES
            )
        )
        assertEquals(3, high.size)
        assertTrue(score >= 42)
    }

    @Test
    fun backup_modularBundleIntegrityAndScheduleChecksDetectTampering() {
        val bundle = BharatBackupEngine.buildModularBundleJson(
            prefs = null,
            config = LauncherConfig(gridColumns = 5),
            categories = setOf(BackupCategory.THEME_WALLPAPER, BackupCategory.HOME_LAYOUT)
        )
        assertTrue(BharatBackupEngine.verifyBundleIntegrity(bundle))

        // Mutate gridCols -> integrity check MUST fail
        val tampered = bundle.replace("\"gridCols\": 5", "\"gridCols\": 9")
        assertFalse(BharatBackupEngine.verifyBundleIntegrity(tampered))

        val dueSchedule = BackupScheduleConfig(autoBackupEnabled = true, intervalHours = 24, lastBackupMs = 0L)
        assertTrue(dueSchedule.isBackupDue(nowMs = 48L * 3600_000L))

        val recentSchedule = BackupScheduleConfig(autoBackupEnabled = true, intervalHours = 24, lastBackupMs = 1000L)
        assertFalse(recentSchedule.isBackupDue(nowMs = 2000L))
    }

    @Test
    fun accessibility_daltonizerMatricesExistForAllCorrectionModes() {
        assertNull(BharatAccessibilityEngine.colorMatrixForMode(BharatColorCorrectionMode.NONE))
        for (mode in BharatColorCorrectionMode.entries.filter { it != BharatColorCorrectionMode.NONE }) {
            val matrix = BharatAccessibilityEngine.colorMatrixForMode(mode)
            assertNotNull("Expected color matrix for $mode", matrix)
        }
    }

    @Test
    fun connectivity_classifyInputSourcesDetectsPeripherals() {
        val kbMouse = BharatDeviceConnectivityEngine.classifyInputSources(
            InputDevice.SOURCE_KEYBOARD or InputDevice.SOURCE_MOUSE
        )
        assertTrue("Keyboard" in kbMouse)
        assertTrue("Mouse" in kbMouse)

        val pad = BharatDeviceConnectivityEngine.classifyInputSources(InputDevice.SOURCE_GAMEPAD)
        assertTrue("Game Controller" in pad)

        val stylus = BharatDeviceConnectivityEngine.classifyInputSources(InputDevice.SOURCE_STYLUS)
        assertTrue("Stylus" in stylus)
    }

    @Test
    fun i18n_regionalFormattingHandlesIndianNumberingAndAllSupportedLanguages() {
        assertEquals("12,34,567", BharatI18nEngine.formatRegionalNumber(1234567L, "en"))
        val currency = BharatI18nEngine.formatRegionalCurrency(1857.5, "en")
        assertTrue(currency.contains("1,857"))

        for (lang in Strings.SUPPORTED_LANGUAGES) {
            val dateStr = BharatI18nEngine.formatRegionalDate(1735560000000L, lang.code)
            assertTrue("Date string blank for ${lang.code}", dateStr.isNotBlank())
        }
    }

    @Test
    fun ota_sha256VerificationAndManifestShaParsingWorkAccurately() {
        val tmp = File.createTempFile("bharat_ota_test", ".bin")
        try {
            val payload = "BharatOS-V3.2-OTA-Payload-Check".toByteArray()
            tmp.writeBytes(payload)
            val expectedSha = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }

            assertTrue(OtaUpdateManager.verifyFileSha256(tmp, expectedSha))
            assertFalse(OtaUpdateManager.verifyFileSha256(tmp, "0".repeat(64)))

            val json = """
                {
                  "versionCode": 30,
                  "versionName": "3.2.5",
                  "apkUrl": "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/releases/test.apk",
                  "sha256": "$expectedSha"
                }
            """.trimIndent()
            val parsed = OtaUpdateManager.parseManifestJson(json, currentCode = 23).getOrThrow()
            assertTrue(parsed.isUpdateAvailable)
            assertEquals(expectedSha, parsed.sha256)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun hardware_cpuSysfsReaderAndSensorClassifierBehaveDeterministically() {
        val tmpRoot = java.nio.file.Files.createTempDirectory("bharat_sysfs_test").toFile()
        try {
            val cpu0 = File(tmpRoot, "devices/system/cpu/cpu0/cpufreq").apply { mkdirs() }
            File(cpu0, "scaling_cur_freq").writeText("1804800\n")
            File(cpu0, "cpuinfo_max_freq").writeText("2400000\n")
            File(cpu0, "scaling_governor").writeText("schedutil\n")

            val cores = BharatHardwareManager.readCpuCores(tmpRoot.absolutePath)
            assertTrue(cores.isNotEmpty())
            assertEquals(1804800L, cores[0].curFreqKhz)
            assertEquals("schedutil", cores[0].governor)

            assertEquals("Accelerometer", BharatHardwareManager.classifySensorType(Sensor.TYPE_ACCELEROMETER))
            assertEquals("Gyroscope", BharatHardwareManager.classifySensorType(Sensor.TYPE_GYROSCOPE))
            assertEquals("Proximity", BharatHardwareManager.classifySensorType(Sensor.TYPE_PROXIMITY))
            assertEquals("Compass (Magnetometer)", BharatHardwareManager.classifySensorType(Sensor.TYPE_MAGNETIC_FIELD))
            assertEquals("Light Sensor", BharatHardwareManager.classifySensorType(Sensor.TYPE_LIGHT))
        } finally {
            tmpRoot.deleteRecursively()
        }
    }
}
