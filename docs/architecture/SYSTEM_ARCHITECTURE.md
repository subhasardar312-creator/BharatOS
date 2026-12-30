# BHARAT OS — System Architecture (Developer Spec v2.0)

## 1. Seven-Layer OS Architecture
BHARAT OS (`v3.1.0-Kranti1857`, Build 22) organizes both the AOSP ROM tree (`aosp-rom/`) and the Android Kotlin/Compose system workspace (`app/src/main/java/com/bharatos/launcher/`) into seven explicit architectural layers:

| Layer | Responsibility | Implementation Anchor |
| :--- | :--- | :--- |
| **Layer 1: Hardware** | SoC, Display panel, Camera flash, Battery, Sensors, Audio DSP | Physical Device Hardware |
| **Layer 2: Kernel & Drivers** | Linux Kernel, thermal/power sysfs, touch & display drivers | Device Vendor Kernel + AOSP Tree |
| **Layer 3: HAL** | Camera2 HAL, Display HAL, Audio FX HAL, Biometrics HAL | Standard Android HAL Interfaces |
| **Layer 4: Android System Framework** | `ActivityManager`, `DisplayManager`, `CameraManager`, `MediaProjectionManager`, `AudioManager`, `NotificationListenerService` | Android SDK 26–35 Framework |
| **Layer 5: BHARAT System Services** | 14 modular services with explicit `BharatPermissionScope` contracts | [`BharatSystemServices.kt`](app/src/main/java/com/bharatos/launcher/system/services/BharatSystemServices.kt) |
| **Layer 6: User Interface** | Launcher, Control Center, Notification Center, Lock Screen, Settings (25 categories), Theme Studio | [`MainActivity.kt`](app/src/main/java/com/bharatos/launcher/MainActivity.kt), [`IosControlCenter.kt`](app/src/main/java/com/bharatos/launcher/ui/components/IosControlCenter.kt) |
| **Layer 7: System Applications** | 24 self-contained first-party Bharat apps sharing `BharatDesignSystem` | [`BharatNativeAppRouter.kt`](app/src/main/java/com/bharatos/launcher/ui/apps/BharatNativeAppRouter.kt) |

## 2. Workspace Package Structure
- `core/designsystem/`: `BharatDesignSystem.kt` (color/spacing/radius/typography tokens + 9 presets) and `BharatComponents.kt` (17 reusable Compose UI primitives).
- `core/hardware/`: Hardware single-source-of-truth controllers:
  - `BharatBrightnessController.kt` (App window vs `WRITE_SETTINGS` system brightness separation)
  - `BharatFlashlightManager.kt` (`CameraManager.TorchCallback` live state flow + API 33+ strength levels)
  - `DisplayModeRepository.kt` (`DisplayManager.DisplayListener` + genuine `Display.supportedModes`)
  - `BharatScreenRecorder.kt` (`BharatScreenRecorderService` foreground service + `MediaProjection` consent workflow + `BharatScreenRecordingBus`)
- `controlcenter/`: `ControlCenterArchitecture.kt` (`BharatTileStatus` state machine, `BharatSystemActions`, `SystemActionDispatcher`, `ControlCenterRepository`, `ControlCenterViewModel`).
- `launcher/gestures/`: `BharatGestureEngine.kt` (gesture triggers, actions, Accessibility boundary, OS nav exclusion guardrails).
- `system/services/`: `BharatSystemServices.kt` (14 Layer-5 services + `BharatSystemServiceRegistry`).
- `ui/`: Home widgets, Control Center, Notification Center, Lock Screen, Theme Studio, Kranti 1857 boot/welcome UX, 25 Settings modules, and 24 first-party apps.
