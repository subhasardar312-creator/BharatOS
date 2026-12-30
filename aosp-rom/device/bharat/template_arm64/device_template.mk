#
# BHARAT OS — Reusable Multi-Device Product Makefile Template
# Copy to: device/<manufacturer>/<codename>/bharat_<codename>.mk
#
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

# Inherit device vendor proprietary blobs BEFORE or ALONGSIDE BHARAT common product:
# $(call inherit-product-if-exists, vendor/<manufacturer>/<codename>/<codename>-vendor.mk)
$(call inherit-product, device/bharat/common/device_bharat.mk)

PRODUCT_NAME := bharat_<DEVICE_CODENAME>
PRODUCT_DEVICE := <DEVICE_CODENAME>
PRODUCT_BRAND := <OEM_BRAND>
PRODUCT_MODEL := <MARKETING_MODEL_NAME>
PRODUCT_MANUFACTURER := <OEM_MANUFACTURER>

# Device-specific shipping API level & GKI compatibility flags:
# PRODUCT_SHIPPING_API_LEVEL := 34
# PRODUCT_PROPERTY_OVERRIDES += ro.bharatos.chipset.platform=<qualcomm|mediatek|tensor|exynos>
