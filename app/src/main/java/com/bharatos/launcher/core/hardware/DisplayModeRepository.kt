package com.bharatos.launcher.core.hardware

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

data class BharatDisplayState(
    val activeHz: Int = 60,
    val maxSupportedHz: Int = 60,
    val supportedRatesHz: List<Int> = listOf(60),
    val resolutionText: String = "Unavailable",
    val isAdaptiveDefault: Boolean = true
)

/**
 * Architecture v2.0 Part 11: DisplayModeRepository.
 * Reads authentic Display.supportedModes and observes DisplayListener updates.
 * Never fabricates unsupported refresh rates.
 */
class DisplayModeRepository(private val context: Context) {

    private val displayManager: DisplayManager? =
        context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    private val _state = MutableStateFlow(readCurrentState(preferredHz = 0))
    val state: StateFlow<BharatDisplayState> = _state.asStateFlow()

    private var lastPreferredHz: Int = 0
    private var listening = false
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            refresh(lastPreferredHz)
        }
        override fun onDisplayRemoved(displayId: Int) {
            refresh(lastPreferredHz)
        }
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refresh(lastPreferredHz)
        }
    }

    fun startListening() {
        if (listening) return
        runCatching {
            displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
            listening = true
        }
    }

    fun stopListening() {
        if (!listening) return
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
        listening = false
    }

    fun refresh(preferredHz: Int = lastPreferredHz): BharatDisplayState {
        lastPreferredHz = preferredHz
        val next = readCurrentState(preferredHz)
        _state.value = next
        return next
    }

    fun applyPreferredRefreshRate(activity: Activity, preferredHz: Int): Result<BharatDisplayState> {
        return runCatching {
            val lp = activity.window.attributes
            if (preferredHz == 0) {
                if (lp.preferredDisplayModeId != 0) {
                    lp.preferredDisplayModeId = 0
                    activity.window.attributes = lp
                }
            } else {
                val display = defaultDisplay() ?: return@runCatching refresh(preferredHz)
                val modes = display.supportedModes.orEmpty()
                if (modes.isNotEmpty()) {
                    val curW = display.mode.physicalWidth
                    val curH = display.mode.physicalHeight
                    val sameRes = modes.filter { it.physicalWidth == curW && it.physicalHeight == curH }.ifEmpty { modes.toList() }
                    val target = if (preferredHz < 0) {
                        sameRes.maxByOrNull { it.refreshRate }
                    } else {
                        sameRes.minByOrNull { abs(it.refreshRate - preferredHz) }
                    }
                    if (target != null && lp.preferredDisplayModeId != target.modeId) {
                        lp.preferredDisplayModeId = target.modeId
                        activity.window.attributes = lp
                    }
                }
            }
            refresh(preferredHz)
        }
    }

    fun readCurrentState(preferredHz: Int): BharatDisplayState {
        return try {
            val display = defaultDisplay() ?: return BharatDisplayState()
            val mode = display.mode
            val curHz = display.refreshRate.roundToInt().coerceAtLeast(1)
            val modes = display.supportedModes.orEmpty()
            val rates = if (modes.isNotEmpty()) {
                modes.map { it.refreshRate.roundToInt() }.filter { it > 0 }.distinct().sorted()
            } else listOf(curHz)
            val dpi = context.resources.displayMetrics.densityDpi
            BharatDisplayState(
                activeHz = curHz,
                maxSupportedHz = rates.maxOrNull() ?: curHz,
                supportedRatesHz = rates,
                resolutionText = "${mode.physicalWidth}×${mode.physicalHeight} (${dpi} dpi)",
                isAdaptiveDefault = preferredHz == 0
            )
        } catch (_: Throwable) {
            BharatDisplayState()
        }
    }

    private fun defaultDisplay(): Display? {
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: run {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { context.display }.getOrNull()
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager)?.defaultDisplay
            }
        }
    }

    companion object {
        /** Pure utility filter usable in unit tests to select only genuine hardware rates. */
        fun sanitizeSupportedRates(reportedRates: List<Int>): List<Int> {
            val valid = reportedRates.filter { it in 24..240 }.distinct().sorted()
            return if (valid.isEmpty()) listOf(60) else valid
        }
    }
}
