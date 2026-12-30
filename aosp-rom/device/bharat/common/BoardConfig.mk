#
# Bharat OS 2.0 • Tiranga Edition — Common AOSP Board Configuration
# Architecture: ARM64-v8a | Dynamic A/B Seamless Partitions | SELinux Enforcing | Vulkan/Skia 120Hz
#

# 1. CPU Architecture (ARM64-v8a primary, ARMv7-A 32-bit compatibility ABI)
TARGET_ARCH := arm64
TARGET_ARCH_VARIANT := armv8-a
TARGET_CPU_ABI := arm64-v8a
TARGET_CPU_VARIANT := generic

TARGET_2ND_ARCH := arm
TARGET_2ND_ARCH_VARIANT := armv8-a
TARGET_2ND_CPU_ABI := armeabi-v7a
TARGET_2ND_CPU_ABI2 := armeabi
TARGET_2ND_CPU_VARIANT := generic

# 2. Seamless A/B Dynamic Partitions (boot, dtbo, recovery, system, vendor, product, system_ext)
AB_OTA_UPDATER := true
AB_OTA_PARTITIONS += \
    boot \
    dtbo \
    product \
    system \
    system_ext \
    vendor \
    vbmeta \
    vbmeta_system

BOARD_USES_METADATA_PARTITION := true
BOARD_BUILD_SYSTEM_ROOT_IMAGE := false
BOARD_SUPER_PARTITION_SIZE := 9126805504
BOARD_SUPER_PARTITION_GROUPS := bharat_dynamic_partitions
BOARD_BHARAT_DYNAMIC_PARTITIONS_SIZE := 9122611200
BOARD_BHARAT_DYNAMIC_PARTITIONS_PARTITION_LIST := \
    system \
    system_ext \
    product \
    vendor

# Filesystem & Compression (EROFS read-only for ultra-fast 120Hz app cold launch + F2FS userdata)
BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := erofs
BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE := erofs
BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE := erofs
BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE := erofs
BOARD_USERDATAIMAGE_FILE_SYSTEM_TYPE := f2fs
TARGET_USERIMAGES_USE_F2FS := true
TARGET_USERIMAGES_USE_EXT4 := true
BOARD_EROFS_COMPRESSOR := lz4

# 3. Boot Image & Bharat Recovery
BOARD_BOOT_HEADER_VERSION := 4
BOARD_MKBOOTIMG_ARGS += --header_version $(BOARD_BOOT_HEADER_VERSION)
TARGET_NO_RECOVERY := false
BOARD_USES_RECOVERY_AS_BOOT := false
TARGET_RECOVERY_FSTAB := device/bharat/common/recovery/bharat_recovery.fstab
TARGET_RECOVERY_PIXEL_FORMAT := RGBX_8888

# 4. Android Verified Boot (AVB 2.0) & SELinux Enforcing
BOARD_AVB_ENABLE := true
BOARD_AVB_MAKE_VBMETA_IMAGE_ARGS += --flags 3
BOARD_AVB_VBMETA_SYSTEM := system system_ext product
BOARD_AVB_VBMETA_SYSTEM_KEY_PATH := external/avb/test/data/testkey_rsa2048.pem
BOARD_AVB_VBMETA_SYSTEM_ALGORITHM := SHA256_RSA2048
BOARD_AVB_VBMETA_SYSTEM_ROLLBACK_INDEX := $(PLATFORM_SECURITY_PATCH_TIMESTAMP)
BOARD_AVB_VBMETA_SYSTEM_ROLLBACK_INDEX_LOCATION := 1

SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += device/bharat/common/sepolicy/private

# 5. Graphics, SurfaceFlinger 120Hz/144Hz Pipeline & Real-Time Hardware Blur (RenderEngine)
TARGET_USES_VULKAN := true
USE_OPENGL_RENDERER := true
NUM_FRAMEBUFFER_SURFACE_BUFFERS := 3
TARGET_SURFACEFLINGER_UDFPS_LIB := //hardware/bharat:libudfps_extension.bharat
SF_START_GRAPHICS_ALLOCATOR_SERVICE := true
TARGET_SUPPORTS_BLUR := true
