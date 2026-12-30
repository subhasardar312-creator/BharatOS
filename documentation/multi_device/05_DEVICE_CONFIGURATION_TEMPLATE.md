# 05. BHARAT OS — Device Configuration Template

Every new smartphone target MUST populate the three canonical template files stored under [`aosp-rom/device/bharat/template_arm64/`](../../aosp-rom/device/bharat/template_arm64/):

1. [`BoardConfigTemplate.mk`](../../aosp-rom/device/bharat/template_arm64/BoardConfigTemplate.mk) — ARM64/ARM32 ABIs, Treble dynamic partitions, verified `BOARD_SUPER_PARTITION_SIZE`, boot header version, `BOARD_AVB_ENABLE := true`, `SEPOLICY` overlay path, and Vulkan/SurfaceFlinger config.
2. [`device_template.mk`](../../aosp-rom/device/bharat/template_arm64/device_template.mk) — Inherits `core_64_bit.mk`, `full_base_telephony.mk`, OEM vendor blobs (`vendor/<oem>/<codename>/`), and common `device/bharat/common/device_bharat.mk` without duplicating system packages.
3. [`bharat_device_manifest.template.json`](../../aosp-rom/device/bharat/template_arm64/bharat_device_manifest.template.json) — Machine-readable JSON descriptor tracking `bootloaderUnlockPolicy`, `kernelSourceRepo`, `vendorBlobsRepo`, `supportStatus`, and the **0/20 to 20/20 certification ledger** (defaulting strictly to `"UNVERIFIED"` and `"Planned"`).
