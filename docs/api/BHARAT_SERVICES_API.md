# BHARAT OS — Layer-5 Services, Control Center & Hardware APIs

## 1. Layer-5 BHARAT System Services (`system/services/BharatSystemServices.kt`)
Registered in `BharatSystemServiceRegistry.allServices()` (14 services total):
1. `BharatThemeService`: Resolves `BharatColorTokens` presets and delegates save/list/export/import to `BharatThemeStudioManager`.
2. `BharatLauncherService`: Validates Home grid columns (`4..6`), icon size (`38..72dp`), and hidden package filtering.
3. `BharatControlCenterService`: Snapshots and dispatches hardware tiles via `ControlCenterRepository`.
4. `BharatNotificationService`: Queries notification listener grant status, active queue, history, `dismiss()`, and `clearAllClearable()`.
5. `BharatDisplayService`: Exposes authentic display refresh rates (`DisplayModeRepository`), window/system brightness (`BharatBrightnessController`), and `canWriteSystemSettings()`.
6. `BharatGestureService`: Routes `BharatGestureTrigger` inputs through `BharatGestureEngine` and system-navigation exclusion checks.
7. `BharatAnimationService`: Produces `BharatAnimationBudget` timings and enforces zero-duration transitions when `reducedMotion = true`.
8. `BharatBatteryService`: Produces `BharatBatteryReport` telemetry and checks hardware sysfs bypass charging availability.
9. `BharatAudioService`: Clamps audio fractions (`0f..1f`), adjusts streams via `AudioManager`, and inspects `BharatAudioEffectsEngine`.
10. `BharatSecurityService`: Audits `AndroidKeyStore` AES-256-GCM availability and special-access bridge status.
11. `BharatUpdateService`: Delegates signed OTA JSON manifest parsing, version checks, and `PackageInstaller` permission queries to `OtaUpdateManager`.
12. `BharatPersonalizationService`: Normalizes wallpapers and clamps font scale (`0.85f..1.25f`), icon corner radius (`4..28dp`), and glass opacity (`0.14f..0.85f`).
13. `BharatDeviceService`: Exposes verified SoC, CPU ABI, core count, kernel string, and `isPrivilegedSystemApp`.
14. `BharatAIService`: Parses natural-language commands via `BharatAiCommandEngine` and identifies confirmation-gated intents (`ConfirmTorch`, `ConfirmBluetooth`, `ConfirmLockScreen`, `ConfirmDnd`).

## 2. Control Center State Machine (`controlcenter/ControlCenterArchitecture.kt`)
- `BharatTileStatus`: `INACTIVE`, `ACTIVE`, `LOADING`, `UNAVAILABLE`, `PERMISSION_REQUIRED`, `ERROR`
- `BharatTileState`: `id`, `title`, `isActive`, `status`, `isLoading`, `isAvailable`, `requiresPermission`, `errorMessage`
- `BharatSystemActions`: `getTileState(tileId)`, `executeAction(tileId): Result<Unit>`, `openSystemSettings(tileId)`
- `ControlCenterViewModel`: manages `tiles: StateFlow<List<BharatTileState>>` with `refreshTiles()`, `onTileClicked(tileId)`, `openSettings(tileId)`

## 3. Core Hardware Controllers (`core/hardware/`)
- `BharatBrightnessController`: `updateWindowBrightness(window, value)`, `readSystemBrightness(context)`, `updateSystemBrightness(context, fraction)`, `isAutoBrightnessEnabled(context)`, `setAutoBrightness(context, enabled)`
- `BharatFlashlightManager`: registers `CameraManager.TorchCallback`, exposes `torchEnabled: StateFlow<Boolean>`, `hasFlashHardware: Boolean`, `setFlashlight(enabled, strengthLevel)`
- `DisplayModeRepository`: registers `DisplayManager.DisplayListener`, exposes `state: StateFlow<BharatDisplayState>`, `applyPreferredRefreshRate(activity, preferredHz)`, `sanitizeSupportedRates(reportedRates)`
- `BharatScreenRecordingBus` & `BharatScreenRecorderService`: manages `ScreenRecordStatus` (`IDLE`, `AWAITING_CONSENT`, `RECORDING`, `SAVED`, `CANCELLED`, `ERROR`) and MP4 MediaRecorder output in `Movies/BharatOS`.
