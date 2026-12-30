package com.bharatos.launcher.system.connectivity

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.os.UserManager
import android.provider.Settings
import android.view.InputDevice

data class ConnectedPeripheralInfo(
    val id: Int,
    val name: String,
    val category: String // Keyboard, Mouse, Gamepad, Stylus
)

data class DeviceConnectivitySnapshot(
    val connectedPeripherals: List<ConnectedPeripheralInfo>,
    val externalDisplayCount: Int,
    val desktopModeSupported: Boolean,
    val carModeActive: Boolean,
    val tabletOrExpandedLayout: Boolean,
    val userProfilesCount: Int,
    val multiUserSupported: Boolean,
    val hasKeyboard: Boolean,
    val hasMouse: Boolean,
    val hasGamepad: Boolean,
    val hasStylus: Boolean
)

/**
 * BHARAT OS V3.0 Advanced Device Connectivity Engine (Part 12).
 * Inspects physical InputManager peripherals (Keyboard/Mouse/Gamepad/Stylus), secondary Displays,
 * Multi-User / Work Profiles, Car Mode, and Tablet/Foldable form-factor thresholds cleanly.
 */
object BharatDeviceConnectivityEngine {

    fun classifyInputSources(sources: Int): List<String> = buildList {
        if ((sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            (sources and InputDevice.SOURCE_DPAD) != InputDevice.SOURCE_DPAD
        ) add("Keyboard")
        if ((sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) add("Mouse")
        if ((sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        ) add("Game Controller")
        if ((sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS) add("Stylus")
    }

    fun inspectConnectivity(context: Context): DeviceConnectivitySnapshot {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val peripherals = mutableListOf<ConnectedPeripheralInfo>()
        runCatching {
            (im?.inputDeviceIds ?: IntArray(0)).forEach { id ->
                val dev = im?.getInputDevice(id) ?: return@forEach
                if (!dev.isExternal && (dev.sources and InputDevice.SOURCE_STYLUS) == 0) return@forEach
                val cats = classifyInputSources(dev.sources)
                cats.forEach { cat ->
                    peripherals.add(ConnectedPeripheralInfo(id, dev.name.ifBlank { cat }, cat))
                }
            }
        }

        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val displays = runCatching { dm?.displays.orEmpty() }.getOrDefault(emptyArray())
        val externalDisplays = (displays.size - 1).coerceAtLeast(0)

        val um = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val carActive = um?.currentModeType == Configuration.UI_MODE_TYPE_CAR

        val swDp = context.resources.configuration.smallestScreenWidthDp
        val isTabletExpanded = swDp >= 600

        val userMgr = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val profilesCount = runCatching { userMgr?.userProfiles?.size ?: 1 }.getOrDefault(1)
        val multiUserOk = runCatching { UserManager.supportsMultipleUsers() }.getOrDefault(false)

        return DeviceConnectivitySnapshot(
            connectedPeripherals = peripherals,
            externalDisplayCount = externalDisplays,
            desktopModeSupported = externalDisplays > 0 || (isTabletExpanded && peripherals.any { it.category == "Keyboard" || it.category == "Mouse" }),
            carModeActive = carActive,
            tabletOrExpandedLayout = isTabletExpanded,
            userProfilesCount = profilesCount,
            multiUserSupported = multiUserOk,
            hasKeyboard = peripherals.any { it.category == "Keyboard" },
            hasMouse = peripherals.any { it.category == "Mouse" },
            hasGamepad = peripherals.any { it.category == "Game Controller" },
            hasStylus = peripherals.any { it.category == "Stylus" }
        )
    }

    fun openMultiUserSettings(context: Context) {
        val ok = runCatching {
            context.startActivity(Intent("android.settings.USER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
