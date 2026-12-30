#
# Bharat OS 2.0 • Tiranga Edition — Device / Product Makefile
# Packages BharatOSLauncher as a native privileged System App, installs bootanimation.zip,
# SystemUI RRO overlays, ZRAM/120Hz init scripts, and multi-language Indian system fonts.
#

# Dynamic A/B Seamless Update Engine
PRODUCT_PACKAGES += \
    update_engine \
    update_engine_sideload \
    update_verifier \
    otapreopt_script \
    cppreopts.sh

# Bharat OS Core Privileged System Suite & Native Daemons/HAL (Zero dependency on stock launcher!)
PRODUCT_PACKAGES += \
    BharatOSLauncher \
    BharatSystemUIOverlay \
    BharatFrameworkOverlay \
    libbharat_hw \
    bharatos_bootd \
    libbharat_recovery

# Hardware-Accelerated RenderEngine Blur & 120Hz Display Tuning
PRODUCT_SYSTEM_PROPERTIES += \
    ro.bharatos.edition=Kranti1857 \
    ro.bharatos.version=3.2 \
    ro.bharatos.build=3.2.0-Kranti1857-AOSP \
    persist.bharatos.startup_sound=1 \
    ro.surface_flinger.supports_background_blur=1 \
    ro.sf.blurs_are_expensive=0 \
    persist.sys.sf.disable_blurs=0 \
    debug.hwui.renderer=skiavk \
    debug.renderengine.backend=skiavkthreaded \
    ro.surface_flinger.use_content_detection_for_refresh_rate=true \
    ro.surface_flinger.set_idle_timer_ms=1100 \
    ro.surface_flinger.set_touch_timer_ms=250 \
    ro.surface_flinger.max_frame_buffer_acquired_buffers=3 \
    persist.sys.zram_enabled=1 \
    ro.lmk.use_psi=true \
    ro.lmk.psi_partial_stall_ms=70 \
    ro.lmk.psi_complete_stall_ms=700 \
    persist.bharatos.ota.url=https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/aosp-rom/ota/bharatos_rom_ota.json

# Copy BharatOS Init Script, Privileged Permissions, Boot Animation & Recovery fstab
PRODUCT_COPY_FILES += \
    device/bharat/common/init.bharatos.rc:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/init/init.bharatos.rc \
    device/bharat/common/permissions/privapp-permissions-bharatos.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/privapp-permissions-bharatos.xml \
    device/bharat/common/bootanimation/bootanimation.zip:$(TARGET_COPY_OUT_PRODUCT)/media/bootanimation.zip \
    device/bharat/common/recovery/bharat_recovery.fstab:$(TARGET_COPY_OUT_RECOVERY)/root/system/etc/recovery.fstab

# Device Resource Overlays (SystemUI Capsule, Control Center, Lock Screen AOD, 120Hz Refresh)
DEVICE_PACKAGE_OVERLAYS += \
    device/bharat/common/overlay

# Native Indic Script Fonts (Bengali, Devanagari/Hindi, Tamil, Telugu, Gujarati, Gurmukhi)
PRODUCT_PACKAGES += \
    NotoSansBengali-Regular.ttf \
    NotoSansBengali-Bold.ttf \
    NotoSansDevanagari-Regular.ttf \
    NotoSansTamil-Regular.ttf
