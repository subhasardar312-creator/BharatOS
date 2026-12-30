# BHARAT OS — Permissions & AOSP Privilege Boundaries

BHARAT OS strictly enforces honest hardware reporting and never fabricates unsupported capabilities or simulates system toggles.

## Permission Scopes (`BharatPermissionScope`)
Defined in `com.bharatos.launcher.system.services.BharatSystemServices`:

| Scope | Description | Examples |
| :--- | :--- | :--- |
| `PUBLIC_STANDARD` | Works strictly within app/launcher scope without special grants | `BharatThemeService`, `BharatAnimationService`, `BharatPersonalizationService`, `BharatAIService` |
| `RUNTIME_USER_CONSENT` | Requires runtime Android permissions or explicit user consent dialogs | `BLUETOOTH_CONNECT`, `MODIFY_AUDIO_SETTINGS`, `MediaProjection` capture prompt (`BharatScreenRecorderService`) |
| `SPECIAL_SYSTEM_ACCESS` | Requires user-enabled system settings grants | `WRITE_SETTINGS` (system brightness / rotation lock), `BIND_NOTIFICATION_LISTENER_SERVICE`, `BIND_ACCESSIBILITY_SERVICE`, `BIND_DEVICE_ADMIN`, `REQUEST_INSTALL_PACKAGES` |
| `PRIVILEGED_AOSP_ONLY` | Requires AOSP platform signature / `/system/priv-app` + OEM HAL | `BATTERY_STATS`, `DEVICE_POWER`, `READ_PRIVILEGED_PHONE_STATE`, reverse wireless charging (`battery_share`), sysfs bypass-charging nodes |

## Honest Degradation Guarantees
1. **Brightness Control (`BharatBrightnessController`)**: Window brightness changes the active launcher window (`0.01f..1.0f`). System-wide `Settings.System.SCREEN_BRIGHTNESS` writes are gated on `Settings.System.canWrite(context)` and fail cleanly with `SecurityException` rather than spoofing success.
2. **Display Refresh Rate (`DisplayModeRepository`)**: `sanitizeSupportedRates` and `readCurrentState` read only `Display.supportedModes`. A 60Hz physical panel is never labeled 120Hz.
3. **Screen Recording (`BharatScreenRecorderService`)**: Uses a declared `foregroundServiceType="mediaProjection"` service with persistent Stop notification. Always requests explicit `MediaProjectionManager.createScreenCaptureIntent()` consent (`ScreenRecordStatus.AWAITING_CONSENT` -> `RECORDING` / `CANCELLED` / `ERROR`).
4. **Control Center States (`BharatTileStatus`)**: Tiles transition cleanly across `INACTIVE`, `ACTIVE`, `LOADING`, `UNAVAILABLE`, `PERMISSION_REQUIRED`, and `ERROR` driven by live hardware callbacks (`TorchCallback`, `DisplayListener`, `WifiManager`, `BluetoothManager`, `NfcAdapter`).
5. **Security Sandbox (`BharatSecurityService`)**: Reports honest app-scoped SELinux sandbox status alongside hardware-backed `AndroidKeyStore` AES-256-GCM Password Vault availability (`BharatEncryptedVault`).
