# 11. BHARAT OS — Multi-Device Support Matrix & Staged Roadmap

## 1. Current Multi-Device Compatibility Matrix (Honest & Verified)

| Model / Profile | OEM Brand | Chipset Platform | App-Layer Suite (`APK`) | AOSP Full ROM Port | Bootloader / Kernel / Vendor Blobs | Stage |
|---|---|---|---|---|---|---|
| **`CPH2739` (OPPO Reno14 Pro 5G)** | OPPO | MediaTek Dimensity 8450 | **`Partially Supported`** | **`Under Research`** | `UNVERIFIED / BLOCKED` (retail MTK unlock restricted; kernel source/blobs missing) | Stage 1 |
| **`PIXEL_GKI_STAGE4_REF` (Unlocked Pixel 6+ Reference)** | Google Pixel | Google Tensor (GKI) | **`Planned`** | **`Planned`** | Verified official `fastboot flashing unlock` + GKI ACK + Android Flash Tool documented on `source.android.com` | Stage 4 |
| **`ONEPLUS_NOTHING_OPEN_QCOM_TEMPLATE`** | OnePlus / Nothing | Qualcomm Snapdragon | **`Planned`** | **`Planned`** | Requires SKU-level bootloader + CLO/GPL kernel verification | Stage 5 |
| **`XIAOMI_REDMI_POCO_TEMPLATE`** | Xiaomi / Redmi / POCO | Snapdragon / MediaTek | **`Planned`** | **`Under Research`** | Account cooldown & region-locked unlock policies | Stage 6 |
| **`SAMSUNG_EXYNOS_QCOM_TEMPLATE`** | Samsung | Exynos / Snapdragon | **`Planned`** | **`Under Research`** | Knox e-fuse permanent trip; proprietary IMS/VoLTE unavailable | Stage 6 |
| **`VIVO_IQOO_REALME_MOTO_RESEARCH`** | Vivo / iQOO / Realme / Motorola | ARM64 Multi-Vendor | **`Planned`** | **`Under Research`** | Vivo/iQOO locked; Motorola unlock portal per eligible SKU | Stage 6 |

> Target brands (OPPO, Samsung, Xiaomi, Redmi, POCO, OnePlus, Realme, Vivo, iQOO, Motorola, Google Pixel, Nothing) are **future research/target brands only** — compatibility is tracked model-by-model.

---

## 2. Realistic Stage 1–7 Multi-Device Development Roadmap

- **Stage 1 (Active):** Build & test BHARAT Launcher + 24 Adaptive Apps + Settings Hub (`com.bharatos.launcher`) cleanly via Termux/AndroidIDE directly on **OPPO Reno14 Pro 5G (`CPH2739`)**.
- **Stage 2 (Active):** Maintain clean 10-layer Common Platform separation, C++17 `libbharat_hw`/`bootd`/`recovery`, and Python+SQLite Cloud Services.
- **Stage 3 (Ongoing Research):** Continue verifying whether `CPH2739` receives official kernel source, partition dumps, or safe unlock before any ROM flashing is ever attempted.
- **Stage 4 (Next Hardware Milestone):** Acquire **unlocked GKI-era Google Pixel (6+ or newer)** + x86_64 Linux workstation (32GB+ RAM, 300GB+ SSD) as the **Second Supported Smartphone**, build `bharat_pixel_gki`, test Android Flash Tool restore safety, and verify all **20 Certification Gates**.
- **Stage 5 (Multi-Device Platform):** Finalize `aosp-rom/device/bharat/template_arm64/` and CI automated ROM build verification across 2+ devices.
- **Stage 6 (Selective Expansion):** Add well-documented Qualcomm Snapdragon / open-bootloader OEM models (e.g., eligible OnePlus/Nothing/Motorola) one SKU at a time after kernel + Treble audits.
- **Stage 7 (Official Release):** Ship AVB-signed per-device OTA ROMs with 20/20 passed certification reports and security bulletin SLAs.
