# BHARAT OS V3.0 — Compatibility, CTS/VTS & Regulatory Certification Guide

## 1. Android Compatibility Matrix (`minSdk 26` – `targetSdk 35`)
| Program / Area | Scope & Coverage | Responsible Module / Verification |
| :--- | :--- | :--- |
| **Android App Compatibility** | Standard SDK 26–35 Intent/ContentProvider/Activity contracts; APK v2/v3 signing check (`GET_SIGNING_CERTIFICATES`) | [`BharatSecurityEngine.kt`](../../app/src/main/java/com/bharatos/launcher/core/security/BharatSecurityEngine.kt), [`BharatStoreApp.kt`](../../app/src/main/java/com/bharatos/launcher/ui/apps/BharatStoreApp.kt) |
| **CTS (Compatibility Test Suite)** | Requires running official Android CTS tradefed harness on target AOSP image before retail distribution (`cts-tradefed run cts`) | [`BoardConfig.mk`](../../aosp-rom/device/bharat/common/BoardConfig.mk), [`bharatos_systemui.te`](../../aosp-rom/device/bharat/common/sepolicy/private/bharatos_systemui.te) |
| **VTS (Vendor Test Suite)** | Requires physical vendor HAL binaries (`libbharat_hw`, Camera/BT/RIL HALs) on GKI kernel device | [`bharat_hw_hal.cpp`](../../aosp-rom/hardware/bharat/libbharat_hw/bharat_hw_hal.cpp) + host CTest suite |
| **Camera Testing** | Camera2 lens characteristics, EV compensation range, Flash TorchCallback & stream resolution audit | [`BharatCameraApp.kt`](../../app/src/main/java/com/bharatos/launcher/ui/apps/BharatCameraApp.kt), [`BharatFlashlightManager.kt`](../../app/src/main/java/com/bharatos/launcher/core/hardware/BharatFlashlightManager.kt) |
| **Telephony / Network / BT** | Emergency dialer compliance (`112`/`100`/`911` via `ACTION_DIAL`), Carrier/eSIM probes, Private DNS & UsageStats | [`BharatTelephonyEngine.kt`](../../app/src/main/java/com/bharatos/launcher/system/telephony/BharatTelephonyEngine.kt), [`BharatNetworkEngine.kt`](../../app/src/main/java/com/bharatos/launcher/system/network/BharatNetworkEngine.kt) |
| **Battery & Thermal Testing** | Authentic `BatteryManager` + `PowerManager.currentThermalStatus`, overheating throttling, charging history ring | [`BharatPowerEngine.kt`](../../app/src/main/java/com/bharatos/launcher/system/power/BharatPowerEngine.kt) |
| **Security Auditing** | Hardware `AndroidKeyStore` AES-256-GCM, AVB 2.0 `vbmeta`, FBE (`inlinecrypt`), SELinux Enforcing, anti-tamper & APK risk scoring | [`BharatSecurityEngine.kt`](../../app/src/main/java/com/bharatos/launcher/core/security/BharatSecurityEngine.kt) |
| **Accessibility Testing** | TalkBack/Switch Access inspection, physical haptic calibration waveforms, Reduced-Motion zero-duration mode, High-Contrast borders, Daltonizer filters | [`BharatAccessibilityEngine.kt`](../../app/src/main/java/com/bharatos/launcher/system/accessibility/BharatAccessibilityEngine.kt) |

## 2. Regulatory Compliance & Licensing Boundaries
- **Radio / SAR / Telecom Regulations (BIS / TEC India, FCC, CE)**: Physical hardware emission testing must be performed at accredited RF/SAR laboratories for every OEM phone SKU. Software never alters RF transmit calibration.
- **GMS (Google Mobile Services) Licensing**: Shipping Play Store/GMS on commercial AOSP builds requires passing Google CTS/VTS/STS certification and executing an MADA/EMADA license with Google. Uncertified builds operate cleanly using BharatOS's 24 self-contained first-party apps and open-source APK/F-Droid distribution via `BharatStore`.
- **DRM & Emergency Services**: Widevine L1 keys and E911/eCall modem RIL blobs remain proprietary OEM vendor deliverables referenced in [`README-AOSP-BUILD.md`](../../aosp-rom/README-AOSP-BUILD.md).
