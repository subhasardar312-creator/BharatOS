package com.bharatos.launcher.system.services

import android.Manifest
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.compose.ui.graphics.Color
import com.bharatos.launcher.controlcenter.BharatTileState
import com.bharatos.launcher.controlcenter.ControlCenterRepository
import com.bharatos.launcher.controlcenter.ControlCenterViewModel
import com.bharatos.launcher.core.designsystem.BharatColorTokens
import com.bharatos.launcher.core.designsystem.BharatThemePreset
import com.bharatos.launcher.core.designsystem.BharatThemeResolver
import com.bharatos.launcher.core.hardware.BharatBrightnessController
import com.bharatos.launcher.core.hardware.BharatDisplayState
import com.bharatos.launcher.core.hardware.BharatFlashlightManager
import com.bharatos.launcher.core.hardware.DisplayModeRepository
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.launcher.gestures.BharatGestureAction
import com.bharatos.launcher.launcher.gestures.BharatGestureEngine
import com.bharatos.launcher.launcher.gestures.BharatGestureTrigger
import com.bharatos.launcher.launcher.gestures.GestureDispatchOutcome
import com.bharatos.launcher.system.AiCommandIntent
import com.bharatos.launcher.system.BharatAiCommandEngine
import com.bharatos.launcher.system.BharatAudioEffectsEngine
import com.bharatos.launcher.system.BharatEncryptedVault
import com.bharatos.launcher.system.BharatSystemBridge
import com.bharatos.launcher.system.BharatThemeStudioManager
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.system.LiveMediaAndNotifBus
import com.bharatos.launcher.system.LiveNotificationItem
import com.bharatos.launcher.system.OtaReleaseInfo
import com.bharatos.launcher.system.OtaUpdateManager
import com.bharatos.launcher.system.SavedBharatTheme
import com.bharatos.launcher.system.SystemBridgeStatus
import com.bharatos.launcher.system.WallpaperEngine

/**
 * Architecture v2.0 Part 1 (Layer 5) & Part 13:
 * Explicit Permission & Privilege Boundaries for all 14 Dedicated BHARAT System Services.
 */
enum class BharatPermissionScope {
    PUBLIC_STANDARD,
    RUNTIME_USER_CONSENT,
    SPECIAL_SYSTEM_ACCESS,
    PRIVILEGED_AOSP_ONLY
}

data class BharatServiceDescriptor(
    val serviceId: String,
    val className: String,
    val responsibility: String,
    val permissionBoundary: BharatPermissionScope,
    val requiredAndroidPermissions: List<String>,
    val requiresPrivilegedAosp: Boolean
)

/**
 * Canonical registry of all 14 Layer-5 BHARAT System Services.
 */
object BharatSystemServiceRegistry {
    fun allServices(): List<BharatServiceDescriptor> = listOf(
        BharatServiceDescriptor(
            serviceId = "bharat_theme",
            className = "BharatThemeService",
            responsibility = "Theme presets, Design System tokens, Theme Studio save/import/export",
            permissionBoundary = BharatPermissionScope.PUBLIC_STANDARD,
            requiredAndroidPermissions = emptyList(),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_launcher",
            className = "BharatLauncherService",
            responsibility = "Home screen grid layout, pinned dock ordering, app filtering & repository metrics",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf("android.permission.QUERY_ALL_PACKAGES"),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_control_center",
            className = "BharatControlCenterService",
            responsibility = "Control Center hardware-backed tile state machine & action dispatch",
            permissionBoundary = BharatPermissionScope.RUNTIME_USER_CONSENT,
            requiredAndroidPermissions = listOf(Manifest.permission.BLUETOOTH_CONNECT),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_notification",
            className = "BharatNotificationService",
            responsibility = "Notification listener stream, history archive & dismissal forwarding",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_display",
            className = "BharatDisplayService",
            responsibility = "Authentic Display.supportedModes refresh rates, window & WRITE_SETTINGS brightness",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf(Manifest.permission.WRITE_SETTINGS),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_gesture",
            className = "BharatGestureService",
            responsibility = "Home/edge gesture routing with system-navigation conflict prevention & Accessibility lock gate",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf("android.permission.BIND_ACCESSIBILITY_SERVICE"),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_animation",
            className = "BharatAnimationService",
            responsibility = "Unified spring physics timing, Reduced-Motion accessibility & 60/90/120Hz frame budgets",
            permissionBoundary = BharatPermissionScope.PUBLIC_STANDARD,
            requiredAndroidPermissions = emptyList(),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_battery",
            className = "BharatBatteryService",
            responsibility = "Genuine BatteryManager health/thermal telemetry & hardware sysfs bypass-charge capability check",
            permissionBoundary = BharatPermissionScope.PRIVILEGED_AOSP_ONLY,
            requiredAndroidPermissions = listOf("android.permission.BATTERY_STATS", "android.permission.DEVICE_POWER"),
            requiresPrivilegedAosp = true
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_audio",
            className = "BharatAudioService",
            responsibility = "Per-stream AudioManager volume clamping & Equalizer/BassBoost DSP session attachment",
            permissionBoundary = BharatPermissionScope.RUNTIME_USER_CONSENT,
            requiredAndroidPermissions = listOf(Manifest.permission.MODIFY_AUDIO_SETTINGS),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_security",
            className = "BharatSecurityService",
            responsibility = "AndroidKeyStore AES-256-GCM Password Vault, DeviceAdmin lock & AppLock biometric boundary",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf(Manifest.permission.USE_BIOMETRIC, "android.permission.BIND_DEVICE_ADMIN"),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_update",
            className = "BharatUpdateService",
            responsibility = "Signed OTA manifest parsing, GitHub Release asset download & PackageInstaller flow",
            permissionBoundary = BharatPermissionScope.SPECIAL_SYSTEM_ACCESS,
            requiredAndroidPermissions = listOf(Manifest.permission.INTERNET, Manifest.permission.REQUEST_INSTALL_PACKAGES),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_personalization",
            className = "BharatPersonalizationService",
            responsibility = "Wallpaper normalization, icon scaling/roundness clamping & display profile persistence",
            permissionBoundary = BharatPermissionScope.PUBLIC_STANDARD,
            requiredAndroidPermissions = listOf(Manifest.permission.SET_WALLPAPER),
            requiresPrivilegedAosp = false
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_device",
            className = "BharatDeviceService",
            responsibility = "Verified SoC/ABI/Kernel/Memory metrics, sensor capability audit & privileged-app status check",
            permissionBoundary = BharatPermissionScope.PRIVILEGED_AOSP_ONLY,
            requiredAndroidPermissions = listOf("android.permission.READ_PRIVILEGED_PHONE_STATE"),
            requiresPrivilegedAosp = true
        ),
        BharatServiceDescriptor(
            serviceId = "bharat_ai",
            className = "BharatAIService",
            responsibility = "On-device deterministic NL command classification with confirmation-gated hardware actions",
            permissionBoundary = BharatPermissionScope.PUBLIC_STANDARD,
            requiredAndroidPermissions = emptyList(),
            requiresPrivilegedAosp = false
        )
    )
}

// 1. BharatThemeService
class BharatThemeService(private val context: Context) {
    fun resolveDesignTokens(
        preset: BharatThemePreset,
        customAccentHex: Long = 0xFFFF9933,
        highContrast: Boolean = false
    ): BharatColorTokens = BharatThemeResolver.resolveTokens(preset, Color(customAccentHex), highContrast)

    fun saveUserTheme(name: String, config: LauncherConfig): SavedBharatTheme =
        BharatThemeStudioManager.saveFromConfig(context, name, config)

    fun listSavedThemes(): List<SavedBharatTheme> = BharatThemeStudioManager.listThemes(context)
    fun exportTheme(theme: SavedBharatTheme): String = BharatThemeStudioManager.exportThemeJson(theme)
    fun importTheme(rawJson: String): SavedBharatTheme? = BharatThemeStudioManager.importThemeJson(context, rawJson)
}

// 2. BharatLauncherService
class BharatLauncherService {
    fun validateGridColumns(columns: Int): Int = columns.coerceIn(4, 6)
    fun validateIconSizeDp(sizeDp: Int): Int = sizeDp.coerceIn(38, 72)
    fun filterVisiblePackages(allPackages: List<String>, hiddenPackages: Set<String>): List<String> =
        allPackages.filterNot { it in hiddenPackages }
}

// 3. BharatControlCenterService
class BharatControlCenterService(
    private val context: Context,
    private val flashlightManager: BharatFlashlightManager,
    private val displayModeRepository: DisplayModeRepository
) {
    private val repository = ControlCenterRepository(context, flashlightManager, displayModeRepository)

    suspend fun snapshotAllTiles(): List<BharatTileState> =
        ControlCenterViewModel.DEFAULT_CONTROL_TILES.map { repository.getTileState(it) }

    suspend fun toggleTile(tileId: String): Result<Unit> = repository.executeAction(tileId)
}

// 4. BharatNotificationService
class BharatNotificationService(private val context: Context) {
    fun isAccessGranted(): Boolean = LiveMediaAndNotifBus.isListenerEnabled(context)
    fun currentNotifications(): List<LiveNotificationItem> = LiveMediaAndNotifBus.notifications.value
    fun notificationHistory(): List<LiveNotificationItem> = LiveMediaAndNotifBus.notificationHistory.value
    fun dismiss(key: String): Boolean = LiveMediaAndNotifBus.dismissNotification(key)
    fun clearAllClearable(): Boolean = LiveMediaAndNotifBus.clearAllActive()
}

// 5. BharatDisplayService
class BharatDisplayService(
    private val context: Context,
    private val displayModeRepository: DisplayModeRepository
) {
    fun readDisplayState(preferredHz: Int = 0): BharatDisplayState =
        displayModeRepository.readCurrentState(preferredHz)

    fun applyRefreshPreference(activity: Activity, preferredHz: Int): Result<BharatDisplayState> =
        displayModeRepository.applyPreferredRefreshRate(activity, preferredHz)

    fun applyWindowBrightness(activity: Activity, value: Float) =
        BharatBrightnessController.updateWindowBrightness(activity.window, value)

    fun applySystemBrightness(value: Float): Result<Unit> =
        BharatBrightnessController.updateSystemBrightness(context, value)

    fun canWriteSystemSettings(): Boolean = BharatSystemBridge.canWriteSettings(context)
}

// 6. BharatGestureService
class BharatGestureService(private val context: Context? = null) {
    fun resolveGesture(trigger: BharatGestureTrigger, config: LauncherConfig): GestureDispatchOutcome {
        val accessibilityReady = context?.let { BharatSystemBridge.readStatus(it).accessibilityActive } ?: false
        return BharatGestureEngine.resolveAction(trigger, config, accessibilityReady)
    }

    fun isSafeFromSystemNavigation(trigger: BharatGestureTrigger, edgeInsetFraction: Float): Boolean =
        BharatGestureEngine.isSafeFromSystemNavigation(trigger, edgeInsetFraction)
}

// 7. BharatAnimationService
data class BharatAnimationBudget(
    val durationScale: Float,
    val appOpenMs: Int,
    val folderScaleStiffness: Float,
    val dampingRatio: Float,
    val reducedMotionActive: Boolean
)

class BharatAnimationService {
    fun computeAnimationBudget(userScale: Float, reducedMotion: Boolean): BharatAnimationBudget {
        if (reducedMotion) {
            return BharatAnimationBudget(
                durationScale = 0f,
                appOpenMs = 0,
                folderScaleStiffness = 10_000f,
                dampingRatio = 1.0f,
                reducedMotionActive = true
            )
        }
        val clamped = userScale.coerceIn(0.4f, 1.8f)
        return BharatAnimationBudget(
            durationScale = clamped,
            appOpenMs = (320 * clamped).toInt().coerceIn(120, 600),
            folderScaleStiffness = (420f / clamped).coerceIn(220f, 850f),
            dampingRatio = 0.84f,
            reducedMotionActive = false
        )
    }
}

// 8. BharatBatteryService
data class BharatBatteryReport(
    val levelPct: Int,
    val isCharging: Boolean,
    val watts: Float,
    val tempC: Float,
    val healthLabelEn: String,
    val thermalStatusLabel: String,
    val bypassChargingSupported: Boolean
)

class BharatBatteryService(private val context: Context) {
    fun readBatteryReport(metrics: DeviceMetrics = DeviceSystemHelper.readMetrics(context)): BharatBatteryReport =
        BharatBatteryReport(
            levelPct = metrics.batteryPct,
            isCharging = metrics.isCharging,
            watts = metrics.chargingWatts,
            tempC = metrics.batteryTempC,
            healthLabelEn = metrics.batteryHealthEn,
            thermalStatusLabel = metrics.thermalStatusLabel,
            bypassChargingSupported = BharatSystemBridge.isBypassChargingSupported()
        )
}

// 9. BharatAudioService
class BharatAudioService(private val context: Context) {
    fun clampVolumeFraction(fraction: Float): Float = Companion.clampVolumeFraction(fraction)

    fun setStreamVolumeFraction(streamType: Int, fraction: Float): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val target = (clampVolumeFraction(fraction) * max).toInt().coerceIn(0, max)
            am.setStreamVolume(streamType, target, 0)
            true
        }.getOrDefault(false)
    }

    fun presetNames(): List<String> = BharatAudioEffectsEngine.getPresetNames()
    fun isHardwareDspAttached(): Boolean = BharatAudioEffectsEngine.isAttached

    companion object {
        fun clampVolumeFraction(fraction: Float): Float = fraction.coerceIn(0f, 1f)
    }
}

// 10. BharatSecurityService
class BharatSecurityService(private val context: Context) {
    fun isHardwareVaultAvailable(): Boolean = BharatEncryptedVault.isEncryptionAvailable()
    fun readBridgeStatus(): SystemBridgeStatus = BharatSystemBridge.readStatus(context)
    fun securityBoundarySummary(): String =
        "App-scoped SELinux Sandbox (${Build.VERSION.RELEASE} API ${Build.VERSION.SDK_INT}); KeyStore TEE=${isHardwareVaultAvailable()}"
}

// 11. BharatUpdateService
class BharatUpdateService(private val context: Context) {
    fun currentVersionCode(): Int = OtaUpdateManager.currentVersionCode(context)
    fun currentVersionName(): String = OtaUpdateManager.currentVersionName(context)
    fun canSilentInstall(): Boolean = OtaUpdateManager.canSilentInstallPackages(context)
    fun parseManifest(rawJson: String, localCode: Int = currentVersionCode()): Result<OtaReleaseInfo> =
        OtaUpdateManager.parseManifestJson(rawJson, localCode)
}

// 12. BharatPersonalizationService
class BharatPersonalizationService {
    fun normalizeWallpaper(id: String): String = WallpaperEngine.normalizeId(id)
    fun clampFontScale(scale: Float): Float = scale.coerceIn(0.85f, 1.25f)
    fun clampCornerRadiusDp(dp: Int): Int = dp.coerceIn(4, 28)
    fun clampGlassOpacity(alpha: Float): Float = alpha.coerceIn(0.14f, 0.85f)
}

// 13. BharatDeviceService
data class BharatDeviceIdentity(
    val model: String,
    val socHardware: String,
    val cpuAbi: String,
    val cpuCores: Int,
    val kernelVersion: String,
    val isPrivilegedSystemApp: Boolean
)

class BharatDeviceService(private val context: Context) {
    fun readDeviceIdentity(): BharatDeviceIdentity {
        val m = DeviceSystemHelper.readMetrics(context)
        return BharatDeviceIdentity(
            model = m.deviceModel,
            socHardware = m.hardwareName,
            cpuAbi = m.cpuAbi,
            cpuCores = m.cpuCores,
            kernelVersion = m.kernelVersion,
            isPrivilegedSystemApp = m.isPrivilegedSystemApp
        )
    }
}

// 14. BharatAIService
class BharatAIService {
    fun interpretCommand(input: String, installedApps: List<Pair<String, String>> = emptyList()): AiCommandIntent =
        BharatAiCommandEngine.parse(input, installedApps)

    fun requiresUserConfirmation(intent: AiCommandIntent): Boolean = when (intent) {
        is AiCommandIntent.ConfirmTorch,
        is AiCommandIntent.ConfirmBluetooth,
        is AiCommandIntent.ConfirmLockScreen,
        is AiCommandIntent.ConfirmDnd -> true
        else -> false
    }
}

/**
 * Pure Kotlin validation helper exported for unit testing all 14 Layer-5 service contracts.
 */
object BharatGestureActionBridge {
    fun toAction(index: Int): BharatGestureAction = BharatGestureEngine.fromTopSwipeIndex(index)
}
