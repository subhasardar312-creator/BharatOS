# 04. BHARAT OS — Hardware Adaptation Guide (Multi-Chipset)

Chipset classification is implemented in Kotlin (`BharatMultiDeviceEngine.classifyHardwarePlatform`) and native C++17 (`BharatHardwareHal::classifySocPlatform` in [`bharat_hw_hal.cpp`](../../aosp-rom/hardware/bharat/libbharat_hw/bharat_hw_hal.cpp)).

| SoC Platform | Typical Linux Sysfs / HAL Characteristics | Porting & Licensing Reality |
|---|---|---|
| **Qualcomm Snapdragon** | `qcom`/`sm*` hardware identifiers; CodeLinaro (CLO) open kernel tags & widely documented AIDL HALs | Best third-party community documentation on eligible unlocked devices; camera/modem DSP blobs remain proprietary. |
| **MediaTek (e.g., Dimensity 8450)** | `mt*`/`mediatek`/`dimensity` hardware identifiers; vendor `mtkclient`/preloader restrictions on many retail OEM SKUs | Proprietary `auth` / Camera ISP / RIL blobs are rarely public; e.g., `CPH2739` lacks public kernel source & official unlock. |
| **Google Tensor** | `tensor`/`gs*`/`zuma*` identifiers; upstream **GKI (Generic Kernel Image)** + **Android Flash Tool** support (`source.android.com`) | Official documented `fastboot flashing unlock`, factory restore images, and GKI kernel manifest — recommended **Stage-4 Reference Platform**. |
| **Samsung Exynos** | `exynos`/`s5e*` identifiers; Samsung Odin flashing (`vbmeta_samsung`) + Knox e-fuse permanent trip on unlock | Proprietary Samsung VoLTE/IMS stack cannot be cleanly replicated from AOSP without vendor support. |
| **Other ARM64 SoCs** | Generic Treble (`android.hardware.*` AIDL) compatibility required | Audit kernel source, `fastboot` unlock, and Treble VNDK before declaring `In Development`. |
