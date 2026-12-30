package com.bharatos.launcher.core.hardware

import android.content.Context
import android.provider.Settings
import android.view.Window
import kotlin.math.roundToInt

/**
 * Architecture v2.0 Part 7: Explicit separation between Application-Window brightness
 * and System-Wide brightness (which requires WRITE_SETTINGS permission).
 */
object BharatBrightnessController {

    fun updateWindowBrightness(window: Window, value: Float) {
        val safeValue = value.coerceIn(0.01f, 1.0f)
        val params = window.attributes
        params.screenBrightness = safeValue
        window.attributes = params
    }

    fun readSystemBrightness(context: Context): Float {
        return try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
            (raw / 255f).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0.7f
        }
    }

    fun updateSystemBrightness(context: Context, fraction: Float): Result<Unit> {
        if (!Settings.System.canWrite(context)) {
            return Result.failure(SecurityException("WRITE_SETTINGS permission required for system-wide brightness"))
        }
        return runCatching {
            val targetInt = (fraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(5, 255)
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, targetInt)
            Unit
        }
    }

    fun isAutoBrightnessEnabled(context: Context): Boolean {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Throwable) {
            false
        }
    }

    fun setAutoBrightness(context: Context, enabled: Boolean): Result<Unit> {
        if (!Settings.System.canWrite(context)) {
            return Result.failure(SecurityException("WRITE_SETTINGS permission required"))
        }
        return runCatching {
            val mode = if (enabled) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
            Unit
        }
    }
}
