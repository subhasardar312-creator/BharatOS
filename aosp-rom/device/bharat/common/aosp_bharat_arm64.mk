#
# Bharat OS 2.0 • Tiranga Edition — Primary ARM64 AOSP Product Target
#
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)
$(call inherit-product, device/bharat/common/device_bharat.mk)

PRODUCT_NAME := aosp_bharat_arm64
PRODUCT_DEVICE := bharat_arm64
PRODUCT_BRAND := BharatOS
PRODUCT_MODEL := BharatOS 2.0 Tiranga Edition
PRODUCT_MANUFACTURER := BharatOS Project
PRODUCT_GMS_CLIENTID_BASE := android-bharatos

PRODUCT_BUILD_PROP_OVERRIDES += \
    BuildDesc="bharatos_arm64-user 15 AP4A.241205.013 bharatos.2.5.9 release-keys" \
    BuildFingerprint="BharatOS/aosp_bharat_arm64/bharat_arm64:15/AP4A.241205.013/259:user/release-keys"
