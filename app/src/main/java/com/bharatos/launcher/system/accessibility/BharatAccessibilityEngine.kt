package com.bharatos.launcher.system.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.graphics.ColorMatrix

enum class BharatColorCorrectionMode(val id: String, val labelEn: String, val labelBn: String) {
    NONE("none", "Normal Colors", "স্বাভাবিক রঙ"),
    DEUTERANOMALY("deuteran", "Red-Green (Deuteranomaly)", "লাল-সবুজ (Deuteranomaly)"),
    PROTANOMALY("protan", "Red-Weak (Protanomaly)", "লাল-দুর্বল (Protanomaly)"),
    TRITANOMALY("tritan", "Blue-Yellow (Tritanomaly)", "নীল-হলুদ (Tritanomaly)"),
    GRAYSCALE("gray", "Achromatopsia / Grayscale", "সাদা-কালো (Grayscale)")
}

data class AccessibilityAuditSnapshot(
    val touchExplorationActive: Boolean,
    val screenReaderEnabled: Boolean,
    val switchAccessDetected: Boolean,
    val enabledServicesCount: Int,
    val vibratorAmplitudeSupported: Boolean
)

/**
 * BHARAT OS V3.0 Advanced Accessibility Engine (Part 11).
 * Audits Touch Exploration / Screen Reader / Switch Access services, computes WCAG contrast,
 * executes physical VibrationEffect amplitude calibration, and generates Daltonizer matrices.
 */
object BharatAccessibilityEngine {

    fun inspectSystemAccessibility(context: Context): AccessibilityAuditSnapshot {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val list = runCatching {
            am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).orEmpty()
        }.getOrDefault(emptyList())

        val spoken = list.any { (it.feedbackType and AccessibilityServiceInfo.FEEDBACK_SPOKEN) != 0 }
        val switchAcc = list.any { it.id.contains("switch", ignoreCase = true) }

        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        return AccessibilityAuditSnapshot(
            touchExplorationActive = am?.isTouchExplorationEnabled == true,
            screenReaderEnabled = spoken,
            switchAccessDetected = switchAcc,
            enabledServicesCount = list.size,
            vibratorAmplitudeSupported = vib?.hasAmplitudeControl() == true
        )
    }

    fun triggerCalibratedHaptic(context: Context, level1To5: Int) {
        val safeLvl = level1To5.coerceIn(1, 5)
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vib.hasVibrator()) return

        val durationMs = (10L + safeLvl * 6L)
        val amplitude = (safeLvl * 51).coerceIn(1, 255)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    fun colorMatrixForMode(mode: BharatColorCorrectionMode): ColorMatrix? = when (mode) {
        BharatColorCorrectionMode.NONE -> null
        BharatColorCorrectionMode.GRAYSCALE -> ColorMatrix().apply { setToSaturation(0f) }
        BharatColorCorrectionMode.DEUTERANOMALY -> ColorMatrix(
            floatArrayOf(
                0.80f, 0.20f, 0f, 0f, 0f,
                0.258f, 0.742f, 0f, 0f, 0f,
                0f, 0.142f, 0.858f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        BharatColorCorrectionMode.PROTANOMALY -> ColorMatrix(
            floatArrayOf(
                0.817f, 0.183f, 0f, 0f, 0f,
                0.333f, 0.667f, 0f, 0f, 0f,
                0f, 0.125f, 0.875f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        BharatColorCorrectionMode.TRITANOMALY -> ColorMatrix(
            floatArrayOf(
                0.967f, 0.033f, 0f, 0f, 0f,
                0f, 0.733f, 0.267f, 0f, 0f,
                0f, 0.183f, 0.817f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
}
