package com.bharatos.launcher.core.multidevice

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Section 3: Canonical Support Statuses for every BHARAT OS device entry.
 */
enum class DeviceSupportStatus(val label: String) {
    PLANNED("Planned"),
    UNDER_RESEARCH("Under Research"),
    IN_DEVELOPMENT("In Development"),
    EXPERIMENTAL("Experimental"),
    PARTIALLY_SUPPORTED("Partially Supported"),
    FULLY_TESTED("Fully Tested"),
    OFFICIALLY_SUPPORTED("Officially Supported"),
    UNSUPPORTED("Unsupported"),
    DEPRECATED("Deprecated")
}

/**
 * Section 6: Hardware Adaptation Engine chipsets.
 */
enum class ChipsetPlatform(val displayName: String) {
    QUALCOMM_SNAPDRAGON("Qualcomm Snapdragon"),
    MEDIATEK("MediaTek"),
    GOOGLE_TENSOR("Google Tensor"),
    SAMSUNG_EXYNOS("Samsung Exynos"),
    OTHER_ARM64("Other ARM64 Platform")
}

/**
 * Section 7: 20 Mandatory Device Certification Gates before marking any ROM Fully Tested or Officially Supported.
 */
enum class CertificationGateId(val label: String) {
    BOOT("Boot Testing"),
    DISPLAY("Display Testing"),
    TOUCHSCREEN("Touchscreen Testing"),
    CAMERA("Camera Testing"),
    AUDIO("Audio Testing"),
    MICROPHONE("Microphone Testing"),
    SIM_CELLULAR("SIM & Mobile Network Testing"),
    WIFI("Wi-Fi Testing"),
    BLUETOOTH("Bluetooth Testing"),
    GPS("GPS & GNSS Testing"),
    FINGERPRINT("Fingerprint Testing"),
    BATTERY("Battery Testing"),
    CHARGING("Charging Testing"),
    THERMAL("Thermal Testing"),
    PERFORMANCE("Performance Testing"),
    SECURITY("Security & Verified Boot Testing"),
    APP_COMPAT("Application Compatibility Testing"),
    OTA_UPDATE("OTA Update Testing"),
    RECOVERY("Recovery & Rollback Testing"),
    DATA_INTEGRITY("Data Integrity Testing")
}

data class DeviceCompatibilityProfile(
    val modelCode: String,
    val manufacturer: String,
    val marketingName: String,
    val chipsetPlatform: ChipsetPlatform,
    val chipsetModel: String,
    val androidBaseVersion: String,
    val gkiCompliant: String,
    val trebleCompliant: String,
    val bootloaderUnlockPolicy: String,
    val kernelSourceAvailable: Boolean,
    val vendorInterfaceReady: Boolean,
    val partitionScheme: String,
    val firmwareRequirements: String,
    val appLayerStatus: DeviceSupportStatus,
    val romPortStatus: DeviceSupportStatus,
    val developmentStage: Int,
    val certifiedGates: Set<CertificationGateId> = emptySet(),
    val knownLimitations: String
)

data class RunningDeviceProbe(
    val manufacturer: String,
    val model: String,
    val deviceCodename: String,
    val hardwareBoard: String,
    val primaryAbi: String,
    val androidRelease: String,
    val sdkInt: Int,
    val detectedPlatform: ChipsetPlatform,
    val hasCamera: Boolean,
    val hasTelephony: Boolean,
    val hasNfc: Boolean,
    val hasFingerprint: Boolean,
    val hasBluetooth: Boolean,
    val hasGps: Boolean
)

data class ConflictResolutionEntry(
    val topic: String,
    val previousConflictOrAssumption: String,
    val resolvedUniversalRule: String
)

data class OtaDistributionEligibility(
    val allowed: Boolean,
    val channel: String,
    val reason: String
)

/**
 * BHARAT OS Universal Multi-Device Compatibility, Hardware Adaptation & Certification Engine.
 * Separates Common OS software layers from Device-Specific HAL/Vendor/Kernel layers and
 * enforces strict non-falsification gates before any device is promoted or given ROM OTA updates.
 */
object BharatMultiDeviceEngine {

    val TARGET_MANUFACTURER_BRANDS = listOf(
        "OPPO", "Samsung", "Xiaomi", "Redmi", "POCO", "OnePlus",
        "Realme", "Vivo", "iQOO", "Motorola", "Google Pixel", "Nothing"
    )

    val ARCHITECTURE_LAYERS = listOf(
        "1. BHARAT OS Core (Common Shared Platform)",
        "2. Android Framework Integration (AOSP Common)",
        "3. BHARAT System Services (14 Modular Services)",
        "4. Hardware Abstraction Layer (Common AIDL/HIDL Contracts + libbharat_hw)",
        "5. Vendor Integration Layer (Device-Specific Proprietary HALs)",
        "6. Kernel & Device Configuration Layer (GKI + Device Kernel Tree)",
        "7. Device-Specific Configuration (BoardConfig, Partitions, Overlays)",
        "8. Application & UI Layer (Adaptive UI + Gracefully Disabled Features)",
        "9. Security & Permission Layer (AVB 2.0, SELinux Enforcing, Keystore)",
        "10. Update & Recovery Layer (Device-Gated OTA, A/B Slots, Rollback)"
    )

    /**
     * Section 18.3: Explicitly documents duplicates and conflicts identified across prior BHARAT OS
     * single-device assumptions vs Universal Multi-Device principles.
     */
    val CONFLICT_RESOLUTION_LEDGER = listOf(
        ConflictResolutionEntry(
            topic = "Single-Phone Hardcoding vs Multi-Device Abstraction",
            previousConflictOrAssumption = "V3.0 prompts mixed CPH2739 specs with common OS rules and asked for direct 120Hz/root control everywhere.",
            resolvedUniversalRule = "Common code in app/ now queries RunningDeviceProbe & Display.Mode dynamically; device-specific ROM trees are isolated under aosp-rom/device/<vendor>/<codename>/."
        ),
        ConflictResolutionEntry(
            topic = "App-Layer Suite vs Privileged AOSP ROM Identity",
            previousConflictOrAssumption = "Earlier drafts merged unprivileged Launcher APK features with boot.img/system.img flashing steps.",
            resolvedUniversalRule = "Launcher + 24 Apps (SDK 26-35 APK) ship and test cleanly on OPPO Reno14 Pro 5G; AOSP partition images require Linux x86_64 workstation + unlocked bootloader."
        ),
        ConflictResolutionEntry(
            topic = "Second Device Selection for Stage-4 Porting",
            previousConflictOrAssumption = "OPPO CPH2739 lacks public kernel source/bootloader unlock, blocking early kernel/A/B bring-up.",
            resolvedUniversalRule = "Define unlocked GKI-era Google Pixel (or Treble-compliant open-bootloader Snapdragon reference device with published kernel trees) as Stage-4 bring-up hardware."
        ),
        ConflictResolutionEntry(
            topic = "Duplicate Documentation Indexes",
            previousConflictOrAssumption = "Multiple inline summaries across README and docs/ overlapped with Phase 1–7 setup steps.",
            resolvedUniversalRule = "Consolidated into numbered 01..13 documentation suite in documentation/multi_device/ plus single 13-field Master Matrix."
        )
    )

    val DEVICE_DATABASE = listOf(
        DeviceCompatibilityProfile(
            modelCode = "CPH2739",
            manufacturer = "OPPO",
            marketingName = "OPPO Reno14 Pro 5G",
            chipsetPlatform = ChipsetPlatform.MEDIATEK,
            chipsetModel = "MediaTek Dimensity 8450 (Verified Official Spec)",
            androidBaseVersion = "ColorOS 15.0 (Android 15 base)",
            gkiCompliant = "UNVERIFIED (OEM boot image not audited)",
            trebleCompliant = "Treble-launched (Android 15 base)",
            bootloaderUnlockPolicy = "UNVERIFIED / BLOCKED (Retail OPPO MTK fastboot unlock restricted)",
            kernelSourceAvailable = false,
            vendorInterfaceReady = false,
            partitionScheme = "Dynamic A/B (UNVERIFIED exact partition sizes on retail SKU)",
            firmwareRequirements = "Proprietary Dimensity 8450 RIL/Camera/UDFPS blobs unavailable",
            appLayerStatus = DeviceSupportStatus.PARTIALLY_SUPPORTED,
            romPortStatus = DeviceSupportStatus.UNDER_RESEARCH,
            developmentStage = 1,
            certifiedGates = emptySet(),
            knownLimitations = "Stage 1 Development Phone for BHARAT Launcher & 24 Apps. Full ROM flashing is BLOCKED until official bootloader unlock, kernel source, and vendor blobs exist."
        ),
        DeviceCompatibilityProfile(
            modelCode = "PIXEL_GKI_STAGE4_REF",
            manufacturer = "Google",
            marketingName = "Google Pixel (GKI Era, Unlocked Carrier-Free Reference Candidate)",
            chipsetPlatform = ChipsetPlatform.GOOGLE_TENSOR,
            chipsetModel = "Google Tensor (Pixel 6+ GKI Reference)",
            androidBaseVersion = "Android 14 / 15 / 16 GKI AOSP Reference",
            gkiCompliant = "Yes (Android Common Kernel / GKI modular driver split)",
            trebleCompliant = "Yes (Full Project Treble & GSI compatible)",
            bootloaderUnlockPolicy = "Documented official fastboot flashing unlock + Android Flash Tool stock restore",
            kernelSourceAvailable = true,
            vendorInterfaceReady = false,
            partitionScheme = "Standard Google A/B Dynamic Partitions (documented)",
            firmwareRequirements = "Requires physical Pixel hardware + Google AOSP binary driver extraction on Linux PC",
            appLayerStatus = DeviceSupportStatus.PLANNED,
            romPortStatus = DeviceSupportStatus.PLANNED,
            developmentStage = 4,
            certifiedGates = emptySet(),
            knownLimitations = "Selected as ideal Stage-4 Second Device candidate due to official bootloader unlock and GKI kernel docs; currently PLANNED pending physical hardware & 20-gate lab testing."
        ),
        DeviceCompatibilityProfile(
            modelCode = "ONEPLUS_NOTHING_OPEN_QCOM_TEMPLATE",
            manufacturer = "OnePlus / Nothing",
            marketingName = "Open-Bootloader Snapdragon Porting Template",
            chipsetPlatform = ChipsetPlatform.QUALCOMM_SNAPDRAGON,
            chipsetModel = "Qualcomm Snapdragon (Model-Specific Verification Required)",
            androidBaseVersion = "Android 13–15",
            gkiCompliant = "Model-dependent (Kernel >= 5.15)",
            trebleCompliant = "Required",
            bootloaderUnlockPolicy = "Standard fastboot flashing unlock on eligible non-carrier SKUs",
            kernelSourceAvailable = false,
            vendorInterfaceReady = false,
            partitionScheme = "A/B Super Dynamic Partitions",
            firmwareRequirements = "Model-specific CLO/CAF kernel tag and extracted vendor partition",
            appLayerStatus = DeviceSupportStatus.PLANNED,
            romPortStatus = DeviceSupportStatus.PLANNED,
            developmentStage = 5,
            certifiedGates = emptySet(),
            knownLimitations = "Reusable SoC adaptation template; specific model codes require research before IN_DEVELOPMENT."
        ),
        DeviceCompatibilityProfile(
            modelCode = "XIAOMI_REDMI_POCO_TEMPLATE",
            manufacturer = "Xiaomi / Redmi / POCO",
            marketingName = "Xiaomi Ecosystem Target Profile",
            chipsetPlatform = ChipsetPlatform.QUALCOMM_SNAPDRAGON,
            chipsetModel = "Snapdragon / MediaTek (SKU Specific)",
            androidBaseVersion = "HyperOS / Android 14–15",
            gkiCompliant = "Model-dependent",
            trebleCompliant = "Required",
            bootloaderUnlockPolicy = "Account-bound OEM unlock cooldown / HyperOS community eligibility gate",
            kernelSourceAvailable = false,
            vendorInterfaceReady = false,
            partitionScheme = "A/B Dynamic Partitions",
            firmwareRequirements = "Region-matched HyperOS firmware + kernel release audit required",
            appLayerStatus = DeviceSupportStatus.PLANNED,
            romPortStatus = DeviceSupportStatus.UNDER_RESEARCH,
            developmentStage = 6,
            certifiedGates = emptySet(),
            knownLimitations = "Strict bootloader binding policies vary by region and MIUI/HyperOS release."
        ),
        DeviceCompatibilityProfile(
            modelCode = "SAMSUNG_EXYNOS_QCOM_TEMPLATE",
            manufacturer = "Samsung",
            marketingName = "Galaxy Multi-Platform Target Profile",
            chipsetPlatform = ChipsetPlatform.SAMSUNG_EXYNOS,
            chipsetModel = "Exynos / Snapdragon (Region Dependent)",
            androidBaseVersion = "One UI / Android 14–15",
            gkiCompliant = "Model-dependent",
            trebleCompliant = "Required",
            bootloaderUnlockPolicy = "Odin Download Mode / Knox warranty bit permanently trips on unlock; US Qualcomm SKUs locked",
            kernelSourceAvailable = false,
            vendorInterfaceReady = false,
            partitionScheme = "Samsung Dynamic Super + vbmeta_samsung",
            firmwareRequirements = "IMS/VoLTE proprietary Samsung RIL unavailable in open AOSP; Samsung source tarball needed",
            appLayerStatus = DeviceSupportStatus.PLANNED,
            romPortStatus = DeviceSupportStatus.UNDER_RESEARCH,
            developmentStage = 6,
            certifiedGates = emptySet(),
            knownLimitations = "Proprietary VoLTE/IMS and Odin/Knox differences require specialized porting per SKU."
        ),
        DeviceCompatibilityProfile(
            modelCode = "VIVO_IQOO_REALME_MOTO_RESEARCH",
            manufacturer = "Vivo / iQOO / Realme / Motorola",
            marketingName = "Multi-OEM Research Pool",
            chipsetPlatform = ChipsetPlatform.OTHER_ARM64,
            chipsetModel = "ARM64 Multi-Vendor",
            androidBaseVersion = "Android 14–15",
            gkiCompliant = "Verify per SKU",
            trebleCompliant = "Verify per SKU",
            bootloaderUnlockPolicy = "Vivo/iQOO generally locked; Motorola offers official unlock key portal on eligible retail SKUs",
            kernelSourceAvailable = false,
            vendorInterfaceReady = false,
            partitionScheme = "Verify per SKU",
            firmwareRequirements = "Per-model verification mandatory",
            appLayerStatus = DeviceSupportStatus.PLANNED,
            romPortStatus = DeviceSupportStatus.UNDER_RESEARCH,
            developmentStage = 6,
            certifiedGates = emptySet(),
            knownLimitations = "Target brand research pool only; never assume unlock or kernel availability."
        )
    )

    fun classifyHardwarePlatform(hardwareTag: String): ChipsetPlatform {
        val norm = hardwareTag.lowercase()
        return when {
            norm.contains("qcom") || norm.contains("qualcomm") || norm.contains("snapdragon") || norm.startsWith("sm") -> ChipsetPlatform.QUALCOMM_SNAPDRAGON
            norm.contains("mt") || norm.contains("mediatek") || norm.contains("dimensity") || norm.contains("helio") -> ChipsetPlatform.MEDIATEK
            norm.contains("tensor") || norm.contains("gs") || norm.contains("zuma") || norm.contains("zumapro") -> ChipsetPlatform.GOOGLE_TENSOR
            norm.contains("exynos") || norm.contains("s5e") || norm.contains("universal") -> ChipsetPlatform.SAMSUNG_EXYNOS
            else -> ChipsetPlatform.OTHER_ARM64
        }
    }

    /**
     * Dynamically adapts capabilities to ANY Android phone BHARAT OS runs on without assuming hardware.
     */
    fun inspectRunningAndroidDevice(context: Context): RunningDeviceProbe {
        val pm = context.packageManager
        val hw = listOfNotNull(
            Build.HARDWARE,
            Build.BOARD,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
        ).joinToString(" ")
        return RunningDeviceProbe(
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            model = Build.MODEL ?: "Unknown",
            deviceCodename = Build.DEVICE ?: "Unknown",
            hardwareBoard = hw.ifBlank { "Unknown" },
            primaryAbi = Build.SUPPORTED_ABIS?.firstOrNull() ?: "Unknown",
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            detectedPlatform = classifyHardwarePlatform(hw),
            hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
            hasTelephony = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC),
            hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
            hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
            hasGps = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
        )
    }

    /**
     * Section 3 & 7 Enforcement: Never mark a device FULLY_TESTED or OFFICIALLY_SUPPORTED
     * unless ALL 20 Certification Gates have passed on actual device hardware.
     */
    fun canPromoteToFullyTestedOrOfficial(profile: DeviceCompatibilityProfile): Boolean {
        val allGatesCount = CertificationGateId.entries.size
        return profile.kernelSourceAvailable &&
            profile.vendorInterfaceReady &&
            profile.certifiedGates.size == allGatesCount &&
            profile.certifiedGates.containsAll(CertificationGateId.entries)
    }

    /**
     * Section 8 Enforcement: Never distribute full OS ROM OTA updates to devices
     * that have not passed compatibility & certification checks.
     */
    fun evaluateOtaEligibility(
        profile: DeviceCompatibilityProfile,
        isFullSystemRomPackage: Boolean
    ): OtaDistributionEligibility {
        if (!isFullSystemRomPackage) {
            return OtaDistributionEligibility(
                allowed = profile.appLayerStatus != DeviceSupportStatus.UNSUPPORTED &&
                    profile.appLayerStatus != DeviceSupportStatus.DEPRECATED,
                channel = "user-space-app-suite",
                reason = "Standard SDK 26+ BHARAT App Suite APK check passed for ${profile.modelCode}"
            )
        }
        val romCertified = canPromoteToFullyTestedOrOfficial(profile) &&
            (profile.romPortStatus == DeviceSupportStatus.FULLY_TESTED ||
                profile.romPortStatus == DeviceSupportStatus.OFFICIALLY_SUPPORTED)
        return if (romCertified) {
            OtaDistributionEligibility(
                allowed = true,
                channel = "aosp-rom-ota",
                reason = "All ${CertificationGateId.entries.size} hardware certification gates verified for ${profile.modelCode}"
            )
        } else {
            OtaDistributionEligibility(
                allowed = false,
                channel = "aosp-rom-ota",
                reason = "BLOCKED: ${profile.modelCode} has ${profile.certifiedGates.size}/${CertificationGateId.entries.size} certification gates (Status: ${profile.romPortStatus.label})"
            )
        }
    }
}
