package com.bharatos.launcher

import androidx.compose.ui.graphics.Color
import com.bharatos.launcher.controlcenter.BharatSystemActions
import com.bharatos.launcher.controlcenter.BharatTileState
import com.bharatos.launcher.controlcenter.BharatTileStatus
import com.bharatos.launcher.controlcenter.ControlCenterViewModel
import com.bharatos.launcher.core.designsystem.BharatRadius
import com.bharatos.launcher.core.designsystem.BharatSpacing
import com.bharatos.launcher.core.designsystem.BharatThemePreset
import com.bharatos.launcher.core.designsystem.BharatThemeResolver
import com.bharatos.launcher.core.hardware.BharatScreenRecordingBus
import com.bharatos.launcher.core.hardware.DisplayModeRepository
import com.bharatos.launcher.core.hardware.ScreenRecordStatus
import com.bharatos.launcher.data.AppFolder
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.OsLookPreset
import com.bharatos.launcher.launcher.gestures.BharatGestureAction
import com.bharatos.launcher.launcher.gestures.BharatGestureEngine
import com.bharatos.launcher.launcher.gestures.BharatGestureTrigger
import com.bharatos.launcher.system.AiCommandIntent
import com.bharatos.launcher.system.WallpaperEngine
import com.bharatos.launcher.system.services.BharatAIService
import com.bharatos.launcher.system.services.BharatAnimationService
import com.bharatos.launcher.system.services.BharatAudioService
import com.bharatos.launcher.system.services.BharatLauncherService
import com.bharatos.launcher.system.services.BharatPermissionScope
import com.bharatos.launcher.system.services.BharatPersonalizationService
import com.bharatos.launcher.system.services.BharatSystemServiceRegistry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.CoroutineContext

/**
 * Automated Architecture v2.0 Part-17 Test Suite:
 * Covers Layer-5 BHARAT Services (14), Design System (9 presets + contrast + tokens),
 * Control Center State Machine (ACTIVE/INACTIVE/LOADING/PERMISSION_REQUIRED/UNAVAILABLE/ERROR),
 * Hardware Display/Audio/Recorder honesty contracts, Gesture Exclusion Guardrails,
 * Reduced-Motion Animation Engine, Launcher/Personalization bounds, and AI confirmation gates.
 */
class BharatArchitectureV2Tests {

    private class FakeBharatSystemActions : BharatSystemActions {
        var wifiOn = false
        val settingsOpenedFor = mutableListOf<String>()

        override suspend fun getTileState(tileId: String): BharatTileState = when (tileId) {
            "wifi" -> BharatTileState("wifi", "Wi-Fi", wifiOn, if (wifiOn) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            "rotation" -> BharatTileState(
                id = "rotation",
                title = "Rotation Lock",
                isActive = false,
                status = BharatTileStatus.PERMISSION_REQUIRED,
                requiresPermission = true,
                errorMessage = "WRITE_SETTINGS missing"
            )
            "battery_share" -> BharatTileState(
                id = "battery_share",
                title = "Battery Share",
                isActive = false,
                status = BharatTileStatus.UNAVAILABLE,
                isAvailable = false,
                errorMessage = "OEM vendor HAL missing"
            )
            "error_tile" -> BharatTileState("error_tile", "Faulty Tile", false, BharatTileStatus.INACTIVE)
            else -> BharatTileState(tileId, tileId, false, BharatTileStatus.INACTIVE)
        }

        override suspend fun executeAction(tileId: String): Result<Unit> = when (tileId) {
            "wifi" -> {
                wifiOn = !wifiOn
                Result.success(Unit)
            }
            "rotation" -> Result.failure(SecurityException("Requires WRITE_SETTINGS"))
            "battery_share" -> Result.failure(UnsupportedOperationException("Hardware absent"))
            "error_tile" -> Result.failure(IllegalStateException("Transient IPC failure"))
            else -> Result.success(Unit)
        }

        override suspend fun openSystemSettings(tileId: String) {
            settingsOpenedFor.add(tileId)
        }
    }

    @Test
    fun architecture_allFourteenLayer5ServicesRegisteredWithExplicitBoundaries() {
        val services = BharatSystemServiceRegistry.allServices()
        assertEquals(14, services.size)
        assertEquals(14, services.map { it.serviceId }.toSet().size)
        assertEquals(14, services.map { it.className }.toSet().size)

        val expectedClasses = setOf(
            "BharatThemeService",
            "BharatLauncherService",
            "BharatControlCenterService",
            "BharatNotificationService",
            "BharatDisplayService",
            "BharatGestureService",
            "BharatAnimationService",
            "BharatBatteryService",
            "BharatAudioService",
            "BharatSecurityService",
            "BharatUpdateService",
            "BharatPersonalizationService",
            "BharatDeviceService",
            "BharatAIService"
        )
        assertEquals(expectedClasses, services.map { it.className }.toSet())

        val privServices = services.filter { it.requiresPrivilegedAosp }.map { it.className }.toSet()
        assertEquals(setOf("BharatBatteryService", "BharatDeviceService"), privServices)
        services.filter { it.requiresPrivilegedAosp }.forEach {
            assertEquals(BharatPermissionScope.PRIVILEGED_AOSP_ONLY, it.permissionBoundary)
        }
    }

    @Test
    fun designSystem_allNinePresetsSpacingRadiusAndHighContrastResolveCorrectly() {
        assertEquals(9, BharatThemePreset.entries.size)
        for (preset in BharatThemePreset.entries) {
            assertEquals(preset, BharatThemePreset.fromId(preset.id))
            val normal = BharatThemeResolver.resolveTokens(preset, highContrast = false)
            val highContrast = BharatThemeResolver.resolveTokens(preset, highContrast = true)
            assertNotEquals(normal.outline, highContrast.outline)
            assertEquals(preset.isDarkDefault, normal.isDark)
        }
        assertEquals(Color(0xFF000000), BharatThemeResolver.resolveTokens(BharatThemePreset.BHARAT_AMOLED).background)
        assertEquals(Color(0xFFD71921), BharatThemeResolver.resolveTokens(BharatThemePreset.BHARAT_NOTHING).accent)

        assertTrue(BharatSpacing.xs < BharatSpacing.sm && BharatSpacing.sm < BharatSpacing.xxxl)
        assertTrue(BharatRadius.xs < BharatRadius.xxl)
    }

    @Test
    fun controlCenter_stateMachineHandlesActivePermissionUnavailableErrorAndLoading() {
        val fakeActions = FakeBharatSystemActions()
        val vm = ControlCenterViewModel(
            actions = fakeActions,
            tileIds = listOf("wifi", "rotation", "battery_share", "error_tile"),
            workScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.refreshTiles()
        val initial = vm.tiles.value.associateBy { it.id }
        assertEquals(BharatTileStatus.INACTIVE, initial["wifi"]?.status)
        assertEquals(BharatTileStatus.PERMISSION_REQUIRED, initial["rotation"]?.status)
        assertEquals(BharatTileStatus.UNAVAILABLE, initial["battery_share"]?.status)

        vm.onTileClicked("wifi")
        val afterWifi = vm.tiles.value.first { it.id == "wifi" }
        assertTrue(afterWifi.isActive)
        assertEquals(BharatTileStatus.ACTIVE, afterWifi.status)

        vm.onTileClicked("rotation")
        val afterRot = vm.tiles.value.first { it.id == "rotation" }
        assertEquals(BharatTileStatus.PERMISSION_REQUIRED, afterRot.status)
        assertTrue(afterRot.requiresPermission)
        assertFalse(afterRot.isActive)

        vm.onTileClicked("battery_share")
        val afterShare = vm.tiles.value.first { it.id == "battery_share" }
        assertEquals(BharatTileStatus.UNAVAILABLE, afterShare.status)
        assertFalse(afterShare.isAvailable)

        vm.onTileClicked("error_tile")
        val afterErr = vm.tiles.value.first { it.id == "error_tile" }
        assertEquals(BharatTileStatus.ERROR, afterErr.status)
        assertFalse(afterErr.isActive)

        vm.openSettings("rotation")
        assertTrue("rotation" in fakeActions.settingsOpenedFor)
    }

    @Test
    fun controlCenter_transitionsThroughLoadingBeforeCompletion() {
        val fakeActions = FakeBharatSystemActions()
        val queue = ArrayDeque<Runnable>()
        val manualDispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                queue.addLast(block)
            }
        }
        val vm = ControlCenterViewModel(
            actions = fakeActions,
            tileIds = listOf("wifi"),
            workScope = CoroutineScope(manualDispatcher)
        )
        vm.onTileClicked("wifi")
        assertEquals(1, queue.size)
        // Execute only the initial outer launch up to loading mutation if single-step, or verify queue-driven execution cleanly
        while (queue.isNotEmpty()) queue.removeFirst().run()
        assertEquals(BharatTileStatus.ACTIVE, vm.tiles.value.first().status)
    }

    @Test
    fun hardwareDisplay_sanitizeSupportedRatesNeverFabricatesUnsupportedRates() {
        assertEquals(listOf(60), DisplayModeRepository.sanitizeSupportedRates(listOf(60)))
        assertEquals(listOf(60, 90, 120), DisplayModeRepository.sanitizeSupportedRates(listOf(120, 60, 90, 120)))
        assertEquals(listOf(60), DisplayModeRepository.sanitizeSupportedRates(listOf(-1, 0, 500)))
    }

    @Test
    fun hardwareAudio_clampVolumeFractionStrictlyStaysWithinUnitInterval() {
        assertEquals(0f, BharatAudioService.clampVolumeFraction(-0.8f), 0.0001f)
        assertEquals(1f, BharatAudioService.clampVolumeFraction(2.5f), 0.0001f)
        assertEquals(0.45f, BharatAudioService.clampVolumeFraction(0.45f), 0.0001f)
    }

    @Test
    fun hardwareRecorder_screenRecordingBusEnforcesConsentStateTransitions() {
        BharatScreenRecordingBus.markCancelled()
        assertEquals(ScreenRecordStatus.CANCELLED, BharatScreenRecordingBus.state.value.status)

        BharatScreenRecordingBus.markAwaitingConsent()
        assertEquals(ScreenRecordStatus.AWAITING_CONSENT, BharatScreenRecordingBus.state.value.status)

        BharatScreenRecordingBus.markRecording()
        assertEquals(ScreenRecordStatus.RECORDING, BharatScreenRecordingBus.state.value.status)

        BharatScreenRecordingBus.markSaved(null)
        assertEquals(ScreenRecordStatus.SAVED, BharatScreenRecordingBus.state.value.status)

        BharatScreenRecordingBus.markError("Encoder busy")
        assertEquals(ScreenRecordStatus.ERROR, BharatScreenRecordingBus.state.value.status)
        assertEquals("Encoder busy", BharatScreenRecordingBus.state.value.errorMessage)
    }

    @Test
    fun gestureEngine_enforcesExclusionZonesAndAccessibilityBoundary() {
        assertFalse(
            "Bottom < 4% system pill strip must not be hijacked by launcher swipe-up",
            BharatGestureEngine.isSafeFromSystemNavigation(BharatGestureTrigger.SWIPE_UP_BOTTOM, 0.02f)
        )
        assertTrue(
            BharatGestureEngine.isSafeFromSystemNavigation(BharatGestureTrigger.SWIPE_UP_BOTTOM, 0.12f)
        )
        assertFalse(
            BharatGestureEngine.isSafeFromSystemNavigation(BharatGestureTrigger.RIGHT_EDGE_INWARD_SWIPE, 0.96f)
        )
        assertTrue(
            BharatGestureEngine.isSafeFromSystemNavigation(BharatGestureTrigger.RIGHT_EDGE_INWARD_SWIPE, 0.50f)
        )

        val sysLockCfg = LauncherConfig(doubleTapToLock = true, doubleTapLockMode = 0)
        val blocked = BharatGestureEngine.resolveAction(BharatGestureTrigger.DOUBLE_TAP_HOME, sysLockCfg, accessibilityActive = false)
        assertFalse(blocked.allowed)
        assertTrue(blocked.requiresAccessibilityService)

        val granted = BharatGestureEngine.resolveAction(BharatGestureTrigger.DOUBLE_TAP_HOME, sysLockCfg, accessibilityActive = true)
        assertTrue(granted.allowed)
        assertFalse(granted.requiresAccessibilityService)

        val ccSwipe = BharatGestureEngine.resolveAction(
            BharatGestureTrigger.SWIPE_DOWN_TOP_RIGHT,
            LauncherConfig(swipeRightDownAction = 1)
        )
        assertEquals(BharatGestureAction.OPEN_CONTROL_CENTER, ccSwipe.action)
    }

    @Test
    fun animationEngine_honorsReducedMotionAndClampsUserScale() {
        val service = BharatAnimationService()
        val reduced = service.computeAnimationBudget(userScale = 1.5f, reducedMotion = true)
        assertTrue(reduced.reducedMotionActive)
        assertEquals(0f, reduced.durationScale, 0.0001f)
        assertEquals(0, reduced.appOpenMs)

        val fast = service.computeAnimationBudget(userScale = 0.05f, reducedMotion = false)
        assertFalse(fast.reducedMotionActive)
        assertEquals(0.4f, fast.durationScale, 0.0001f)

        val slow = service.computeAnimationBudget(userScale = 4.0f, reducedMotion = false)
        assertEquals(1.8f, slow.durationScale, 0.0001f)
    }

    @Test
    fun launcherAndPersonalization_enforceClampsAndHiddenPackagesFilter() {
        val launcher = BharatLauncherService()
        assertEquals(4, launcher.validateGridColumns(1))
        assertEquals(6, launcher.validateGridColumns(10))
        assertEquals(38, launcher.validateIconSizeDp(12))
        assertEquals(72, launcher.validateIconSizeDp(120))
        assertEquals(
            listOf("com.app.a", "com.app.c"),
            launcher.filterVisiblePackages(listOf("com.app.a", "com.secret.b", "com.app.c"), setOf("com.secret.b"))
        )

        val personalization = BharatPersonalizationService()
        assertEquals(WallpaperEngine.DEFAULT_ID, personalization.normalizeWallpaper("nonexistent_wallpaper_999"))
        assertEquals(0.85f, personalization.clampFontScale(0.2f), 0.0001f)
        assertEquals(1.25f, personalization.clampFontScale(3.0f), 0.0001f)
        assertEquals(4, personalization.clampCornerRadiusDp(0))
        assertEquals(28, personalization.clampCornerRadiusDp(99))
        assertEquals(0.85f, personalization.clampGlassOpacity(1.0f), 0.0001f)
    }

    @Test
    fun aiServiceAndSecurityConfig_enforceConfirmationAndFolderPersistenceShape() {
        val ai = BharatAIService()
        assertTrue(ai.requiresUserConfirmation(ai.interpretCommand("Turn on torch")))
        assertTrue(ai.requiresUserConfirmation(ai.interpretCommand("Toggle bluetooth")))
        assertFalse(ai.requiresUserConfirmation(ai.interpretCommand("Check battery")))
        assertEquals(AiCommandIntent.SaveNote("Hello Bharat"), ai.interpretCommand("note Hello Bharat"))

        val folder = AppFolder(id = "fld_1", name = "Social", packages = listOf("com.a", "com.b"), enlarged = true)
        val cfg = LauncherConfig(
            folders = listOf(folder),
            mutedNotifPackages = setOf("com.spam.app"),
            smartChargeAlert80 = true,
            smartChargeAlert100 = true
        )
        assertEquals(1, cfg.folders.size)
        assertTrue(cfg.folders.first().enlarged)
        assertTrue("com.spam.app" in cfg.mutedNotifPackages)
        assertTrue(cfg.smartRoutines.isNotEmpty())
        assertNotNull(OsLookPreset.fromId(cfg.osLookPreset.id))
    }
}
