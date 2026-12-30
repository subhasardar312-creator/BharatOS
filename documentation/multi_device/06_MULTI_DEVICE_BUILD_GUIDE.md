# 06. BHARAT OS — Multi-Device Build Guide

## 1. Two-Tier Build Separation (Honest & Reproducible)
- **Tier A — Common Android User-Space Suite (`com.bharatos.launcher` APK, SDK 26–35):**
  - Can be edited and built **directly on an Android smartphone** via **Termux (F-Droid/GitHub) + `openjdk-17` + `gradle` + ARM64 `aapt2` override** or **AndroidIDE**, OR on Linux workstations/CI.
  - Produces signed `BharatOS-v*.apk` covering BHARAT Launcher + 24 First-Party Adaptive Apps across Samsung, OPPO, Pixel, Xiaomi, OnePlus, Nothing, etc.
- **Tier B — Full Multi-Device AOSP Custom ROM (`aosp-rom/`):**
  - **Cannot** be compiled on an Android smartphone (`mka` / Soong / Bazel GKI + NDK HALs require an **x86_64 Linux Ubuntu 22.04/24.04 workstation with >= 32 GB RAM and >= 300 GB free NVMe SSD**).
  - Common C++ HAL/Boot/Recovery modules compile host-side via [`aosp-rom/CMakeLists.txt`](../../aosp-rom/CMakeLists.txt) (`cmake` + `ctest`).

## 2. Reproducible Build & Release Verification Commands
```bash
# 1. Android Kotlin/Jetpack Compose Suite + Automated JUnit4 Tests
gradle testDebugUnitTest assembleDebug --no-daemon

# 2. Native C++17 AOSP HAL, Boot Watchdog & Recovery Tests
cmake -S aosp-rom -B aosp-rom/build && cmake --build aosp-rom/build && ctest --test-dir aosp-rom/build --output-on-failure

# 3. Multi-Device Cloud Server & Gated OTA SQLite Tests
python3 -m unittest discover -s backend -v
```
Release APK artifacts are verified with `aapt2 dump badging`, `apksigner verify --print-certs`, and `sha256sum` prior to signing and publication. AOSP images sign `vbmeta`/OTA payloads with per-release RSA/AVB keys.
