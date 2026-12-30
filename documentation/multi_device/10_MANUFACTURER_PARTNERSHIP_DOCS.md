# 10. BHARAT OS — Manufacturer Partnership Architecture

BHARAT OS makes **no assumption** of unauthorized access to OEM proprietary drivers, preloader tools, modem firmware, or vendor HALs. Official OEM partnerships require:

1. **Legal & IP Agreements:** Bilateral NDA/SLA covering proprietary DSP, Camera ISP, Widevine L1, and Modem RIL binary redistribution rights alongside GPLv2 kernel compliance.
2. **Hardware Bring-Up Deliverables (From Partner OEM):**
   - Official GPL-compliant Linux Kernel source + DTBO overlays.
   - Treble-compliant VNDK/AIDL Vendor HAL partition & signed firmware images.
   - Unlocked engineering/developer bootloaders with official recovery / unbrick tools.
3. **Joint Certification & Update SLA:**
   - Passing all 20 Certification Gates (`07_DEVICE_CERTIFICATION_CHECKLIST.md`) plus official CTS/VTS/STS test suites.
   - Monthly Android Security Bulletin (ASB) patch merging & coordinated OTA rollback guarantees.
   - Accredited RF/SAR/BIS/TEC regional telecom compliance prior to commercial retail distribution.
