# 01. BHARAT OS — Universal OS Architecture Document

## 1. Purpose & Multi-Device Separation Principle
BHARAT OS separates **Common Operating System Components** (shared across all supported devices) from **Device-Specific Integration Components** (`device/<oem>/<codename>/` + vendor HAL blobs + kernel configs). No device-specific hardcoding or proprietary blob assumptions are permitted inside common core packages.

---

## 2. Ten-Layer Universal Architecture

| Layer # | Layer Name | Common vs Device-Specific | Repository Modules / Implementation |
|---|---|---|---|
| **1** | **BHARAT OS Core** | Common | `core.designsystem`, `core.governance`, `core.multidevice`, `core.sensors`, `core.security` |
| **2** | **Android Framework Integration** | Common + RRO Overlays | `aosp-rom/device/bharat/common/overlay/`, `AndroidManifest.xml`, `DeviceSystemHelper` |
| **3** | **BHARAT System Services** | Common (Privilege-Bounded) | `system.services.BharatSystemServices` (14 services), `BharatTelephonyEngine`, `BharatNetworkEngine`, `BharatPowerEngine`, `BharatDocumentPrintEngine`, `BharatPrivacySafetyEngine` |
| **4** | **Hardware Abstraction Layer (HAL)** | Common Contracts (`libbharat_hw`) | `aosp-rom/hardware/bharat/libbharat_hw/bharat_hw_hal.h`, `BharatHardwareManager` |
| **5** | **Vendor Integration Layer** | **Device-Specific** | OEM proprietary Camera/Modem/RIL/Audio/UDFPS HAL blobs (not bundled in common repo) |
| **6** | **Kernel & Device Configuration Layer** | **Device-Specific** + GKI | Android Common Kernel (GKI >= 5.15) or device GPL kernel defconfig & DTBO |
| **7** | **Device-Specific Configuration** | **Device-Specific** | Built per SKU from `aosp-rom/device/bharat/template_arm64/` (`BoardConfigTemplate.mk`, `device_template.mk`) |
| **8** | **Application & UI Layer** | Common (Adaptive UI) | BHARAT Launcher + 24 First-Party Apps (`ui.apps.*`) using [`BharatMultiDeviceEngine.inspectRunningAndroidDevice`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt) to gracefully disable unsupported hardware controls |
| **9** | **Security & Permission Layer** | Common + Hardware Keystore/AVB | `BharatSecurityEngine`, `BharatEncryptedVault`, `SELinux Enforcing`, `AVB 2.0` (`vbmeta`) |
| **10** | **Update & Recovery Layer** | Common + Per-Device Gating | [`OtaUpdateManager`](../../app/src/main/java/com/bharatos/launcher/system/OtaUpdateManager.kt), [`bharat_recovery_engine.cpp`](../../aosp-rom/bootable/recovery/bharat_recovery_engine.cpp), [`bharat_boot_watchdog.cpp`](../../aosp-rom/system/bharatos_bootd/bharat_boot_watchdog.cpp), Cloud `/v1/ota/manifest` |

---

## 3. Audit of Duplicates & Conflicting Requirements (Modules 1–130 vs Multi-Device Prompt)
Resolved directly in [`BharatMultiDeviceEngine.CONFLICT_RESOLUTION_LEDGER`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt):
1. **Single-Device Assumptions Removed:** Previous drafts coupled `CPH2739` specifics into common platform discussions. Common Kotlin/C++ engines now detect SoC/ABI/features dynamically at runtime.
2. **Launcher APK vs Privileged AOSP Split:** Normal user-space Launcher/Apps (`com.bharatos.launcher`, Build 25) work immediately on Android 8–15 (`CPH2739` + other OEMs); privileged `boot.img`/`system.img` features live strictly in `aosp-rom/` and fail closed on unprivileged builds.
3. **120Hz Non-Falsehood:** Refresh-rate selection queries actual `Display.Mode[]` supported rates and never advertises 120Hz on 60Hz panels.
4. **Stage-4 Second Device Clarity:** Because `CPH2739` lacks public kernel source/official bootloader unlock, an unlocked **GKI-era Google Pixel (or documented open-bootloader Treble device)** is defined as Stage-4 bring-up target instead of forcing unsafe unofficial unlocks.
