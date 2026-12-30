# 02. BHARAT OS — Multi-Device Compatibility Specification

Implemented in code: [`BharatMultiDeviceEngine.kt`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt) and SQLite table `device_profiles` in [`bharat_cloud_server.py`](../../backend/bharat_cloud_server.py).

## 1. Canonical 9 Support Statuses
Every smartphone entry MUST track **App-Layer Suite (`SDK 26+ APK`)** and **Full AOSP ROM Port** separately using these exact statuses:
1. `Planned` — Long-term target only; hardware/kernel audit not finished.
2. `Under Research` — Hardware specs under verification; bootloader/kernel/vendor blobs unconfirmed.
3. `In Development` — Verified bootloader unlock + kernel source + Linux workstation bring-up active.
4. `Experimental` — Boots or runs early GSIs/HALs, with known hardware defects.
5. `Partially Supported` — Core OS/Launcher Suite functional, certain subsystem/OEM hardware features pending.
6. `Fully Tested` — Passed all **20 Device Certification Gates** on physical target hardware.
7. `Officially Supported` — Signed, reproducible release with OTA updates & security maintenance SLA.
8. `Unsupported` — Incompatible architecture, locked bootloader with zero OEM policy, or hardware failure.
9. `Deprecated` — Legacy branch no longer receiving feature/security releases.

## 2. 17 Required Compatibility Dimensions Per Model
Every device manifest (`bharat_device_manifest.template.json`) evaluates:
1. Model Code / Marketing SKU • 2. Manufacturer • 3. SoC/Chipset Platform • 4. Android Base Version & Treble/GKI Launch Level • 5. Kernel Version & Source Availability • 6. Vendor HAL Interface (AIDL/HIDL) • 7. Display & Refresh Rates • 8. Camera2 Hardware Level & Lenses • 9. Audio HAL & DSP • 10. Fingerprint HAL (`UDFPS`/Capacitive) • 11. Face Auth Biometrics • 12. Wi-Fi & Bluetooth Stack • 13. Cellular Modem (5G/4G/VoLTE/VoWiFi) • 14. Battery & Proprietary Fast Charging Protocol • 15. Sensors & GNSS • 16. Partition Layout (`super`, A/B, boot header) • 17. Proprietary Firmware Blobs.

## 3. Non-Falsification Rule
[`BharatMultiDeviceEngine.canPromoteToFullyTestedOrOfficial()`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt) enforces that NO device can be promoted to `Fully Tested` or `Officially Supported` unless `kernelSourceAvailable == true`, `vendorInterfaceReady == true`, and **20/20 Certification Gates** are physically verified.
