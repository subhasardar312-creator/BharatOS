#
# BHARAT OS — Universal Multi-Device AOSP BoardConfig Template
# Copy to: device/<manufacturer>/<codename>/BoardConfig.mk
# NEVER assume partition sizes or vendor HAL versions without dumping stock device properties.
#

# Required device-specific overrides (must be populated from verified hardware/stock dump):
# BHARAT_TARGET_MANUFACTURER := <oem_lowercase>
# BHARAT_TARGET_CODENAME := <device_codename>
# BHARAT_CHIPSET_PLATFORM := <qualcomm | mediatek | tensor | exynos | arm64>

# 1. Architecture Baseline (64-bit ARMv8-A primary)
TARGET_ARCH := arm64
TARGET_ARCH_VARIANT := armv8-a
TARGET_CPU_ABI := arm64-v8a
TARGET_CPU_VARIANT ?= generic

TARGET_2ND_ARCH := arm
TARGET_2ND_ARCH_VARIANT := armv8-a
TARGET_2ND_CPU_ABI := armeabi-v7a
TARGET_2ND_CPU_ABI2 := armeabi
TARGET_2ND_CPU_VARIANT ?= generic

# 2. Project Treble & Dynamic A/B Partition Defaults (Verify stock super size before building!)
PRODUCT_USE_DYNAMIC_PARTITIONS := true
AB_OTA_UPDATER := true
BOARD_USES_METADATA_PARTITION := true
BOARD_BUILD_SYSTEM_ROOT_IMAGE := false

# Placeholder — MUST match stock lpdump / fastboot getvar super size on target phone:
BOARD_SUPER_PARTITION_SIZE ?= 9126805504
BOARD_SUPER_PARTITION_GROUPS := bharat_dynamic_partitions
BOARD_BHARAT_DYNAMIC_PARTITIONS_PARTITION_LIST := system system_ext product vendor

# 3. Kernel Source & Boot Header (Populate from verified OEM GPL kernel source / GKI ACK)
BOARD_BOOT_HEADER_VERSION ?= 4
# TARGET_KERNEL_CONFIG := <vendor>_<codename>_defconfig
# BOARD_KERNEL_SEPARATED_DTBO := true

# 4. Verified Boot (AVB 2.0) & SELinux Enforcing (Do NOT disable to force compatibility)
BOARD_AVB_ENABLE := true
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += device/bharat/common/sepolicy/private

# 5. Common BHARAT Graphics/HAL Interfaces
TARGET_USES_VULKAN := true
TARGET_SUPPORTS_BLUR := true
