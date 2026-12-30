# 08. BHARAT OS — Universal OTA Update Architecture

## 1. Per-Device OTA Gating & Compatibility Verification
- **Server-Side Gate ([`bharat_cloud_server.py`](../../backend/bharat_cloud_server.py)):** Requests for `/v1/ota/manifest?model=<MODEL>&packageType=rom` query the SQLite `device_profiles` table and **reject with HTTP `403 Forbidden`** unless `ota_rom_eligible == 1` and `cert_gates_passed == 20`.
- **Client-Side Gate ([`BharatMultiDeviceEngine.evaluateOtaEligibility`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt)):** Enforces the same rule before offering ROM packages, while safely permitting user-space `com.bharatos.launcher` APK updates across compatible SDK 26+ phones.

## 2. Integrity, Cryptographic Signing & Rollback
- **APK Channel:** [`OtaUpdateManager`](../../app/src/main/java/com/bharatos/launcher/system/OtaUpdateManager.kt) performs multi-hop HTTPS redirect handling (`301/302/303/307/308`), SHA-256 verification (`verifyFileSha256`), ZIP/APK header checks, and `PackageInstaller.Session` atomic commit.
- **AOSP A/B ROM Channel:** [`bharat_recovery_engine.cpp`](../../aosp-rom/bootable/recovery/bharat_recovery_engine.cpp) validates package SHA-256, checks AVB rollback indices (`verifyOtaEnvelope`), manages `_a`/`_b` slot retries, and [`bharatos_bootd`](../../aosp-rom/system/bharatos_bootd/bharat_boot_watchdog.cpp) triggers Safe Mode / Recovery fallback upon consecutive boot crashes.
