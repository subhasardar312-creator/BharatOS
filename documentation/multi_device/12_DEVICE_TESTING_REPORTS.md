# 12. BHARAT OS — Device Testing Reports Registry

## 1. Automated Cross-Stack Host Verification (Build 25 / `v3.4.0-Kranti1857`)
Verified directly on build VM prior to release (physical handset tests require connecting a device via USB/ADB or installing the APK on-phone):
- **Kotlin/JVM JUnit4 Suite (`gradle testDebugUnitTest --no-daemon`):** Runs core config, architecture v2, system engineering v3, v3.3 governance/fusion/print/ICE, and v3.4 multi-device compatibility/certification tests (`test` XML outputs recorded under `app/build/test-results/testDebugUnitTest/`).
- **Native C++17 Suite (`cmake` + `ctest`):** Verifies `BharatHardwareHal` sysfs telemetry, multi-chipset SoC classifier, 20-gate ROM OTA guard, `BharatBootWatchdog`, and `BharatRecoveryEngine`.
- **Cloud Server Suite (`python3 -m unittest discover -s backend -v`):** Verifies SQLite persistence, PBKDF2-HMAC auth, per-user backup isolation, `/v1/devices/compatibility`, and strict HTTP `403` ROM OTA blocking for uncertified devices.

## 2. Physical Device Testing Status (`OPPO Reno14 Pro 5G / CPH2739`)
- **App-Layer (`com.bharatos.launcher` APK):** Built & verified with `aapt2`/`apksigner` for Android 8–15 (`SDK 26–35`); live UI/Camera2/Dialer/NotificationListener verification runs directly on user's `CPH2739`.
- **Full ROM 20-Gate Certification Suite (`Boot` through `Data Integrity`):** `NOT RUN / BLOCKED` (no unlocked `CPH2739` bootloader/kernel/vendor blobs).
- **Second Device (`PIXEL_GKI_STAGE4_REF`):** `PLANNED` (awaiting Stage-4 Linux workstation + unlocked Pixel hardware).
