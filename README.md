# BharatOS 2.0 • Tiranga Edition (v2.5.9 + AOSP Custom ROM Architecture) 🇮🇳

**BharatOS 2.0 • Tiranga Edition** includes **both**:
1. **Installable BharatOS System Suite APK (`v2.5.9-TirangaEdition`)** — works immediately on any Android 8.0–16/17 phone without unlocking the bootloader!
2. **Modular AOSP Bootable Custom ROM Tree (`aosp-rom/`)** — production-structured ARM64-v8a AOSP device tree, A/B Dynamic Partitions (`BoardConfig.mk`), ZRAM/CPU Kernel Init (`init.bharatos.rc`), SELinux Enforcing policies, SystemUI RRO overlays, privileged `priv-app` module (`Android.bp`), Bharat Recovery `fstab`, and a **real flashable 60fps `bootanimation.zip`**!

## 📲 Direct Downloads
- 👉 **[Download BharatOS-v2.5.9-TirangaEdition.apk](https://github.com/subhasardar312-creator/BharatOS/raw/main/releases/BharatOS-v2.5.9-TirangaEdition.apk)** *(Android 8.0 – Android 16/17)*
- 👉 **[Download Flashable AOSP bootanimation.zip](https://github.com/subhasardar312-creator/BharatOS/raw/main/aosp-rom/device/bharat/common/bootanimation/bootanimation.zip)** *(60fps Tiranga Liquid Ring • `ZIP_STORED`)*
- 📘 **[Full AOSP Custom ROM Build & Fastboot Flash Guide](aosp-rom/README-AOSP-BUILD.md)**

## ✨ What's New in v2.5.9
1. **🌐 All 9 Global Hybrid OS Presets (1-Click Switcher):**
   - **Bharat Hybrid Mix**, **Apple iOS 26**, **Samsung One UI**, **OPPO ColorOS / vivo OriginOS**, **Nothing OS**, **Xiaomi HyperOS**, **Google Pixel Material You** *(live wallpaper color extraction)*, **NEW #8 OnePlus OxygenOS** *(Zen Mode deep-focus timer, ultra-fast `0.6x` animations & Shelf)*, and **NEW #9 Infinix XOS / Tecno HiOS** *(Dynamic Bar & Pro Gaming Assistant)*.
2. **🎮 Pro Gaming Assistant (XOS / HiOS Style):** Draggable live `Choreographer` FPS Meter HUD + **Voice Changer (`Off / Deep / Robot / Anime / Squad`)**, **Bypass Charging Thermal Guard**, Notification Mute, RAM Boost & Screenshot!
3. **🚀 120Hz Tiranga Liquid Boot Animation + Upgraded OLED AOD:** Matches the flashable AOSP `bootanimation.zip` on startup (with Settings preview & toggle), plus upgraded **Always-On Display** featuring Dot-Matrix Clock, Circular Battery Ring, Custom Owner Text, Notification Counter & **AOD Music Player Controls**!
4. **🛠️ Modular Bootable AOSP Custom ROM Tree (`aosp-rom/`):** Complete `BoardConfig.mk` (A/B Dynamic Partitions: `system`, `vendor`, `product`, `system_ext`, `boot`, `dtbo`, `recovery`, EROFS + F2FS), `device_bharat.mk`, `init.bharatos.rc` (4GB LZ4 ZRAM + CPU schedutil/performance profiles), SELinux Enforcing `.te` & `file_contexts`, `privapp-permissions-bharatos.xml` (direct native Android System APIs without Accessibility hacks), SystemUI RRO overlays, and `bharatos_rom_ota.json`.
5. **📱 All 14 Built-In Self-Contained Apps & Direct Control Center:** Messages (Auto-OTP + Spam Filter), Files & Private Vault (Zip/Unzip + Junk Cleaner), Noise-Canceling Voice Recorder, Ad-Block Browser, Background Media Player, Custom iOS/Nothing Dialer, Camera, Gallery, Calculator (Currency/Unit), Clock (Dot-Matrix Calendar), Notes (Checklists), BharatStore, 288+ Wallpapers, Direct In-Place Control Center & Smart Routines Automation!
