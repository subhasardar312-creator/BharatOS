package com.bharatos.launcher.core.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Architecture v2.0 Part 8: Hardware CameraManager Flashlight Manager
 * with live TorchCallback synchronization so Control Center never drifts from real hardware state.
 */
class BharatFlashlightManager(context: Context) {

    private val cameraManager: CameraManager? =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private val targetCameraId: String? by lazy {
        runCatching {
            val cm = cameraManager ?: return@runCatching null
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    val hasFlashHardware: Boolean
        get() = targetCameraId != null

    private var callbackRegistered = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == targetCameraId) {
                _torchEnabled.value = enabled
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == targetCameraId) {
                _torchEnabled.value = false
            }
        }
    }

    fun startObserving() {
        if (callbackRegistered) return
        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            callbackRegistered = true
        }
    }

    fun stopObserving() {
        if (!callbackRegistered) return
        runCatching {
            cameraManager?.unregisterTorchCallback(torchCallback)
        }
        callbackRegistered = false
    }

    fun setFlashlight(enabled: Boolean, strengthLevel: Int = 2): Result<Unit> {
        val cm = cameraManager ?: return Result.failure(IllegalStateException("Camera service unavailable"))
        val id = targetCameraId ?: return Result.failure(IllegalStateException("Flashlight hardware unavailable"))
        return runCatching {
            if (!enabled) {
                cm.setTorchMode(id, false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val maxLevel = cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                if (maxLevel > 1) {
                    val target = when (strengthLevel.coerceIn(1, 3)) {
                        1 -> (maxLevel * 0.30f).toInt().coerceIn(1, maxLevel)
                        2 -> (maxLevel * 0.65f).toInt().coerceIn(1, maxLevel)
                        else -> maxLevel
                    }
                    cm.turnOnTorchWithStrengthLevel(id, target)
                } else {
                    cm.setTorchMode(id, true)
                }
            } else {
                cm.setTorchMode(id, true)
            }
            _torchEnabled.value = enabled
            Unit
        }
    }
}
