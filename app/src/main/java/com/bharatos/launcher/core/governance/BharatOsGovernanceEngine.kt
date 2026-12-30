package com.bharatos.launcher.core.governance

import com.bharatos.launcher.data.LauncherConfig

/**
 * PART 5: Development Status Tracker (Canonical 9 States)
 */
enum class ModuleDevStatus(val label: String) {
    NOT_STARTED("NOT STARTED"),
    IN_PROGRESS("IN PROGRESS"),
    CODE_WRITTEN("CODE WRITTEN"),
    BUILD_SUCCESSFUL("BUILD SUCCESSFUL"),
    TESTING("TESTING"),
    TEST_PASSED("TEST PASSED"),
    COMPLETED("COMPLETED"),
    BLOCKED("BLOCKED"),
    NOT_SUPPORTED("NOT SUPPORTED")
}

data class OsModuleStatusEntry(
    val idRange: IntRange,
    val title: String,
    val privilegeTier: String,
    val status: ModuleDevStatus,
    val verificationNote: String
)

data class DeviceCompatRecord(
    val model: String,
    val marketingName: String,
    val verifiedSoc: String,
    val verifiedCpuAbi: String,
    val verifiedDisplay: String,
    val verifiedRamStorage: String,
    val verifiedBattery: String,
    val verifiedBaseOs: String,
    val bootloaderUnlockStatus: String,
    val kernelSourceStatus: String,
    val deviceTreeAndVendorBlobs: String,
    val customRecoveryStatus: String
)

data class SupplyChainSbomEntry(
    val component: String,
    val groupArtifact: String,
    val version: String,
    val licenseSpdx: String
)

data class PrivacyComplianceSummary(
    val frameworkName: String,
    val zeroSilentTelemetry: Boolean,
    val onDeviceEncryption: String,
    val explicitConsentRequiredFor: List<String>
)

/**
 * BHARAT OS Unified Engineering Governance Engine
 * Covers Modules 63 (SBOM), 64 (Legal/DPDP), 67 (Version), 71-72 (PRD/Arch),
 * 80 & 122 (Config Validation), 91 (Device Compatibility DB), 95 (Open-Source Licenses),
 * 100 & 130 (Product Readiness & Lifecycle Governance).
 */
object BharatOsGovernanceEngine {

    val TARGET_CPH2739 = DeviceCompatRecord(
        model = "CPH2739",
        marketingName = "OPPO Reno14 Pro 5G",
        verifiedSoc = "MediaTek Dimensity 8450 (Verified via OPPO Official Spec)",
        verifiedCpuAbi = "ARM64-v8a / aarch64 (Dual Nano-SIM, 5G + 4G LTE)",
        verifiedDisplay = "6.83\" AMOLED, 1272x2800 px, 120Hz, 3840Hz PWM, HDR10+",
        verifiedRamStorage = "12 GB RAM + 256 GB / 512 GB UFS 3.1 (LPDDR revision UNVERIFIED)",
        verifiedBattery = "6200 mAh / 24.31 Wh typical (80W SUPERVOOC wired)",
        verifiedBaseOs = "ColorOS 15.0 (Android 15 base)",
        bootloaderUnlockStatus = "UNVERIFIED / BLOCKED (Retail OPPO MTK fastboot unlock restricted; requires OEM unlock check)",
        kernelSourceStatus = "UNVERIFIED (No public official CPH2739 GitHub kernel repo verified)",
        deviceTreeAndVendorBlobs = "UNVERIFIED (Proprietary Dimensity 8450 Camera/Modem/Fingerprint vendor HAL blobs unavailable)",
        customRecoveryStatus = "UNVERIFIED (No verified TWRP/OrangeFox or AOSP boot flash path for CPH2739)"
    )

    val SBOM_ENTRIES = listOf(
        SupplyChainSbomEntry("Kotlin Standard Library", "org.jetbrains.kotlin:kotlin-stdlib", "1.9.24", "Apache-2.0"),
        SupplyChainSbomEntry("AndroidX Core KTX", "androidx.core:core-ktx", "1.13.1", "Apache-2.0"),
        SupplyChainSbomEntry("AndroidX Lifecycle ViewModel", "androidx.lifecycle:lifecycle-viewmodel-ktx", "2.8.2", "Apache-2.0"),
        SupplyChainSbomEntry("Jetpack Compose BOM", "androidx.compose:compose-bom", "2024.06.00", "Apache-2.0"),
        SupplyChainSbomEntry("Material 3 Components", "androidx.compose.material3:material3", "BOM-managed", "Apache-2.0"),
        SupplyChainSbomEntry("Kotlinx Coroutines Android", "org.jetbrains.kotlinx:kotlinx-coroutines-android", "1.8.1", "Apache-2.0"),
        SupplyChainSbomEntry("JSON Reference Parser", "org.json:json", "20231013", "JSON License"),
        SupplyChainSbomEntry("JUnit 4 Test Runner", "junit:junit", "4.13.2", "EPL-1.0"),
        SupplyChainSbomEntry("AOSP Base Device Definitions", "aosp-rom/device/bharat/common", "Apache/GPL Kernel Headers", "Apache-2.0")
    )

    fun dpdpPrivacySummary() = PrivacyComplianceSummary(
        frameworkName = "Digital Personal Data Protection (DPDP Act, India) & On-Device Privacy-First Principle",
        zeroSilentTelemetry = true,
        onDeviceEncryption = "AndroidKeyStore AES-256-GCM Password Vault & AES-GCM Encrypted Backup Bundles",
        explicitConsentRequiredFor = listOf(
            "MediaProjection Screen Recording system dialog",
            "Runtime permissions (Phone/SIM, Contacts, Call Log, Camera, Mic, Fine Location)",
            "Special system grants (Notification Listener, Usage Access, WRITE_SETTINGS, Unknown Sources)",
            "Optional Emergency Medical ICE Card & self-hosted Cloud Server sync URL"
        )
    )

    /**
     * Validates and safely repairs LauncherConfig bounds (Modules 80 & 122 Configuration Integrity).
     */
    fun validateAndRepairConfig(cfg: LauncherConfig): Pair<LauncherConfig, List<String>> {
        val repairs = mutableListOf<String>()
        var fixed = cfg

        if (fixed.gridColumns !in 4..6) {
            repairs += "gridColumns ${fixed.gridColumns} -> clamped to 4..6"
            fixed = fixed.copy(gridColumns = fixed.gridColumns.coerceIn(4, 6))
        }
        if (fixed.appIconSizeDp !in 38..72) {
            repairs += "appIconSizeDp ${fixed.appIconSizeDp} -> clamped to 38..72"
            fixed = fixed.copy(appIconSizeDp = fixed.appIconSizeDp.coerceIn(38, 72))
        }
        if (fixed.fontSizeScale !in 0.85f..1.25f) {
            repairs += "fontSizeScale ${fixed.fontSizeScale} -> clamped to 0.85..1.25"
            fixed = fixed.copy(fontSizeScale = fixed.fontSizeScale.coerceIn(0.85f, 1.25f))
        }
        if (fixed.glassOpacity !in 0.14f..0.85f) {
            repairs += "glassOpacity ${fixed.glassOpacity} -> clamped to 0.14..0.85"
            fixed = fixed.copy(glassOpacity = fixed.glassOpacity.coerceIn(0.14f, 0.85f))
        }
        if (fixed.iconCornerRadiusDp !in 4..28) {
            repairs += "iconCornerRadiusDp ${fixed.iconCornerRadiusDp} -> clamped to 4..28"
            fixed = fixed.copy(iconCornerRadiusDp = fixed.iconCornerRadiusDp.coerceIn(4, 28))
        }
        if (fixed.appLockPin.length != 4 || !fixed.appLockPin.all { it.isDigit() }) {
            repairs += "invalid appLockPin reset to 1234"
            fixed = fixed.copy(appLockPin = "1234")
        }
        return fixed to repairs
    }

    /**
     * Unified 1..130 Honest Status Catalog mapping all phases and engineering modules.
     */
    fun unifiedModuleStatusCatalog(): List<OsModuleStatusEntry> = listOf(
        OsModuleStatusEntry(1..10, "Launcher, Home Screen, Folders, Widgets & Control Center", "Android Public API + Special Settings", ModuleDevStatus.TEST_PASSED, "MainActivity + IosControlCenter + BharatDesignSystem verified"),
        OsModuleStatusEntry(11..20, "System UI Overlays (Lock, Volume, Notifications, Settings)", "Public + Special Access", ModuleDevStatus.BUILD_SUCCESSFUL, "25 Settings categories + Notification History + Glass Volume Panel"),
        OsModuleStatusEntry(21..40, "24 First-Party Apps & Layer-5 System Services (14 Services)", "Mixed Standard / Privileged Boundaries", ModuleDevStatus.TEST_PASSED, "BharatPhone/Messages/Camera/Files/Store/Vault/AI tested"),
        OsModuleStatusEntry(41..48, "Camera2, AudioFX DSP, Gaming HUD, Display, Notifs, Files, OTA", "Public + WRITE_SETTINGS + Camera2 HAL", ModuleDevStatus.TEST_PASSED, "Camera2 PRO EV, Equalizer/BassBoost, DisplayListener, SHA-256 OTA tested"),
        OsModuleStatusEntry(49..56, "On-Device AI, Speech, Biometrics, Wellbeing, Privacy, Emergency ICE, Indian i18n, Connectivity", "Public + READ_PHONE_STATE + Biometric", ModuleDevStatus.TEST_PASSED, "Indian Lakh/Crore numbers, ICE Medical Card, SIM/eSIM/5G tested"),
        OsModuleStatusEntry(57..66, "App Lifecycle, Resource Analytics, Themes, Peripherals, SBOM, DPDP Privacy, Testing", "Public + PackageManager", ModuleDevStatus.TEST_PASSED, "APK SHA-256 verification, SBOM ledger, 29+ unit tests + C++ CTest"),
        OsModuleStatusEntry(67..72, "Release Versioning, Cloud Security, Localization QA, PRD/Architecture", "Public + Cloud REST", ModuleDevStatus.TEST_PASSED, "Python+SQLite Cloud Server E2E verified"),
        OsModuleStatusEntry(73..80, "Graphics/RenderEngine, Windowing, Thermal, Clock, Sensor Fusion, Print, Search, Config", "Public + AOSP RenderEngine RRO", ModuleDevStatus.TEST_PASSED, "Sensor Fusion, Android PrintManager, Config Schema validator verified"),
        OsModuleStatusEntry(81..90, "Network Security, Multi-User, Accessibility, Battery Health, Location, Quota, Setup, DeviceAdmin", "Mixed Runtime/Special Access", ModuleDevStatus.BUILD_SUCCESSFUL, "Daltonizer matrices, calibrated Haptics, Setup Wizard, Crash/ANR logs"),
        OsModuleStatusEntry(91..100, "Compat DB (CPH2739), Migration, Error Handling, Licensing & Release Docs", "Documentation + Audit", ModuleDevStatus.TEST_PASSED, "CPH2739 specs verified; bootloader/blobs flagged UNVERIFIED"),
        OsModuleStatusEntry(101..120, "Boot Watchdog, Sandbox Audit, Privacy, Intelligence, Offline Search, Backup Integrity", "AOSP C++ Daemon + Android User-Space", ModuleDevStatus.TEST_PASSED, "bharatos_bootd + BharatBackupEngine SHA-256 AES-GCM tested"),
        OsModuleStatusEntry(121..126, "Resource Isolation, Config Schema, Security Posture, Network Diagnostics & CI", "User-space + AOSP SELinux", ModuleDevStatus.TEST_PASSED, "Cross-stack CI verification on Kotlin + C++17 + Python SQLite"),
        OsModuleStatusEntry(127..130, "Target Device (CPH2739) AOSP ROM Compile, Kernel Source, Vendor Blobs & Fastboot Flash", "OEM Privileged / Linux PC + Bootloader Unlock Required", ModuleDevStatus.BLOCKED, "No PC + CPH2739 kernel/vendor blobs UNVERIFIED & bootloader locked")
    )

    fun totalCoveredRangeCheck(): Boolean {
        val covered = BooleanArray(131)
        for (entry in unifiedModuleStatusCatalog()) {
            for (m in entry.idRange) {
                if (m in 1..130) covered[m] = true
            }
        }
        return (1..130).all { covered[it] }
    }
}
