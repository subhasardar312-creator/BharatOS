# Bharat OS (AOSP Custom ROM) — Build Environment & Modular Architecture Guide 🇮🇳

This directory (`aosp-rom/`) is the modular **AOSP-based Custom ROM** architecture for **Bharat OS 2.0 • Tiranga Edition** (`Android 15/16/17 AOSP mainline`, `ARM64-v8a`, Dynamic A/B Seamless Partitions, Vulkan/Skia 120Hz HWUI, SELinux Enforcing).

> **Important Technical Note:** Compiling flashable binary partitions (`boot.img`, `system.img`, `vendor.img`, `product.img`, `super.img`) requires a dedicated x86_64 Linux build host AND your target phone's exact device codename + proprietary vendor blobs (modem, camera HAL, fingerprint HAL, display panels). Follow the exact environment & sync steps below to build flashable images for any supported ARM64 device.

---

## 1. Exact Build Machine Requirements (Ubuntu 24.04 LTS)
- **OS:** Ubuntu 22.04 / 24.04 LTS (64-bit x86_64)
- **CPU:** 8+ physical cores (16+ recommended)
- **RAM:** 32 GB minimum (64 GB recommended for Soong/Ninja + Metalava)
- **Storage:** 450 GB free NVMe SSD (AOSP source ~160 GB + `out/` build artifacts ~220 GB)
- **Packages:**
```bash
sudo apt-get update && sudo apt-get install -y \
  git-core gnupg flex bison build-essential zip curl zlib1g-dev \
  libc6-dev-i386 x11proto-core-dev libx11-dev lib32z1-dev libgl1-mesa-dev \
  libxml2-utils xsltproc unzip fontconfig python3 python3-pip repo \
  openjdk-17-jdk ccache bc lz4 zstd
```

---

## 2. Modular AOSP Project Folder Architecture
```text
aosp-rom/
├── README-AOSP-BUILD.md                           # Build host setup, repo sync, lunch & fastboot flash guide
├── device/
│   └── bharat/
│       └── common/
│           ├── BoardConfig.mk                     # ARM64-v8a, A/B Dynamic Partitions, AVB, SELinux, 120Hz HWUI
│           ├── device_bharat.mk                   # Product packages, priv-apps, fonts, ZRAM & thermal scripts
│           ├── AndroidProducts.mk                 # Lunch targets: aosp_bharat_arm64-ap4a-userdebug / user
│           ├── aosp_bharat_arm64.mk               # Product identity (BharatOS 2.0 • Tiranga Edition)
│           ├── init.bharatos.rc                   # Boot-time ZRAM lz4, CPU governor, 120Hz Vulkan/Skia props
│           ├── bootanimation/
│           │   ├── bootanimation.zip              # REAL flashable 60fps Tiranga Liquid Ring boot animation
│           │   └── generate_bootanim.py           # Reproducible generator script (custom resolution/FPS)
│           ├── sepolicy/
│           │   └── private/
│           │       ├── bharatos_systemui.te       # SELinux Enforcing rules for BharatOS privileged modules
│           │       └── file_contexts              # SELinux file labels for BharatOS binaries & OTA store
│           ├── permissions/
│           │   └── privapp-permissions-bharatos.xml # Native system API permissions (no Accessibility hacks!)
│           ├── overlay/
│           │   └── frameworks/
│           │       └── base/
│           │           ├── core/res/res/values/config.xml        # 120Hz adaptive refresh, blur, gestures
│           │           └── packages/SystemUI/res/values/config.xml # Bharat Capsule, Control Center, AOD
│           └── recovery/
│               └── bharat_recovery.fstab          # Dynamic A/B partition mount table for Bharat Recovery
├── packages/
│   └── apps/
│       └── BharatOSLauncher/
│           └── Android.bp                         # Packages BharatOS APK as privileged system priv-app
└── ota/
    └── bharatos_rom_ota.json                      # Full A/B ROM OTA payload manifest for Bharat Updater
```

---

## 3. Sync AOSP & Integrate Bharat OS Tree
```bash
mkdir -p ~/bharatos-aosp && cd ~/bharatos-aosp
repo init -u https://android.googlesource.com/platform/manifest -b android-15.0.0_r5 --depth=1
repo sync -c -j$(nproc --all) --force-sync --no-clone-bundle --no-tags

# Copy Bharat OS modular device tree & privileged app overlay into AOSP root:
cp -r /path/to/BharatOS/aosp-rom/device/bharat device/
cp -r /path/to/BharatOS/aosp-rom/packages/apps/BharatOSLauncher packages/apps/
cp /path/to/BharatOS/releases/BharatOS-v2.5.9-TirangaEdition.apk \
   packages/apps/BharatOSLauncher/BharatOSLauncher.apk
```

---

## 4. Target Device Tree & Kernel Integration Checklist
Before running `mka`, add your phone's hardware-specific repositories (e.g. from LineageOS / vendor dumps):
1. **Device Tree:** `device/<oem>/<codename>/` (display panel timings, audio mixer paths, keylayouts, device overlays)
2. **Linux Kernel (ARM64-v8a GKI / Device Kernel):** `kernel/<oem>/<soc>/` with `CONFIG_ZRAM=y`, `CONFIG_ZRAM_DEF_COMP_LZ4=y`, `CONFIG_CRYPTO_LZ4=y`, `CONFIG_CPU_FREQ_GOV_SCHEDUTIL=y`, `CONFIG_SECURITY_SELINUX=y`
3. **Proprietary Vendor HAL Blobs:** `vendor/<oem>/<codename>/` (Camera2/RAW HAL, Qualcomm/MediaTek 5G RIL modem, Wi-Fi/BT firmware, Goodix/FPC Fingerprint HAL, Audio DSP)
4. Inherit Bharat OS inside your device's `<codename>.mk`:
```makefile
$(call inherit-product, device/bharat/common/device_bharat.mk)
```

---

## 5. Build & Flash Commands
```bash
source build/envsetup.sh
export USE_CCACHE=1
ccache -M 50G

# Select target (replace with your device codename if building for physical hardware)
lunch aosp_bharat_arm64-ap4a-userdebug

# Build full A/B Dynamic Partition images + OTA zip
mka target-files-package otatools
mka bacon -j$(nproc --all)
```

### Flashing via Fastboot / Bharat Recovery
```bash
# 1. Unlock bootloader (one-time) & enter fastbootd
adb reboot fastboot

# 2. Flash core partitions (A/B Seamless Dynamic Partitions)
fastboot flash boot out/target/product/bharat_arm64/boot.img
fastboot flash dtbo out/target/product/bharat_arm64/dtbo.img
fastboot flash vendor_boot out/target/product/bharat_arm64/vendor_boot.img
fastboot flash super out/target/product/bharat_arm64/super.img
fastboot -w
fastboot reboot

# OR flash incremental / full OTA via Bharat Recovery:
adb sideload BharatOS-2.0-TirangaEdition-OTA-arm64.zip
```
