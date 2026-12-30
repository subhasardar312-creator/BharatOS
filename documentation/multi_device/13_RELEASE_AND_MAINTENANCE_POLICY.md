# 13. BHARAT OS — Release, Legal Compliance & Maintenance Policy

## 1. Versioning & Release Discipline
- Semantic version (`Major.Minor.Patch-Edition`, monotonically increasing `versionCode` / `buildNumber`), published alongside SHA-256 checksums, `bharatos-ota.json`, and signed Git tags.
- Dual release tracks remain strictly separated: **App-Layer APK** (`com.bharatos.launcher`) vs **Device-Specific AOSP ROM** (`<codename>`).

## 2. Legal, Open Source & Data Privacy Compliance
- **AOSP & Kernel Licenses:** Apache-2.0 for AOSP user-space/Jetpack Compose components; GPLv2 Linux kernel source release obligations respected for any compiled device kernel builds.
- **Proprietary Vendor Blobs:** NEVER redistribute extracted proprietary OEM firmware/HAL binaries without license authorization; vendor extraction happens locally or under OEM agreements (`10_MANUFACTURER_PARTNERSHIP_DOCS.md`).
- **Open-Source Attribution:** Tracked in [`BharatOsGovernanceEngine.SBOM_ENTRIES`](../../app/src/main/java/com/bharatos/launcher/core/governance/BharatOsGovernanceEngine.kt).
- **Data Protection:** Aligned with India's Digital Personal Data Protection (DPDP) Act — zero silent telemetry, explicit permission prompts, local encrypted storage (`AndroidKeyStore`), and optional self-hosted Cloud backup.

## 3. Maintenance & Deprecation Policy
Devices that fail security patch updates or fall outside vendor GKI LTS windows transition cleanly from `Officially Supported` to `Deprecated` rather than receiving unverified builds.
