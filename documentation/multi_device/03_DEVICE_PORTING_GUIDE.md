# 03. BHARAT OS — Standardized Device Porting Guide

Reusable porting templates live under [`aosp-rom/device/bharat/template_arm64/`](../../aosp-rom/device/bharat/template_arm64/).

## Standard 8-Step Bring-Up Workflow (Never Modify Common Files Unless Extending HAL Contracts)
1. **Verify Legal & Bootloader Eligibility First:** Confirm official retail bootloader unlock mechanism (`ro.oem_unlock_supported == 1`) and stock factory image recovery path (`flash.android.com` or OEM unbrick package).
2. **Audit GKI & GPL Kernel Source:** Confirm Linux kernel >= 5.15 GKI compliance or clone verified OEM GPL kernel repository.
3. **Create Isolated Device Directory:** Copy `aosp-rom/device/bharat/template_arm64/` to `aosp-rom/device/<oem>/<codename>/`.
4. **Capture Verified Stock Partition Table:** Boot official recovery or `adb shell` to record exact `BOARD_SUPER_PARTITION_SIZE` and A/B slots (`lpdump`); never guess partition sizes.
5. **Configure Vendor Extraction:** Keep proprietary blobs cleanly isolated in `vendor/<oem>/<codename>/` with explicit license tracking.
6. **Map Hardware Adaptation & Overlays:** Declare chipset platform (`qualcomm | mediatek | tensor | exynos`) and RRO overlays (`overlay/frameworks/base/...`) inside the device directory only.
7. **Compile & Inspect on Linux Workstation:** Build target `lunch bharat_<codename>-userdebug && mka bacon` on x86_64 Ubuntu Linux (32GB+ RAM, 300GB+ SSD).
8. **Run 20 Certification Gates & Document Limitations:** Test all 20 hardware gates (`07_DEVICE_CERTIFICATION_CHECKLIST.md`) and publish known issues + rollback steps before inviting testers.
