package com.bharatos.launcher.controlcenter

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bharatos.launcher.core.hardware.BharatFlashlightManager
import com.bharatos.launcher.core.hardware.BharatScreenRecordingBus
import com.bharatos.launcher.core.hardware.DisplayModeRepository
import com.bharatos.launcher.core.hardware.ScreenRecordStatus
import com.bharatos.launcher.system.BharatSystemBridge
import com.bharatos.launcher.system.DeviceSystemHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Architecture v2.0 Part 5 & Part 6:
 * Control Center State Machine where hardware/system state is ALWAYS the single source of truth.
 */
enum class BharatTileStatus {
    INACTIVE,
    ACTIVE,
    LOADING,
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    ERROR
}

data class BharatTileState(
    val id: String,
    val title: String,
    val isActive: Boolean,
    val status: BharatTileStatus = if (isActive) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE,
    val isLoading: Boolean = false,
    val isAvailable: Boolean = true,
    val requiresPermission: Boolean = false,
    val errorMessage: String? = null
)

interface BharatSystemActions {
    suspend fun getTileState(tileId: String): BharatTileState
    suspend fun executeAction(tileId: String): Result<Unit>
    suspend fun openSystemSettings(tileId: String)
}

class SystemActionDispatcher(private val context: Context) {
    fun openSettingsForTile(tileId: String) {
        when (tileId) {
            "wifi", "mobile_data" -> DeviceSystemHelper.openInternetPanel(context)
            "bluetooth" -> DeviceSystemHelper.openBluetoothSettings(context)
            "airplane" -> DeviceSystemHelper.openAirplaneSettings(context)
            "location" -> DeviceSystemHelper.openLocationSettings(context)
            "hotspot" -> DeviceSystemHelper.openHotspotSettings(context)
            "nfc" -> DeviceSystemHelper.openNfcSettings(context)
            "dnd" -> DeviceSystemHelper.openDndPolicySettings(context)
            "battery_saver" -> DeviceSystemHelper.openBatterySaverSettings(context)
            "rotation" -> BharatSystemBridge.openWriteSettings(context)
            "cast" -> DeviceSystemHelper.openCastSettings(context)
            "refresh_rate" -> DeviceSystemHelper.openDisplaySettings(context)
            else -> DeviceSystemHelper.openSystemSettings(context)
        }
    }
}

class ControlCenterRepository(
    private val context: Context,
    private val flashlightManager: BharatFlashlightManager,
    private val displayModeRepository: DisplayModeRepository,
    private val dispatcher: SystemActionDispatcher = SystemActionDispatcher(context)
) : BharatSystemActions {

    override suspend fun getTileState(tileId: String): BharatTileState {
        return when (tileId) {
            "wifi" -> {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val on = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)
                BharatTileState(tileId, "Wi-Fi", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "mobile_data" -> {
                val on = BharatSystemBridge.isMobileDataOn(context)
                BharatTileState(tileId, "Mobile Data", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "bluetooth" -> {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = bm?.adapter
                if (adapter == null) {
                    BharatTileState(tileId, "Bluetooth", false, BharatTileStatus.UNAVAILABLE, isAvailable = false, errorMessage = "Bluetooth unavailable")
                } else {
                    val permOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    if (!permOk) {
                        BharatTileState(tileId, "Bluetooth", false, BharatTileStatus.PERMISSION_REQUIRED, requiresPermission = true, errorMessage = "Grant BLUETOOTH_CONNECT")
                    } else {
                        val on = runCatching { adapter.isEnabled }.getOrDefault(false)
                        BharatTileState(tileId, "Bluetooth", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
                    }
                }
            }
            "flashlight" -> {
                if (!flashlightManager.hasFlashHardware) {
                    BharatTileState(tileId, "Flashlight", false, BharatTileStatus.UNAVAILABLE, isAvailable = false, errorMessage = "Flash hardware unavailable")
                } else {
                    val on = flashlightManager.torchEnabled.value
                    BharatTileState(tileId, "Flashlight", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
                }
            }
            "rotation" -> {
                val autoRotate = BharatSystemBridge.isAutoRotateOn(context)
                val rotLocked = !autoRotate
                val canWrite = BharatSystemBridge.canWriteSettings(context)
                BharatTileState(
                    id = tileId,
                    title = "Rotation Lock",
                    isActive = rotLocked,
                    status = when {
                        !canWrite -> BharatTileStatus.PERMISSION_REQUIRED
                        rotLocked -> BharatTileStatus.ACTIVE
                        else -> BharatTileStatus.INACTIVE
                    },
                    requiresPermission = !canWrite,
                    errorMessage = if (!canWrite) "Requires WRITE_SETTINGS permission" else null
                )
            }
            "dnd" -> {
                val on = BharatSystemBridge.isDndOn(context)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                val policyGranted = nm?.isNotificationPolicyAccessGranted == true
                BharatTileState(
                    id = tileId,
                    title = "Do Not Disturb",
                    isActive = on,
                    status = when {
                        !policyGranted -> BharatTileStatus.PERMISSION_REQUIRED
                        on -> BharatTileStatus.ACTIVE
                        else -> BharatTileStatus.INACTIVE
                    },
                    requiresPermission = !policyGranted
                )
            }
            "airplane" -> {
                val on = BharatSystemBridge.isAirplaneOn(context)
                BharatTileState(tileId, "Airplane", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "location" -> {
                val on = BharatSystemBridge.isLocationOn(context)
                BharatTileState(tileId, "Location", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "hotspot" -> {
                val on = BharatSystemBridge.isHotspotOn(context)
                BharatTileState(tileId, "Hotspot", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "battery_saver" -> {
                val on = BharatSystemBridge.isPowerSaverOn(context)
                BharatTileState(tileId, "Battery Saver", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "nfc" -> {
                val adapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
                if (adapter == null) {
                    BharatTileState(tileId, "NFC", false, BharatTileStatus.UNAVAILABLE, isAvailable = false, errorMessage = "NFC hardware absent")
                } else {
                    val on = runCatching { adapter.isEnabled }.getOrDefault(false)
                    BharatTileState(tileId, "NFC", on, if (on) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
                }
            }
            "refresh_rate" -> {
                val ds = displayModeRepository.readCurrentState(0)
                val high = ds.activeHz >= 90
                BharatTileState(tileId, "${ds.activeHz}Hz", high, if (high) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "screen_record" -> {
                val rec = BharatScreenRecordingBus.state.value.status == ScreenRecordStatus.RECORDING
                BharatTileState(tileId, "Screen Rec", rec, if (rec) BharatTileStatus.ACTIVE else BharatTileStatus.INACTIVE)
            }
            "battery_share" -> {
                BharatTileState(
                    id = tileId,
                    title = "Battery Share",
                    isActive = false,
                    status = BharatTileStatus.UNAVAILABLE,
                    isAvailable = false,
                    errorMessage = "Reverse wireless charging requires OEM vendor HAL"
                )
            }
            else -> BharatTileState(tileId, tileId, false, BharatTileStatus.INACTIVE)
        }
    }

    override suspend fun executeAction(tileId: String): Result<Unit> {
        return when (tileId) {
            "wifi" -> {
                val out = BharatSystemBridge.toggleWifiInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "mobile_data" -> {
                val out = BharatSystemBridge.toggleMobileDataInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "bluetooth" -> {
                val out = BharatSystemBridge.toggleBluetoothInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "flashlight" -> flashlightManager.setFlashlight(!flashlightManager.torchEnabled.value)
            "rotation" -> {
                val out = BharatSystemBridge.toggleAutoRotateInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "dnd" -> {
                val out = BharatSystemBridge.toggleDndInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "airplane" -> {
                val out = BharatSystemBridge.toggleAirplaneInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "location" -> {
                val out = BharatSystemBridge.toggleLocationInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "hotspot" -> {
                val out = BharatSystemBridge.toggleHotspotInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "battery_saver" -> {
                val out = BharatSystemBridge.togglePowerSaverInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(SecurityException(out.messageEn))
            }
            "nfc" -> {
                val out = BharatSystemBridge.toggleNfcInPlace(context)
                if (out.appliedDirectly) Result.success(Unit)
                else Result.failure(UnsupportedOperationException(out.messageEn))
            }
            "battery_share" -> Result.failure(UnsupportedOperationException("Reverse wireless charging unavailable on standard Android launcher"))
            else -> {
                dispatcher.openSettingsForTile(tileId)
                Result.success(Unit)
            }
        }
    }

    override suspend fun openSystemSettings(tileId: String) {
        dispatcher.openSettingsForTile(tileId)
    }
}

class ControlCenterViewModel(
    private val actions: BharatSystemActions,
    tileIds: List<String> = DEFAULT_CONTROL_TILES,
    private val workScope: kotlinx.coroutines.CoroutineScope? = null
) : ViewModel() {

    private val activeScope: kotlinx.coroutines.CoroutineScope
        get() = workScope ?: viewModelScope

    companion object {
        val DEFAULT_CONTROL_TILES = listOf(
            "wifi", "mobile_data", "bluetooth", "flashlight",
            "rotation", "dnd", "airplane", "location",
            "hotspot", "nfc", "battery_saver", "refresh_rate", "screen_record"
        )
    }

    private val _tiles = MutableStateFlow(
        tileIds.map { id -> BharatTileState(id = id, title = id.replace("_", " ").replaceFirstChar { it.uppercase() }, isActive = false) }
    )
    val tiles = _tiles.asStateFlow()

    fun refreshTiles() {
        activeScope.launch {
            val currentIds = _tiles.value.map { it.id }
            val updated = currentIds.map { id -> actions.getTileState(id) }
            _tiles.value = updated
        }
    }

    fun onTileClicked(tileId: String) {
        activeScope.launch {
            _tiles.update { list ->
                list.map { tile ->
                    if (tile.id == tileId) {
                        tile.copy(status = BharatTileStatus.LOADING, isLoading = true, errorMessage = null)
                    } else tile
                }
            }

            val result = actions.executeAction(tileId)
            result.fold(
                onSuccess = { refreshTiles() },
                onFailure = { error ->
                    val fresh = runCatching { actions.getTileState(tileId) }.getOrNull()
                    _tiles.update { list ->
                        list.map { tile ->
                            if (tile.id == tileId) {
                                val nextStatus = when {
                                    fresh?.status == BharatTileStatus.UNAVAILABLE -> BharatTileStatus.UNAVAILABLE
                                    error is SecurityException || fresh?.requiresPermission == true -> BharatTileStatus.PERMISSION_REQUIRED
                                    error is UnsupportedOperationException -> BharatTileStatus.UNAVAILABLE
                                    else -> BharatTileStatus.ERROR
                                }
                                tile.copy(
                                    isActive = fresh?.isActive ?: tile.isActive,
                                    status = nextStatus,
                                    isLoading = false,
                                    isAvailable = nextStatus != BharatTileStatus.UNAVAILABLE,
                                    requiresPermission = nextStatus == BharatTileStatus.PERMISSION_REQUIRED,
                                    errorMessage = error.message ?: "Action failed"
                                )
                            } else tile
                        }
                    }
                }
            )
        }
    }

    fun openSettings(tileId: String) {
        activeScope.launch { actions.openSystemSettings(tileId) }
    }
}
