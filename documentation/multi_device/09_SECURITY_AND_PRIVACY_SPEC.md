# 09. BHARAT OS — Security, Privacy & Supply-Chain Specification

## 1. Zero-Bypass Hard Security Rules
BHARAT OS **never** weakens Android sandboxing, SELinux (`Enforcing`), Verified Boot (AVB 2.0 `vbmeta`), or bootloader integrity to force compatibility on unsupported hardware.

## 2. Implemented Controls
- **Sandboxing & Least Privilege:** All standard app builds declare minimum required runtime/special permissions in `AndroidManifest.xml`, handle missing permissions honestly (`PrivacyAndQuotaPosture`), and inspect external APKs via SHA-256 signing certificate verification (`BharatSecurityEngine`, `BharatStoreApp`).
- **Secure Storage:** Credential storage uses hardware-backed `AndroidKeyStore` AES-256-GCM ([`BharatEncryptedVault.kt`](../../app/src/main/java/com/bharatos/launcher/system/BharatEncryptedVault.kt)), and `.bharatos.enc` backups use authenticated AES-GCM + SHA-256 tamper digests ([`BharatBackupEngine.kt`](../../app/src/main/java/com/bharatos/launcher/system/backup/BharatBackupEngine.kt)).
- **Supply Chain & DPDP Compliance:** [`BharatOsGovernanceEngine`](../../app/src/main/java/com/bharatos/launcher/core/governance/BharatOsGovernanceEngine.kt) embeds `SBOM_ENTRIES` (SPDX license tracking) and `dpdpPrivacySummary()` guaranteeing zero silent telemetry.
- **Native Policy:** AOSP images enforce custom SELinux domain rules (`bharatos_systemui.te`) and FBE encryption (`BoardConfig.mk`).
