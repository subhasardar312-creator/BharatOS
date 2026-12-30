#
# Bharat OS 3.0 • Kranti 1857 Edition — Primary ARM64 AOSP Product Target
#
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)
$(call inherit-product, device/bharat/common/device_bharat.mk)

PRODUCT_NAME := aosp_bharat_arm64
PRODUCT_DEVICE := bharat_arm64
PRODUCT_BRAND := BharatOS
PRODUCT_MODEL := Bharat OS 3.0 Kranti 1857
PRODUCT_MANUFACTURER := BharatOS Project
PRODUCT_GMS_CLIENTID_BASE := android-bharatos

PRODUCT_BUILD_PROP_OVERRIDES += \
    BuildDesc="bharatos_arm64-user 15 AP4A.241230.019 bharatos.3.0.kranti1857 release-keys" \
    BuildFingerprint="BharatOS/aosp_bharat_arm64/bharat_arm64:15/AP4A.241230.019/3019:user/release-keys"
