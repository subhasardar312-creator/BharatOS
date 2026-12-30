# 07. BHARAT OS — 20-Gate Device Certification Checklist

Mapped 1-to-1 with [`CertificationGateId`](../../app/src/main/java/com/bharatos/launcher/core/multidevice/BharatMultiDeviceEngine.kt) and C++ `BharatHardwareHal::isDeviceCertifiedForRomOta(20, true, true)`. No ROM target may be labeled `Fully Tested` or `Officially Supported` with fewer than 20 physical PASS entries.

| # | Gate | Verification Scope | Current Status (`CPH2739` ROM) | Current Status (`PIXEL_GKI_STAGE4_REF`) |
|---|---|---|---|---|
| 1 | `BOOT` | Cold boot, watchdog recovery fallback (`bharatos_bootd`), zero bootloops | `PENDING HARDWARE` / `BLOCKED` | `PLANNED` |
| 2 | `DISPLAY` | Panel resolution, HDR/PWM, verified refresh modes (`60/90/120Hz`) | `PENDING HARDWARE` | `PLANNED` |
| 3 | `TOUCHSCREEN` | Multi-touch digitizer, edge gestures, high-Hz sampling | `PENDING HARDWARE` | `PLANNED` |
| 4 | `CAMERA` | Camera2 HAL lenses (Wide/UW/Tele/Front), OIS, torch | `PENDING HARDWARE` | `PLANNED` |
| 5 | `AUDIO` | Speaker, earpiece, BT audio routing, DSP FX | `PENDING HARDWARE` | `PLANNED` |
| 6 | `MICROPHONE` | Voice call mic, voice recorder, noise suppression | `PENDING HARDWARE` | `PLANNED` |
| 7 | `SIM_CELLULAR` | SIM 1/2, eSIM, 5G/4G/VoLTE/VoWiFi, Emergency 112/911 | `PENDING HARDWARE` | `PLANNED` |
| 8 | `WIFI` | Wi-Fi 6/STA/AP Hotspot, Private DNS | `PENDING HARDWARE` | `PLANNED` |
| 9 | `BLUETOOTH` | BLE scan, A2DP audio, HFP call, tethering | `PENDING HARDWARE` | `PLANNED` |
| 10 | `GPS` | Multi-constellation GNSS lock & cold-start TTFF | `PENDING HARDWARE` | `PLANNED` |
| 11 | `FINGERPRINT` | UDFPS/sensor enrollment & BiometricPrompt keyguard | `PENDING HARDWARE` | `PLANNED` |
| 12 | `BATTERY` | Fuel-gauge current/voltage/standby drain audit | `PENDING HARDWARE` | `PLANNED` |
| 13 | `CHARGING` | Fast/USB-PD negotiation, thermal cutoff, bypass check | `PENDING HARDWARE` | `PLANNED` |
| 14 | `THERMAL` | Thermal zone throttling under sustained load | `PENDING HARDWARE` | `PLANNED` |
| 15 | `PERFORMANCE` | Frame pacing (JankStats), RAM ZRAM retention | `PENDING HARDWARE` | `PLANNED` |
| 16 | `SECURITY` | AVB 2.0 `vbmeta`, SELinux Enforcing (`neverallow` clean), FBE Keystore | `PENDING HARDWARE` | `PLANNED` |
| 17 | `APP_COMPAT` | Android CTS core/app suites & third-party APKs | `PENDING HARDWARE` | `PLANNED` |
| 18 | `OTA_UPDATE` | A/B slot update, signature/SHA-256 verification, reboot switch | `PENDING HARDWARE` | `PLANNED` |
| 19 | `RECOVERY` | Recovery boot, sideload/wipe, anti-rollback index check | `PENDING HARDWARE` | `PLANNED` |
| 20 | `DATA_INTEGRITY` | Encrypted `.bharatos.enc` backup/restore across upgrades | `PENDING HARDWARE` | `PLANNED` |
