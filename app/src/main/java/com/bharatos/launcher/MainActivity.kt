package com.bharatos.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.bharatos.launcher.controlcenter.ControlCenterRepository
import com.bharatos.launcher.controlcenter.ControlCenterViewModel
import com.bharatos.launcher.core.hardware.BharatBrightnessController
import com.bharatos.launcher.core.hardware.BharatFlashlightManager
import com.bharatos.launcher.core.hardware.BharatScreenRecordingBus
import com.bharatos.launcher.core.hardware.DisplayModeRepository
import com.bharatos.launcher.core.hardware.ScreenRecordStatus
import com.bharatos.launcher.launcher.gestures.BharatGestureAction
import com.bharatos.launcher.launcher.gestures.BharatGestureEngine
import com.bharatos.launcher.launcher.gestures.BharatGestureTrigger
import com.bharatos.launcher.system.services.BharatAnimationService
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.Strings
import com.bharatos.launcher.ui.apps.*
import com.bharatos.launcher.ui.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {

    private var refreshTick = mutableIntStateOf(0)
    private var powerConnectedTick = mutableIntStateOf(0)
    private var wakeLockTick = mutableIntStateOf(0)
    private var volumeKeyTick = mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshTick.intValue++
        }
    }

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> powerConnectedTick.intValue++
                Intent.ACTION_SCREEN_OFF, Intent.ACTION_SCREEN_ON -> wakeLockTick.intValue++
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.installCrashHandler(applicationContext)
        enableEdgeToEdge()

        val bootPrefs = LauncherPrefs(this).load()
        val bootTargetHz = if (bootPrefs.preferredRefreshRateHz == 0 && bootPrefs.highRefreshRate120Hz) -1 else bootPrefs.preferredRefreshRateHz
        DeviceSystemHelper.applyPreferredRefreshRate(this, bootTargetHz)

        // Allow BharatOS Depth Lock Screen to render seamlessly on screen wake
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        // Strict Back lock: pressing hardware/gesture Back NEVER exits BharatOS into stock OS!
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally consumed at root; Compose BackHandler handles inner overlays first.
            }
        })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) {
                // Keep Android 13-17 predictive back gesture inside BharatOS!
                onBackPressedDispatcher.onBackPressed()
            }
        }

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)

        val sysFilter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, systemEventReceiver, sysFilter, ContextCompat.RECEIVER_EXPORTED)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                BharatOSLauncherRoot(
                    reloadKey = refreshTick.intValue,
                    powerPlugTick = powerConnectedTick.intValue,
                    wakeTick = wakeLockTick.intValue,
                    volumeKeyTick = volumeKeyTick.intValue
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            LauncherPrefs(this).load().customVolumePanelEnabled
        ) {
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val dir = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
            } catch (_: Throwable) {}
            volumeKeyTick.intValue++
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val loaded = LauncherPrefs(this).load()
            val targetHz = if (loaded.preferredRefreshRateHz == 0 && loaded.highRefreshRate120Hz) -1 else loaded.preferredRefreshRateHz
            DeviceSystemHelper.applyPreferredRefreshRate(this, targetHz)
            applyImmersiveMode(this, loaded.immersiveStatusBar)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(packageReceiver) } catch (_: Throwable) {}
        try { unregisterReceiver(systemEventReceiver) } catch (_: Throwable) {}
    }
}

private fun applyImmersiveMode(activity: Activity?, hideStatusBar: Boolean) {
    if (activity == null) return
    try {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    } catch (_: Throwable) {}
}

private sealed class PendingAuthAction {
    data class LaunchLockedApp(val app: InstalledApp) : PendingAuthAction()
    data object OpenHiddenSpace : PendingAuthAction()
}

private sealed class HomeItem(val stableKey: String) {
    data class Folder(val folder: AppFolder) : HomeItem("folder:${folder.id}")
    data class App(val app: InstalledApp) : HomeItem("app:${app.packageName}")
    data class NativeApp(val nativeApp: BharatNativeApp) : HomeItem("native:${nativeApp.id}")
    data object ExitOriginalOs : HomeItem("sys:exit_os")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BharatOSLauncherRoot(reloadKey: Int, powerPlugTick: Int, wakeTick: Int, volumeKeyTick: Int = 0) {
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current.density
    val prefs = remember { LauncherPrefs(context) }
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(prefs.load()) }
    var allApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var metrics by remember { mutableStateOf(DeviceSystemHelper.readMetrics(context)) }
    var weather by remember { mutableStateOf(WeatherRepository.fallbackFor(config.city)) }

    val liveMedia by LiveMediaAndNotifBus.mediaState.collectAsState()
    val liveNotifications by LiveMediaAndNotifBus.notifications.collectAsState()
    val liveActivity by LiveMediaAndNotifBus.liveActivity.collectAsState()

    var timeText by remember { mutableStateOf("12:00") }
    var secondsText by remember { mutableStateOf("00") }
    var dateText by remember { mutableStateOf("BharatOS") }
    var screenWidthPx by remember { mutableFloatStateOf(1080f) }

    // Hardware & Dynamic Island States
    val flashlightManager = remember { BharatFlashlightManager(context) }
    val displayModeRepo = remember { DisplayModeRepository(context) }
    val ccViewModel = remember { ControlCenterViewModel(ControlCenterRepository(context, flashlightManager, displayModeRepo)) }

    DisposableEffect(Unit) {
        flashlightManager.startObserving()
        displayModeRepo.startListening()
        ccViewModel.refreshTiles()
        onDispose {
            flashlightManager.stopObserving()
            displayModeRepo.stopListening()
        }
    }

    val hwTorchOn by flashlightManager.torchEnabled.collectAsState()
    val screenRecordState by BharatScreenRecordingBus.state.collectAsState()

    var islandExpanded by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(180) }
    var timerRunning by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(hwTorchOn) }
    LaunchedEffect(hwTorchOn) { torchOn = hwTorchOn }

    var rotationLocked by remember { mutableStateOf(!BharatSystemBridge.isAutoRotateOn(context)) }
    var brightnessFraction by remember { mutableFloatStateOf(BharatBrightnessController.readSystemBrightness(context)) }
    var smartWidgetPage by remember { mutableIntStateOf(0) }

    val screenRecordConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val data = res.data
        if (res.resultCode == Activity.RESULT_OK && data != null) {
            if (!BharatScreenRecordingBus.startWithConsent(context, res.resultCode, data)) {
                BharatScreenRecordingBus.markError("Unable to start MediaProjection recorder service")
            }
        } else {
            BharatScreenRecordingBus.markCancelled()
        }
    }

    fun triggerScreenRecordToggle() {
        if (screenRecordState.status == ScreenRecordStatus.RECORDING) {
            BharatScreenRecordingBus.stopRecording(context)
        } else {
            val intent = BharatScreenRecordingBus.createConsentIntent(context)
            if (intent != null) {
                screenRecordConsentLauncher.launch(intent)
            } else {
                BharatScreenRecordingBus.markError("MediaProjectionManager unavailable on this device")
            }
        }
    }

    // Dynamic Island stays completely hidden when idle; appears when enabled AND live Media/Delivery/Timer/Charging runs!
    val hasDynamicIslandActivity = config.dynamicIslandEnabled && (
        (liveMedia.hasActiveSession && liveMedia.isPlaying) ||
            liveActivity != null ||
            timerRunning ||
            metrics.isCharging
        )

    LaunchedEffect(hasDynamicIslandActivity) {
        if (!hasDynamicIslandActivity) islandExpanded = false
    }

    // Sync BharatOS HD Photo Wallpaper / custom gallery photo onto Android's system & lock screen so stock OS wallpaper never shows!
    LaunchedEffect(config.wallpaperId, config.customWallpaperRev) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            DeviceSystemHelper.syncSystemWallpaper(context, config.wallpaperId)
        }
    }

    // Pixel Material You: live wallpaper color extraction!
    var materialYouAccent by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(config.wallpaperId, config.customWallpaperRev, config.materialYouDynamicColor) {
        if (config.materialYouDynamicColor) {
            materialYouAccent = HybridDesignEngine.extractMaterialYouAccent(context, config.wallpaperId, config.customWallpaperRev)
        }
    }
    val activeAccent = HybridDesignEngine.resolveActiveAccent(config, materialYouAccent)
    val firedRoutines = remember { mutableStateListOf<String>() }

    LaunchedEffect(config.highRefreshRate120Hz, config.preferredRefreshRateHz) {
        if (activity != null) {
            val targetHz = if (config.preferredRefreshRateHz == 0 && config.highRefreshRate120Hz) -1 else config.preferredRefreshRateHz
            displayModeRepo.applyPreferredRefreshRate(activity, targetHz)
            DeviceSystemHelper.applyPreferredRefreshRate(activity, targetHz)
            metrics = DeviceSystemHelper.readMetrics(context)
        }
    }

    // Prompt 1-tap Default Home OS popup once if BharatOS is not yet set as system Home (prevents OEM Back/Home exit!)
    LaunchedEffect(Unit) {
        delay(600L)
        if (!DeviceSystemHelper.isDefaultHomeLauncher(context)) {
            DeviceSystemHelper.openHomeLauncherSettings(context)
        }
    }

    // Full OS Overlays & Native Built-In BharatOS Apps
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showEdgePanel by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsStartPage by remember { mutableStateOf<String?>(null) }
    var showWallpaperGallery by remember { mutableStateOf(false) }
    var showWidgetGallery by remember { mutableStateOf(false) }
    var showHomeQuickMenu by remember { mutableStateOf(false) }
    var activeNativeApp by remember { mutableStateOf<BharatNativeApp?>(null) }
    var showLockScreen by remember { mutableStateOf(false) }
    var showAodSleep by remember { mutableStateOf(false) }
    var showChargingAnim by remember { mutableStateOf(false) }
    var showHiddenSpace by remember { mutableStateOf(false) }
    val currentBuildCode = remember { OtaUpdateManager.currentVersionCode(context) }
    var showExitOsDialog by remember { mutableStateOf(false) }
    var showFirstTimeWizard by remember { mutableStateOf(!config.firstLaunchCompleted) }
    var showPostUpdateAnim by remember { mutableStateOf(config.firstLaunchCompleted && config.lastSeenVersionCode in 1 until currentBuildCode) }
    var showBootAnim by remember {
        mutableStateOf(config.firstLaunchCompleted && config.lastSeenVersionCode >= currentBuildCode && config.showBootAnimationOnStart)
    }
    var showZenMode by remember { mutableStateOf(false) }

    // === v2.5.7 FLAGSHIP OVERLAYS & SYSTEM STATES ===
    var showVolumePanel by remember { mutableStateOf(false) }
    var showRecents by remember { mutableStateOf(false) }
    var miniWindowMode by remember { mutableStateOf<MiniWindowMode?>(null) }
    var showFilePocket by remember { mutableStateOf(false) }
    var showClipboardHistory by remember { mutableStateOf(false) }
    var showLiveOcr by remember { mutableStateOf(false) }
    var screenshotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var screenshotStartCrop by remember { mutableStateOf(false) }
    var gameModeActive by remember { mutableStateOf(false) }
    var gameModeTitle by remember { mutableStateOf("") }
    var edgeLightActive by remember { mutableStateOf(false) }
    var timerBlockedApp by remember { mutableStateOf<InstalledApp?>(null) }
    var recentPackages by remember { mutableStateOf<List<String>>(emptyList()) }
    var copiedClipText by remember { mutableStateOf<String?>(null) }
    var clipboardHistory by remember { mutableStateOf<List<FilePocketItem>>(emptyList()) }
    var filePocketItems by remember { mutableStateOf<List<FilePocketItem>>(emptyList()) }
    var prevNotifKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var smartAlerted80 by remember { mutableStateOf(false) }
    var smartAlerted100 by remember { mutableStateOf(false) }

    val unreadCountsByPkg = remember(liveNotifications) {
        liveNotifications.groupingBy { it.packageName }.eachCount()
    }

    // Live OTA Update Red Dot Badge & Background Auto-Update State
    var availableOtaUpdate by remember { mutableStateOf<OtaReleaseInfo?>(null) }
    var autoAttemptedOtaCode by remember { mutableIntStateOf(-1) }

    // Home Screen Bulletproof Grid-Level 2D Drag-and-Drop & Direct Uninstall Edit Mode
    var editHomeMode by remember { mutableStateOf(false) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragFingerOffset by remember { mutableStateOf(Offset.Zero) }
    var dragTotalY by remember { mutableFloatStateOf(0f) }

    // Folders & App Lock Modals
    var expandedFolderId by remember { mutableStateOf<String?>(null) }
    var addToFolderApp by remember { mutableStateOf<InstalledApp?>(null) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var pendingAuth by remember { mutableStateOf<PendingAuthAction?>(null) }

    fun updateConfig(newCfg: LauncherConfig) {
        config = newCfg
        prefs.save(newCfg)
    }

    fun triggerCaptureScreenshot(cropMode: Boolean) {
        val bmp = DeviceSystemHelper.captureScreenBitmap(activity)
        if (bmp != null) {
            BharatSoundEngine.playShutter(config.uiSoundEffectsEnabled)
            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 18L)
            screenshotStartCrop = cropMode
            screenshotBitmap = bmp
        } else {
            Toast.makeText(context, if (config.language == "bn") "স্ক্রিনশট নিতে ব্যর্থ হয়েছে" else "Screenshot capture unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    fun addTextToPocket(text: String) {
        if (text.isBlank()) return
        val item = FilePocketItem(
            id = "pkt_${System.currentTimeMillis()}",
            label = if (config.language == "bn") "টেক্সট ড্রপ" else "Text Drop",
            textContent = text
        )
        filePocketItems = (listOf(item) + filePocketItems).take(25)
        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
        Toast.makeText(context, if (config.language == "bn") "✓ ফাইল পকেটে সেভ হয়েছে" else "✓ Saved to File Pocket", Toast.LENGTH_SHORT).show()
    }

    // Hardware Volume button triggers Custom Glassmorphic Volume Panel!
    LaunchedEffect(volumeKeyTick) {
        if (volumeKeyTick > 0 && config.customVolumePanelEnabled) {
            showVolumePanel = true
        }
    }

    // Smart Edge Lighting Glow triggers automatically whenever a new notification arrives!
    LaunchedEffect(liveNotifications) {
        val curKeys = liveNotifications.map { it.key }.toSet()
        val hasNew = prevNotifKeys.isNotEmpty() && curKeys.any { it !in prevNotifKeys }
        prevNotifKeys = curKeys
        if (hasNew && config.edgeLightingEnabled) {
            edgeLightActive = true
        }
    }
    LaunchedEffect(edgeLightActive) {
        if (edgeLightActive) {
            delay(3800L)
            edgeLightActive = false
        }
    }

    // Smart Clipboard Listener -> Floating Preview Banner + Clipboard History
    DisposableEffect(Unit) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            try {
                val clip = cm?.primaryClip
                val txt = clip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                if (txt.isNotEmpty()) {
                    copiedClipText = txt
                    val entry = FilePocketItem(
                        id = "clip_${System.currentTimeMillis()}",
                        label = if (config.language == "bn") "কপি করা লেখা" else "Copied Text",
                        textContent = txt
                    )
                    clipboardHistory = (listOf(entry) + clipboardHistory.filterNot { it.textContent == txt }).take(20)
                }
            } catch (_: Throwable) {}
        }
        try { cm?.addPrimaryClipChangedListener(listener) } catch (_: Throwable) {}
        onDispose {
            try { cm?.removePrimaryClipChangedListener(listener) } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(copiedClipText) {
        if (!copiedClipText.isNullOrBlank()) {
            delay(6500L)
            copiedClipText = null
        }
    }

    fun triggerDoubleTapSleep() {
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
        BharatSoundEngine.playLockChime(config.uiSoundEffectsEnabled)
        showControlCenter = false
        showNotificationCenter = false
        showAppDrawer = false
        showEdgePanel = false
        showSpotlight = false
        showRecents = false
        showLockScreen = true
        if (config.doubleTapLockMode == 0) {
            if (!BharatSystemBridge.lockScreenBestEffort(context)) {
                showAodSleep = true
            }
        } else {
            showAodSleep = true
        }
    }

    fun wakeFromSleepToLockScreen() {
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
        BharatSoundEngine.playUnlockChime(config.uiSoundEffectsEnabled)
        showAodSleep = false
        showLockScreen = true
    }

    // Manage OLED sleep brightness & keep touch digitizer alive during BharatOS Sleep/AOD so Double-Tap Wake works 100% reliably!
    LaunchedEffect(showAodSleep, config.immersiveStatusBar) {
        DeviceSystemHelper.setAodSleepBrightness(activity, showAodSleep, brightnessFraction)
        if (activity != null) {
            try {
                if (showAodSleep) {
                    activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    ctrl.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    val ctrl = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    ctrl.show(WindowInsetsCompat.Type.navigationBars())
                    applyImmersiveMode(activity, config.immersiveStatusBar)
                }
            } catch (_: Throwable) {}
        }
    }

    // Auto-show BharatOS Depth Lock Screen when hardware screen wakes up
    LaunchedEffect(wakeTick) {
        if (wakeTick > 0 && config.lockScreenOnWake) {
            showAodSleep = false
            showControlCenter = false
            showNotificationCenter = false
            showAppDrawer = false
            showEdgePanel = false
            showLockScreen = true
        }
    }

    // Auto-show Super-Fast Charging Animation + Organic Charging Chord on charger plug-in
    LaunchedEffect(powerPlugTick) {
        if (powerPlugTick > 0 && config.showChargingAnimOnPlug) {
            metrics = DeviceSystemHelper.readMetrics(context)
            BharatSoundEngine.playChargeChord(config.uiSoundEffectsEnabled)
            showChargingAnim = true
        }
    }

    // Live Open-Meteo Weather fetch
    LaunchedEffect(config.city) {
        weather = WeatherRepository.fallbackFor(config.city)
        weather = WeatherRepository.fetchLiveWeather(config.city)
    }

    // Background BharatOS OTA Update Checker: drives Settings Red Dot badge & Auto-Update when enabled
    LaunchedEffect(config.autoUpdateEnabled) {
        delay(3000L)
        while (true) {
            val res = OtaUpdateManager.checkForUpdate(context, DEFAULT_OTA_MANIFEST_URL)
            res.onSuccess { info ->
                availableOtaUpdate = if (info.isUpdateAvailable) info else null
                if (
                    info.isUpdateAvailable &&
                    config.autoUpdateEnabled &&
                    autoAttemptedOtaCode != info.versionCode &&
                    OtaUpdateManager.canSilentInstallPackages(context)
                ) {
                    val dl = OtaUpdateManager.downloadUpdateApk(context, info.apkUrl) {}
                    dl.onSuccess { apkFile ->
                        autoAttemptedOtaCode = info.versionCode
                        OtaUpdateManager.installSilentOta(context, apkFile)
                    }
                }
            }
            delay(30L * 60L * 1000L)
        }
    }

    fun openNativeApp(nativeApp: BharatNativeApp) {
        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
        if (nativeApp == BharatNativeApp.WALLPAPERS) {
            showWallpaperGallery = true
        } else {
            activeNativeApp = nativeApp
        }
    }

    fun handleLaunchApp(app: InstalledApp) {
        if (app.packageName == "com.android.settings") {
            showSettings = true
            return
        }
        // Digital Wellbeing Daily App Timer Check
        if (DailyUsageTracker.isLimitReached(context, app.packageName, config)) {
            BharatSoundEngine.playAlertChime(config.uiSoundEffectsEnabled)
            timerBlockedApp = app
            return
        }
        if (app.packageName in config.lockedPackages) {
            pendingAuth = PendingAuthAction.LaunchLockedApp(app)
            return
        }
        // Apply Per-App Volume Profile if configured
        config.perAppVolumes[app.packageName]?.let { savedVol ->
            DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_MUSIC, savedVol)
        }
        // Track in Recents & Digital Wellbeing
        recentPackages = (listOf(app.packageName) + recentPackages.filterNot { it == app.packageName }).take(14)
        DailyUsageTracker.recordAppSessionStart(context, app.packageName)
        // Bharat Game Mode & Smart Routine Auto-Trigger on Games
        if (isKnownGamePackage(app.packageName, config)) {
            val gameRoutines = config.smartRoutines.filter { it.enabled && it.triggerType == "game" }
            if (config.gameModeAutoEnabled || gameRoutines.any { it.enableGameHud }) {
                gameModeActive = true
                gameModeTitle = app.label
                System.gc()
            }
            gameRoutines.forEach { r ->
                if (r.enableMaxBrightness) {
                    brightnessFraction = 1.0f
                    DeviceSystemHelper.setWindowBrightness(context, 1.0f)
                }
                if (r.enableMute && !BharatSystemBridge.isDndOn(context)) {
                    BharatSystemBridge.toggleDndInPlace(context)
                }
            }
            Toast.makeText(
                context,
                if (config.language == "bn") "🎮 ভারত গেম মোড ও রুটিন চালু: ${app.label}" else "🎮 Bharat Game Mode & Routine ON: ${app.label}",
                Toast.LENGTH_SHORT
            ).show()
        }
        if (config.useNativeBharatApps) {
            val nativeMatch = BharatNativeAppMatcher.matchPackage(app.packageName, app.label)
            if (nativeMatch != null) {
                openNativeApp(nativeMatch)
                return
            }
        }
        AppRepository.launchApp(context, app)
    }

    LaunchedEffect(reloadKey) {
        loadingApps = true
        allApps = AppRepository.loadInstalledApps(context)
        loadingApps = false
    }

    LaunchedEffect(config.language, config.use24HourClock) {
        while (true) {
            val now = Date()
            val cal = Calendar.getInstance()
            val curHour = cal.get(Calendar.HOUR_OF_DAY)
            val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
            val locale = when (config.language) {
                "bn" -> Locale("bn", "IN")
                "hi" -> Locale("hi", "IN")
                "ta" -> Locale("ta", "IN")
                "te" -> Locale("te", "IN")
                "ml" -> Locale("ml", "IN")
                "kn" -> Locale("kn", "IN")
                "mr" -> Locale("mr", "IN")
                "gu" -> Locale("gu", "IN")
                "pa" -> Locale("pa", "IN")
                "ur" -> Locale("ur", "IN")
                "es" -> Locale("es", "ES")
                else -> Locale("en", "IN")
            }
            val timeFmt = if (config.use24HourClock) "HH:mm" else "hh:mm"
            timeText = SimpleDateFormat(timeFmt, Locale.US).format(now)
            secondsText = SimpleDateFormat("ss", Locale.US).format(now)
            dateText = SimpleDateFormat("EEE, d MMM", locale).format(now)
            if (timerRunning && timerSeconds > 0) {
                timerSeconds--
                if (timerSeconds == 0) timerRunning = false
            }
            val fresh = DeviceSystemHelper.readMetrics(context)
            metrics = fresh
            // Evaluate Live Smart Routines Automation (Time-based & Low Battery rules)
            config.smartRoutines.filter { it.enabled }.forEach { rule ->
                when (rule.triggerType) {
                    "time" -> {
                        val key = "${rule.id}_d$dayOfYear"
                        if (curHour == rule.triggerHour && key !in firedRoutines) {
                            firedRoutines.add(key)
                            if (rule.enableEyeComfort && !config.eyeComfortEnabled) {
                                updateConfig(config.copy(eyeComfortEnabled = true))
                            }
                            if (rule.enableMute && !BharatSystemBridge.isDndOn(context)) {
                                BharatSystemBridge.toggleDndInPlace(context)
                            }
                            Toast.makeText(
                                context,
                                "⚡ ${if (config.language == "bn") rule.nameBn else rule.nameEn}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    "battery_low" -> {
                        val key = "${rule.id}_bat_$dayOfYear"
                        if (!fresh.isCharging && fresh.batteryPct <= rule.triggerBatteryPct && key !in firedRoutines) {
                            firedRoutines.add(key)
                            if (rule.enableEyeComfort && !config.eyeComfortEnabled) {
                                updateConfig(config.copy(eyeComfortEnabled = true))
                            }
                            BharatSystemBridge.togglePowerSaverInPlace(context)
                            Toast.makeText(
                                context,
                                "🔋 ${if (config.language == "bn") rule.nameBn else rule.nameEn}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
            // Smart Charging Health Alerts (80% & 100%)
            if (fresh.isCharging) {
                if (config.smartChargeAlert80 && fresh.batteryPct == 80 && !smartAlerted80) {
                    smartAlerted80 = true
                    BharatSoundEngine.playAlertChime(config.uiSoundEffectsEnabled)
                    Toast.makeText(context, if (config.language == "bn") "🔋 ৮০% চার্জ পূর্ণ! ব্যাটারি হেলথ ভালো রাখতে চার্জার খুলতে পারেন।" else "🔋 80% Optimal Charge Reached! Unplug to protect battery health.", Toast.LENGTH_LONG).show()
                }
                if (config.smartChargeAlert100 && fresh.batteryPct >= 100 && !smartAlerted100) {
                    smartAlerted100 = true
                    BharatSoundEngine.playAlertChime(config.uiSoundEffectsEnabled)
                    Toast.makeText(context, if (config.language == "bn") "⚡ ১০০% ফুল চার্জ সম্পন্ন! চার্জার খুলে ফেলুন।" else "⚡ 100% Fully Charged! Please unplug charger.", Toast.LENGTH_LONG).show()
                }
            } else {
                smartAlerted80 = false
                smartAlerted100 = false
            }
            delay(1000L)
        }
    }

    // Build visible apps, Dock apps, and Custom-Ordered Multi-Page Home Screen items
    val visibleApps = remember(allApps, config.hiddenPackages) {
        allApps.filter { it.packageName !in config.hiddenPackages }
    }
    val hiddenAppsList = remember(allApps, config.hiddenPackages) {
        allApps.filter { it.packageName in config.hiddenPackages }
    }
    val dockApps = remember(visibleApps) {
        AppRepository.pickDefaultDockApps(visibleApps)
            .filter { it.packageName != "com.android.settings" }
            .take(4)
    }
    val folderedPackages = remember(config.folders) {
        config.folders.flatMap { it.packages }.toSet()
    }

    // Flat custom-ordered Home items (persists exact drag-and-drop positions in config.homeItemOrder!)
    val orderedHomeItems: List<HomeItem> = remember(
        visibleApps, config.pinnedPackages, config.folders, dockApps, folderedPackages,
        config.useNativeBharatApps, config.homeItemOrder
    ) {
        val pinned = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        val others = visibleApps.filter { app ->
            val inStockDock = !config.useNativeBharatApps && app in dockApps
            val replacedByNative = config.useNativeBharatApps &&
                (app.packageName == "com.android.settings" || BharatNativeAppMatcher.matchPackage(app.packageName, app.label) != null)
            !inStockDock && app !in pinned && app.packageName !in folderedPackages && !replacedByNative
        }
        val baseItems = mutableListOf<HomeItem>().apply {
            config.folders.forEach { add(HomeItem.Folder(it)) }
            if (config.useNativeBharatApps) {
                // Full 24-App Self-Contained BharatOS Built-In Ecosystem (Phone, Camera & BharatStore sit right in Dock!)
                add(HomeItem.NativeApp(BharatNativeApp.MESSAGES))
                add(HomeItem.NativeApp(BharatNativeApp.BROWSER))
                add(HomeItem.NativeApp(BharatNativeApp.FILES))
                add(HomeItem.NativeApp(BharatNativeApp.GALLERY))
                add(HomeItem.NativeApp(BharatNativeApp.VIDEO))
                add(HomeItem.NativeApp(BharatNativeApp.MEDIA_PLAYER))
                add(HomeItem.NativeApp(BharatNativeApp.CONTACTS))
                add(HomeItem.NativeApp(BharatNativeApp.RECORDER))
                add(HomeItem.NativeApp(BharatNativeApp.CALCULATOR))
                add(HomeItem.NativeApp(BharatNativeApp.CLOCK))
                add(HomeItem.NativeApp(BharatNativeApp.CALENDAR))
                add(HomeItem.NativeApp(BharatNativeApp.WEATHER))
                add(HomeItem.NativeApp(BharatNativeApp.NOTES))
                add(HomeItem.NativeApp(BharatNativeApp.COMPASS))
                add(HomeItem.NativeApp(BharatNativeApp.AI_ASSISTANT))
                add(HomeItem.NativeApp(BharatNativeApp.THEMES))
                add(HomeItem.NativeApp(BharatNativeApp.WALLPAPERS))
                add(HomeItem.NativeApp(BharatNativeApp.SECURITY))
                add(HomeItem.NativeApp(BharatNativeApp.PASSWORD_MANAGER))
                add(HomeItem.NativeApp(BharatNativeApp.DEVICE_MANAGER))
                add(HomeItem.NativeApp(BharatNativeApp.CLOUD))
            } else {
                add(HomeItem.NativeApp(BharatNativeApp.STORE))
                add(HomeItem.NativeApp(BharatNativeApp.WALLPAPERS))
            }
            pinned.forEach { add(HomeItem.App(it)) }
            others.forEach { add(HomeItem.App(it)) }
            add(HomeItem.ExitOriginalOs)
        }
        if (config.homeItemOrder.isEmpty()) {
            baseItems
        } else {
            val byKey = baseItems.associateBy { it.stableKey }
            val result = mutableListOf<HomeItem>()
            val seen = HashSet<String>()
            config.homeItemOrder.forEach { k ->
                byKey[k]?.let {
                    result.add(it)
                    seen.add(k)
                }
            }
            baseItems.forEach { item ->
                if (item.stableKey !in seen) result.add(item)
            }
            result
        }
    }

    fun moveHomeItemToSlot(itemKey: String, targetGlobalIndex: Int) {
        val keys = orderedHomeItems.map { it.stableKey }.toMutableList()
        val from = keys.indexOf(itemKey)
        if (from < 0) return
        val to = targetGlobalIndex.coerceIn(0, keys.lastIndex)
        if (to == from) return
        val moved = keys.removeAt(from)
        keys.add(to, moved)
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 14L)
        updateConfig(config.copy(homeItemOrder = keys))
    }

    // Split ALL Home items across HorizontalPager pages (+ Minus-One Bharat Hub at Page 0 when enabled!)
    val homePages: List<List<HomeItem>> = remember(orderedHomeItems, config.gridColumns) {
        val page0Cap = config.gridColumns * 2 // Primary Home has swipeable widgets + 2 rows of apps
        val extraCap = config.gridColumns * 4 // Additional pages have 4 full rows of apps
        val pages = mutableListOf<List<HomeItem>>()
        pages.add(orderedHomeItems.take(page0Cap))
        var idx = page0Cap
        while (idx < orderedHomeItems.size) {
            pages.add(orderedHomeItems.subList(idx, (idx + extraCap).coerceAtMost(orderedHomeItems.size)))
            idx += extraCap
        }
        if (pages.size == 1) {
            pages.add(listOf(HomeItem.ExitOriginalOs))
        }
        pages
    }

    val hubOffset = if (config.bharatHubEnabled) 1 else 0
    val totalPagerPages = homePages.size + hubOffset
    val pagerState = rememberPagerState(initialPage = hubOffset, pageCount = { totalPagerPages })

    LaunchedEffect(config.bharatHubEnabled) {
        val target = if (config.bharatHubEnabled) 1 else 0
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target.coerceIn(0, (totalPagerPages - 1).coerceAtLeast(0)))
        }
    }

    // Strict BackHandler: closes overlays or returns to Primary Home — NEVER exits BharatOS!
    BackHandler(enabled = true) {
        when {
            showAodSleep -> wakeFromSleepToLockScreen()
            timerBlockedApp != null -> timerBlockedApp = null
            screenshotBitmap != null -> screenshotBitmap = null
            showLiveOcr -> showLiveOcr = false
            showFilePocket -> showFilePocket = false
            showClipboardHistory -> showClipboardHistory = false
            showVolumePanel -> showVolumePanel = false
            showRecents -> showRecents = false
            miniWindowMode != null -> miniWindowMode = null
            pendingAuth != null -> pendingAuth = null
            showExitOsDialog -> showExitOsDialog = false
            showHomeQuickMenu -> showHomeQuickMenu = false
            addToFolderApp != null -> addToFolderApp = null
            expandedFolderId != null -> expandedFolderId = null
            contextMenuApp != null -> contextMenuApp = null
            showChargingAnim -> showChargingAnim = false
            showLockScreen -> { /* Stay on Lock Screen until fingerprint/PIN unlock */ }
            activeNativeApp != null -> activeNativeApp = null
            showWidgetGallery -> showWidgetGallery = false
            showWallpaperGallery -> showWallpaperGallery = false
            showHiddenSpace -> showHiddenSpace = false
            showSettings -> { showSettings = false; settingsStartPage = null }
            showControlCenter -> showControlCenter = false
            showNotificationCenter -> showNotificationCenter = false
            showEdgePanel -> showEdgePanel = false
            showSpotlight -> showSpotlight = false
            showAppDrawer -> showAppDrawer = false
            islandExpanded -> islandExpanded = false
            editHomeMode -> { editHomeMode = false; draggingKey = null }
            pagerState.currentPage != hubOffset -> scope.launch { pagerState.animateScrollToPage(hubOffset) }
        }
    }

    val animStiffness = if (config.reducedMotionEnabled) 1800f else (340f / config.animationSpeedScale.coerceIn(0.5f, 1.5f)).coerceIn(180f, 720f)
    val silkySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = animStiffness
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .bharatGrayscaleFilter(config.grayscaleFocusEnabled)
            .onSizeChanged { screenWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            // Multi-Touch Gestures: 3-Finger Swipe-Down/Hold Screenshot + 2-Finger Pinch-In Home Edit!
            .pointerInput(config.threeFingerScreenshot, editHomeMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinchStartDist = -1f
                    var threeStartY = -1f
                    var threeStartMs = 0L
                    var handledMulti = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (handledMulti) continue

                        if (pressed.size >= 3 && config.threeFingerScreenshot) {
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            val now = System.currentTimeMillis()
                            if (threeStartY < 0f) {
                                threeStartY = avgY
                                threeStartMs = now
                            } else {
                                val dy = avgY - threeStartY
                                if (dy > 92f) {
                                    handledMulti = true
                                    pressed.forEach { it.consume() }
                                    triggerCaptureScreenshot(cropMode = false)
                                } else if (now - threeStartMs > 460L && dy.absoluteValue < 55f) {
                                    handledMulti = true
                                    pressed.forEach { it.consume() }
                                    triggerCaptureScreenshot(cropMode = true)
                                }
                            }
                        } else if (pressed.size == 2) {
                            val d = (pressed[0].position - pressed[1].position).getDistance()
                            if (pinchStartDist < 0f) {
                                pinchStartDist = d
                            } else if (pinchStartDist - d > 78f) {
                                handledMulti = true
                                pressed.forEach { it.consume() }
                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 18L)
                                BharatSoundEngine.playFolderPop(config.uiSoundEffectsEnabled)
                                editHomeMode = true
                                showHomeQuickMenu = true
                            }
                        }
                    }
                }
            }
            .pointerInput(config.swipeLeftDownAction, config.swipeRightDownAction, config.threeFingerScreenshot) {
                var accumY = 0f
                var startX = 0f
                var startY = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        accumY = 0f
                        startX = offset.x
                        startY = offset.y
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (triggered) return@detectVerticalDragGestures
                        val anyOpen = showAppDrawer || showControlCenter || showNotificationCenter ||
                            showSettings || showWallpaperGallery || showWidgetGallery || showHomeQuickMenu ||
                            activeNativeApp != null || editHomeMode || draggingKey != null ||
                            showLockScreen || showAodSleep || showHiddenSpace || showRecents ||
                            screenshotBitmap != null || showFilePocket || showClipboardHistory || showLiveOcr
                        if (anyOpen) return@detectVerticalDragGestures

                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val startYFromBottom = ((h - startY) / h).coerceIn(0f, 1f)
                        accumY += dragAmount
                        if (accumY < -56f && BharatGestureEngine.isSafeFromSystemNavigation(BharatGestureTrigger.SWIPE_UP_BOTTOM, startYFromBottom)) {
                            val outcome = BharatGestureEngine.resolveAction(BharatGestureTrigger.SWIPE_UP_BOTTOM, config)
                            if (outcome.allowed && outcome.action == BharatGestureAction.OPEN_APP_DRAWER) {
                                triggered = true
                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                showAppDrawer = true
                            }
                        } else if (accumY > 64f) {
                            val trigger = if (startX >= screenWidthPx * 0.45f) {
                                BharatGestureTrigger.SWIPE_DOWN_TOP_RIGHT
                            } else {
                                BharatGestureTrigger.SWIPE_DOWN_TOP_LEFT
                            }
                            val outcome = BharatGestureEngine.resolveAction(trigger, config)
                            if (outcome.allowed) {
                                triggered = true
                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                when (outcome.action) {
                                    BharatGestureAction.OPEN_NOTIFICATION_CENTER -> showNotificationCenter = true
                                    BharatGestureAction.OPEN_SPOTLIGHT_SEARCH -> showSpotlight = true
                                    else -> showControlCenter = true
                                }
                            }
                        }
                    }
                )
            }
    ) {
        val animBudget = remember(config.animationSpeedScale, config.reducedMotionEnabled) {
            BharatAnimationService().computeAnimationBudget(config.animationSpeedScale, config.reducedMotionEnabled)
        }
        // Smooth iOS / HyperOS Home Depth Zoom-Out + Real-Time Android 12+ Backdrop Blur when any overlay opens!
        val overlayOpen = showControlCenter || showNotificationCenter || showAppDrawer ||
            showSettings || showWallpaperGallery || showWidgetGallery || showHomeQuickMenu ||
            showEdgePanel || showHiddenSpace || expandedFolderId != null || showRecents ||
            showFilePocket || showClipboardHistory || showLiveOcr || screenshotBitmap != null
        val backdropBlurDp by animateDpAsState(
            targetValue = when {
                showControlCenter -> config.ccBlurDp.coerceIn(0, 28).dp
                overlayOpen -> 16.dp
                else -> 0.dp
            },
            animationSpec = tween(durationMillis = if (animBudget.reducedMotionActive) 0 else (220 * animBudget.durationScale).toInt().coerceIn(110, 360)),
            label = "realtime_blur"
        )
        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropBlurDp > 0.5.dp) {
            Modifier.blur(backdropBlurDp)
        } else Modifier

        // Real HD Photo Wallpaper / Gallery Photo / Animated Live Weather Backdrop
        BharatWallpaperBackdrop(
            wallpaperId = config.wallpaperId,
            weather = weather,
            modifier = Modifier.fillMaxSize().then(blurMod),
            rev = config.customWallpaperRev
        )

        val homeScale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (overlayOpen) 0.93f else 1f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = animStiffness),
            label = "home_depth_scale"
        )
        val homeAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (overlayOpen) 0.65f else 1f,
            animationSpec = spring(dampingRatio = 0.90f, stiffness = animStiffness),
            label = "home_depth_alpha"
        )

        // ================= ULTRA-CLEAN HOME SCREEN =================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(blurMod)
                .graphicsLayer {
                    scaleX = homeScale
                    scaleY = homeScale
                    alpha = homeAlpha
                }
                .then(if (config.immersiveStatusBar) Modifier.padding(top = 10.dp) else Modifier.statusBarsPadding())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Fully Customizable BharatOS Status Bar (Net Speed, 4 Battery Styles, Privacy Dot) + Dynamic Island
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                if (!islandExpanded) {
                    BharatCustomStatusBar(
                        config = config,
                        timeText = timeText,
                        secondsText = secondsText,
                        metrics = metrics,
                        isCameraActive = activeNativeApp == BharatNativeApp.CAMERA,
                        onTapLeft = {
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            showNotificationCenter = true
                        },
                        onTapRight = {
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            showControlCenter = true
                        }
                    )
                }

                // Center Dynamic Island — Hidden completely when idle! Appears smoothly ONLY for Music, Zomato/Swiggy/Ride Live Activity, Timer, or Charging Watts
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasDynamicIslandActivity,
                    modifier = Modifier.align(Alignment.TopCenter),
                    enter = scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.8f, stiffness = animStiffness)) + fadeIn(),
                    exit = scaleOut(targetScale = 0.72f) + fadeOut()
                ) {
                    DynamicIslandBar(
                        expanded = islandExpanded,
                        metrics = metrics,
                        liveMedia = liveMedia,
                        liveActivity = liveActivity,
                        timerSeconds = timerSeconds,
                        timerRunning = timerRunning,
                        torchOn = torchOn,
                        nothingMono = config.nothingMonochrome,
                        lang = config.language,
                        onToggleExpand = { islandExpanded = !islandExpanded },
                        onStartTimerPreset = { sec -> timerSeconds = sec; timerRunning = true },
                        onToggleTimer = {
                            if (timerSeconds <= 0) timerSeconds = 60
                            timerRunning = !timerRunning
                        },
                        onToggleTorch = {
                            val next = !torchOn
                            if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) torchOn = next
                        },
                        onToggleMono = { updateConfig(config.copy(nothingMonochrome = !config.nothingMonochrome)) },
                        onOpenSettings = { islandExpanded = false; showSettings = true }
                    )
                }
            }

            // Floating Liquid Glass Home Edit & Direct Uninstall Bar
            val overUninstallZone = draggingKey?.startsWith("app:") == true && dragTotalY < -130f
            AnimatedVisibility(visible = editHomeMode || draggingKey != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                        .then(
                            if (overUninstallZone) {
                                Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(Color(0xFFDC2626))
                                    .border(1.5.dp, Color.White, RoundedCornerShape(50.dp))
                            } else {
                                Modifier.liquidGlass(config, RoundedCornerShape(50.dp))
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draggingKey?.startsWith("app:") == true) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DeleteForever, null, tint = if (overUninstallZone) Color.White else Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                            Text(
                                text = if (overUninstallZone) {
                                    if (config.language == "bn") "ছেড়ে দিন — সরাসরি আনইনস্টল হবে!" else "Release to Uninstall Now!"
                                } else {
                                    if (config.language == "bn") "উপরে টেনে ছাড়লে সরাসরি আনইনস্টল হবে" else "Drag up here to Uninstall • Drag anywhere to move"
                                },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = if (config.language == "bn") "টেনে আইকন সরান • ✕ চাপে আনইনস্টল" else "Drag icons anywhere • Tap ✕ to uninstall",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(Color(0xFF138808))
                                .clickable { editHomeMode = false; draggingKey = null }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (config.language == "bn") "✓ সম্পন্ন" else "✓ Done",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val jiggleTransition = rememberInfiniteTransition(label = "jiggle")
            val jiggleAngle by jiggleTransition.animateFloat(
                initialValue = -1.7f,
                targetValue = 1.7f,
                animationSpec = infiniteRepeatable(tween(130), RepeatMode.Reverse),
                label = "jiggle_deg"
            )

            // Middle: Smooth Multi-Page HorizontalPager (Minus-One Bharat Hub + Home Pages + Free 2D Drag & Drop!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (loadingApps) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(Strings.get(config.language, "loading_apps"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                } else {
                    val accentCol = activeAccent
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = draggingKey == null,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        if (config.bharatHubEnabled && pageIndex == 0) {
                            BharatHubMinusOneScreen(
                                config = config,
                                metrics = metrics,
                                weather = weather,
                                pocketCount = filePocketItems.size,
                                onUpdateNote = { updateConfig(config.copy(quickNote = it)) },
                                onToggleGrayscaleFocus = {
                                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                    updateConfig(config.copy(grayscaleFocusEnabled = !config.grayscaleFocusEnabled))
                                },
                                onOpenGameMode = {
                                    gameModeActive = !gameModeActive
                                    gameModeTitle = if (config.language == "bn") "গেম স্পেস" else "Game Space"
                                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                },
                                onOpenFilePocket = { showFilePocket = true },
                                onOpenOcr = { showLiveOcr = true },
                                onOpenMiniWindow = { miniWindowMode = MiniWindowMode.CALCULATOR },
                                onOpenSettings = { target ->
                                    settingsStartPage = target
                                    showSettings = true
                                },
                                onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) }
                            )
                        } else {
                            val homeIdx = (pageIndex - hubOffset).coerceAtLeast(0)
                            val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue
                            val pageScale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.05f)
                            val pageAlpha = 1f - (pageOffset.coerceIn(0f, 1f) * 0.25f)

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = pageScale
                                        scaleY = pageScale
                                        alpha = pageAlpha
                                    }
                                    .pointerInput(config.doubleTapToLock, editHomeMode) {
                                        detectTapGestures(
                                            onTap = {
                                                if (editHomeMode) {
                                                    editHomeMode = false
                                                    draggingKey = null
                                                }
                                            },
                                            onDoubleTap = {
                                                if (!editHomeMode && config.doubleTapToLock) triggerDoubleTapSleep()
                                            },
                                            onLongPress = {
                                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
                                                BharatSoundEngine.playFolderPop(config.uiSoundEffectsEnabled)
                                                showHomeQuickMenu = true
                                            }
                                        )
                                    }
                                    .padding(horizontal = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Samsung One UI One-Handed Reachability Spacer (pulls top icons into thumb zone!)
                                if (config.oneHandedLayout) {
                                    Spacer(modifier = Modifier.height(64.dp))
                                }
                                // Primary Home Page (homeIdx == 0) displays the Swipeable 15+ Interactive Liquid Glass Widget Deck!
                                if (homeIdx == 0) {
                                    HomeWidgetDeck(
                                        config = config,
                                        timeText = timeText,
                                        secondsText = secondsText,
                                        dateText = dateText,
                                        weather = weather,
                                        metrics = metrics,
                                        liveMedia = liveMedia,
                                        torchOn = torchOn,
                                        timerSeconds = timerSeconds,
                                        timerRunning = timerRunning,
                                        smartWidgetPage = smartWidgetPage,
                                        editMode = editHomeMode,
                                        onCycleSmartStack = { smartWidgetPage = (smartWidgetPage + 1) % 3 },
                                        onToggleTorch = {
                                            val next = !torchOn
                                            if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) torchOn = next
                                        },
                                        onStartTimerPreset = { sec -> timerSeconds = sec; timerRunning = true },
                                        onToggleTimer = {
                                            if (timerSeconds <= 0) timerSeconds = 60
                                            timerRunning = !timerRunning
                                        },
                                        onOpenLockScreen = { showLockScreen = true },
                                        onOpenNativeApp = { openNativeApp(it) },
                                        onOpenWidgetPicker = { showWidgetGallery = true },
                                        onOpenClockSettings = {
                                            settingsStartPage = "clock"
                                            showSettings = true
                                        },
                                        onUpdateConfig = { updateConfig(it) },
                                        onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) }
                                    )
                                }

                                // === BULLETPROOF GRID-LEVEL 2D DRAG-AND-DROP HOME GRID ===
                                val itemsOnPage = homePages.getOrElse(homeIdx) { emptyList() }
                                val rows = itemsOnPage.chunked(config.gridColumns)
                                val iconDp = config.appIconSizeDp.coerceIn(38, if (config.gridColumns >= 6) 46 else if (config.gridColumns == 5) 56 else 72).dp
                                val pageStartGlobalIdx = if (homeIdx == 0) 0 else (config.gridColumns * 2) + (homeIdx - 1) * (config.gridColumns * 4)

                                var gridW by remember(homeIdx) { mutableFloatStateOf(1f) }
                                var gridH by remember(homeIdx) { mutableFloatStateOf(1f) }
                                val latestPageItems by rememberUpdatedState(itemsOnPage)
                                val latestCols by rememberUpdatedState(config.gridColumns)
                                val latestEditMode by rememberUpdatedState(editHomeMode)
                                val latestHaptics by rememberUpdatedState(config.hapticFeedbackEnabled)
                                val latestPageStart by rememberUpdatedState(pageStartGlobalIdx)
                                val latestTotalItems by rememberUpdatedState(orderedHomeItems.size)
                                val latestTotalPagerPages by rememberUpdatedState(totalPagerPages)
                                val latestHubOffset by rememberUpdatedState(hubOffset)
                                val latestCurrentPage by rememberUpdatedState(pagerState.currentPage)

                                fun handleHomeItemTap(tapped: HomeItem) {
                                    when (tapped) {
                                        is HomeItem.Folder -> {
                                            BharatSoundEngine.playFolderPop(config.uiSoundEffectsEnabled)
                                            expandedFolderId = tapped.folder.id
                                        }
                                        is HomeItem.App -> handleLaunchApp(tapped.app)
                                        is HomeItem.NativeApp -> openNativeApp(tapped.nativeApp)
                                        HomeItem.ExitOriginalOs -> showExitOsDialog = true
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged {
                                            gridW = it.width.toFloat().coerceAtLeast(1f)
                                            gridH = it.height.toFloat().coerceAtLeast(1f)
                                        }
                                        .pointerInput(homeIdx) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = true)
                                                val cols = latestCols.coerceAtLeast(1)
                                                val count = latestPageItems.size
                                                if (count == 0) return@awaitEachGesture
                                                val rowCount = ((count + cols - 1) / cols).coerceAtLeast(1)
                                                val cW = (gridW / cols).coerceAtLeast(1f)
                                                val cH = (gridH / rowCount).coerceAtLeast(1f)

                                                val startCol = (down.position.x / cW).toInt().coerceIn(0, cols - 1)
                                                val startRow = (down.position.y / cH).toInt().coerceIn(0, rowCount - 1)
                                                val startItem = latestPageItems.getOrNull(startRow * cols + startCol)
                                                    ?: return@awaitEachGesture

                                                val slop = viewConfiguration.touchSlop
                                                var curPos = down.position
                                                var startedDrag = false

                                                if (latestEditMode) {
                                                    val outcome = withTimeoutOrNull(180L) {
                                                        var res: Boolean? = null
                                                        while (res == null) {
                                                            val ev = awaitPointerEvent()
                                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                            if (!ch.pressed) {
                                                                res = false
                                                            } else if ((ch.position - down.position).getDistance() > slop * 0.45f) {
                                                                curPos = ch.position
                                                                ch.consume()
                                                                res = true
                                                            }
                                                        }
                                                        res
                                                    }
                                                    startedDrag = outcome != false
                                                } else {
                                                    val outcome = withTimeoutOrNull(260L) {
                                                        var res: String? = null
                                                        while (res == null) {
                                                            val ev = awaitPointerEvent()
                                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                            if (!ch.pressed) {
                                                                res = "tap"
                                                            } else if ((ch.position - down.position).getDistance() > slop) {
                                                                res = "scroll"
                                                            }
                                                        }
                                                        res
                                                    }
                                                    when (outcome) {
                                                        "tap" -> {
                                                            handleHomeItemTap(startItem)
                                                            return@awaitEachGesture
                                                        }
                                                        "scroll" -> return@awaitEachGesture
                                                        else -> startedDrag = true
                                                    }
                                                }

                                                if (!startedDrag) {
                                                    if (startItem is HomeItem.App) contextMenuApp = startItem.app
                                                    return@awaitEachGesture
                                                }

                                                // === ACTIVE 2D DRAG (STAYS ALIVE ACROSS ALL SWAPS!) ===
                                                editHomeMode = true
                                                draggingKey = startItem.stableKey
                                                dragFingerOffset = curPos
                                                dragTotalY = 0f
                                                if (latestHaptics) DeviceSystemHelper.vibrateHaptic(context, 24L)

                                                var lastPos = curPos
                                                var lastPageHopAt = 0L
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) {
                                                        val uninstallNow = draggingKey?.startsWith("app:") == true && dragTotalY < -115f
                                                        if (uninstallNow && startItem is HomeItem.App) {
                                                            AppRepository.requestUninstall(context, startItem.app.packageName)
                                                        }
                                                        draggingKey = null
                                                        dragTotalY = 0f
                                                        break
                                                    }
                                                    val delta = ch.position - lastPos
                                                    lastPos = ch.position
                                                    curPos = ch.position
                                                    dragFingerOffset = curPos
                                                    dragTotalY += delta.y
                                                    ch.consume()

                                                    val nowMs = System.currentTimeMillis()
                                                    // Cross-page edge drag hop (never hops into Minus-One Bharat Hub!)
                                                    if (curPos.x > gridW - 36f && latestCurrentPage < latestTotalPagerPages - 1 && nowMs - lastPageHopAt > 650L) {
                                                        lastPageHopAt = nowMs
                                                        val targetIdx = (latestPageStart + latestPageItems.size).coerceAtMost(latestTotalItems - 1)
                                                        moveHomeItemToSlot(startItem.stableKey, targetIdx)
                                                        scope.launch { pagerState.animateScrollToPage((latestCurrentPage + 1).coerceAtMost(latestTotalPagerPages - 1)) }
                                                    } else if (curPos.x < 36f && latestCurrentPage > latestHubOffset && nowMs - lastPageHopAt > 650L) {
                                                        lastPageHopAt = nowMs
                                                        val targetIdx = (latestPageStart - 1).coerceAtLeast(0)
                                                        moveHomeItemToSlot(startItem.stableKey, targetIdx)
                                                        scope.launch { pagerState.animateScrollToPage((latestCurrentPage - 1).coerceAtLeast(latestHubOffset)) }
                                                    } else if (dragTotalY > -110f) {
                                                        val liveCols = latestCols.coerceAtLeast(1)
                                                        val liveCount = latestPageItems.size.coerceAtLeast(1)
                                                        val liveRows = ((liveCount + liveCols - 1) / liveCols).coerceAtLeast(1)
                                                        val liveCW = (gridW / liveCols).coerceAtLeast(1f)
                                                        val liveCH = (gridH / liveRows).coerceAtLeast(1f)
                                                        val tCol = (curPos.x / liveCW).toInt().coerceIn(0, liveCols - 1)
                                                        val tRow = (curPos.y / liveCH).toInt().coerceIn(0, liveRows - 1)
                                                        val tLocal = (tRow * liveCols + tCol).coerceIn(0, liveCount - 1)
                                                        val curLocal = latestPageItems.indexOfFirst { it.stableKey == startItem.stableKey }
                                                        if (curLocal >= 0 && tLocal != curLocal) {
                                                            moveHomeItemToSlot(startItem.stableKey, latestPageStart + tLocal)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rows.forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                for (colIdx in 0 until config.gridColumns) {
                                                    val item = rowItems.getOrNull(colIdx)
                                                    val isBeingDragged = item != null && draggingKey == item.stableKey

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .graphicsLayer {
                                                                alpha = if (isBeingDragged) 0.22f else 1f
                                                                rotationZ = if (editHomeMode && !isBeingDragged) jiggleAngle else 0f
                                                            }
                                                            .then(
                                                                if (isBeingDragged) Modifier
                                                                    .clip(RoundedCornerShape(18.dp))
                                                                    .border(1.5.dp, Color(0xFFFF9933).copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                                                                else Modifier
                                                            ),
                                                        contentAlignment = Alignment.TopCenter
                                                    ) {
                                                        when (item) {
                                                            is HomeItem.Folder -> {
                                                                HomeFolderCell(
                                                                    folder = item.folder,
                                                                    allApps = visibleApps,
                                                                    nothingMono = config.nothingMonochrome,
                                                                    config = config,
                                                                    iconSize = iconDp,
                                                                    enableInternalClick = false,
                                                                    onLaunchDirectApp = if (item.folder.enlarged && !editHomeMode) { { handleLaunchApp(it) } } else null,
                                                                    onClick = { expandedFolderId = item.folder.id }
                                                                )
                                                            }
                                                            is HomeItem.App -> {
                                                                val timerExpired = DailyUsageTracker.isLimitReached(context, item.app.packageName, config)
                                                                Box(contentAlignment = Alignment.TopCenter) {
                                                                    AppIconCell(
                                                                        app = item.app,
                                                                        nothingMono = config.nothingMonochrome,
                                                                        showLabel = config.showAppLabels,
                                                                        iconSize = iconDp,
                                                                        iconShapeMode = config.iconShapeMode,
                                                                        iconThemeMode = config.iconThemeMode,
                                                                        iconInnerScale = config.iconInnerScale,
                                                                        labelSizeSp = config.iconLabelSizeSp,
                                                                        accentColor = accentCol,
                                                                        glassConfig = config,
                                                                        enableInternalClick = false,
                                                                        unreadCount = if (item.app.packageName == "com.android.settings") 0 else (unreadCountsByPkg[item.app.packageName] ?: 0),
                                                                        badgeStyle = config.notifBadgeStyle,
                                                                        forceGrayscale = timerExpired,
                                                                        customLabel = config.customAppLabels[item.app.packageName],
                                                                        isSuperIcon = item.stableKey in config.superIconKeys,
                                                                        onClick = {},
                                                                        onLongClick = {}
                                                                    )
                                                                    if (editHomeMode && !isBeingDragged) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopStart)
                                                                                .offset(x = 2.dp, y = (-2).dp)
                                                                                .size(22.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(0xFFEF4444))
                                                                                .border(1.5.dp, Color.White, CircleShape)
                                                                                .clickable { AppRepository.requestUninstall(context, item.app.packageName) },
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Icon(Icons.Rounded.Close, contentDescription = "Uninstall", tint = Color.White, modifier = Modifier.size(13.dp))
                                                                        }
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .offset(x = (-2).dp, y = (-2).dp)
                                                                                .size(22.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(0xCC111827))
                                                                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                                                                .clickable { contextMenuApp = item.app },
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(13.dp))
                                                                        }
                                                                    } else if (item.app.packageName == "com.android.settings" && availableOtaUpdate?.isUpdateAvailable == true) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .offset(x = (-4).dp, y = (-2).dp)
                                                                                .size(19.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(0xFFEF4444))
                                                                                .border(1.5.dp, Color.White, CircleShape),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            Text("1", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, lineHeight = 10.sp)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            is HomeItem.NativeApp -> {
                                                                BharatNativeAppTile(
                                                                    nativeApp = item.nativeApp,
                                                                    nothingMono = config.nothingMonochrome,
                                                                    showLabel = config.showAppLabels,
                                                                    iconSize = iconDp,
                                                                    iconShapeMode = config.iconShapeMode,
                                                                    lang = config.language,
                                                                    config = config,
                                                                    activeAccent = accentCol,
                                                                    isSuperIcon = item.stableKey in config.superIconKeys,
                                                                    enableInternalClick = false,
                                                                    onClick = {}
                                                                )
                                                            }
                                                            HomeItem.ExitOriginalOs -> {
                                                                ExitOsAppTile(
                                                                    nothingMono = config.nothingMonochrome,
                                                                    showLabel = config.showAppLabels,
                                                                    iconSize = iconDp,
                                                                    iconShapeMode = config.iconShapeMode,
                                                                    lang = config.language,
                                                                    config = config,
                                                                    enableInternalClick = false,
                                                                    onClick = {}
                                                                )
                                                            }
                                                            null -> Spacer(modifier = Modifier.size(iconDp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Floating Elevated Drag Icon tracking finger pixel-for-pixel in 360°!
                                    val floatingItem = draggingKey?.let { key -> orderedHomeItems.firstOrNull { it.stableKey == key } }
                                    if (floatingItem != null && pagerState.currentPage == pageIndex) {
                                        val halfPx = ((config.appIconSizeDp + 16) * density) / 2f
                                        Box(
                                            modifier = Modifier
                                                .zIndex(99f)
                                                .width((config.appIconSizeDp + 24).dp)
                                                .graphicsLayer {
                                                    translationX = dragFingerOffset.x - halfPx
                                                    translationY = dragFingerOffset.y - halfPx
                                                    scaleX = 1.18f
                                                    scaleY = 1.18f
                                                }
                                                .liquidGlass(config, RoundedCornerShape(22.dp), borderWidth = 1.5.dp)
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when (floatingItem) {
                                                is HomeItem.Folder -> HomeFolderCell(floatingItem.folder, visibleApps, config.nothingMonochrome, config, iconDp, enableInternalClick = false, onClick = {})
                                                is HomeItem.App -> AppIconCell(
                                                    app = floatingItem.app,
                                                    nothingMono = config.nothingMonochrome,
                                                    showLabel = config.showAppLabels,
                                                    iconSize = iconDp,
                                                    iconShapeMode = config.iconShapeMode,
                                                    iconThemeMode = config.iconThemeMode,
                                                    iconInnerScale = config.iconInnerScale,
                                                    labelSizeSp = config.iconLabelSizeSp,
                                                    accentColor = accentCol,
                                                    glassConfig = config,
                                                    enableInternalClick = false,
                                                    customLabel = config.customAppLabels[floatingItem.app.packageName],
                                                    isSuperIcon = floatingItem.stableKey in config.superIconKeys,
                                                    onClick = {},
                                                    onLongClick = {}
                                                )
                                                is HomeItem.NativeApp -> BharatNativeAppTile(floatingItem.nativeApp, config.nothingMonochrome, config.showAppLabels, iconDp, config.iconShapeMode, config.language, config, activeAccent = accentCol, enableInternalClick = false, onClick = {})
                                                HomeItem.ExitOriginalOs -> ExitOsAppTile(config.nothingMonochrome, config.showAppLabels, iconDp, config.iconShapeMode, config.language, config, enableInternalClick = false, onClick = {})
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom: Clean iOS Page Dots + 4-5 Slot Liquid Glass Dock + iOS Recents Gesture Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Smooth iOS Page Indicator Dots (Saffron dot marks Minus-One Bharat Hub!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalPagerPages) { i ->
                        val active = pagerState.currentPage == i
                        val isHubDot = config.bharatHubEnabled && i == 0
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 18.dp else 6.dp,
                            animationSpec = spring(stiffness = animStiffness),
                            label = "page_dot"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active && isHubDot -> Color(0xFFFF9933)
                                        active -> Color.White
                                        isHubDot -> Color(0xFFFF9933).copy(alpha = 0.55f)
                                        else -> Color.White.copy(alpha = 0.36f)
                                    }
                                )
                                .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                        )
                    }
                }

                // Liquid / Frosted Glass Dock (4 or 5 Apps!)
                val dockIconDp = config.appIconSizeDp.coerceIn(42, if (config.dockSlotCount >= 5) 50 else 58).dp
                val dockShape = resolveAppIconShape(config.iconShapeMode, config.nothingMonochrome || config.iconThemeMode == 3)
                val dockAccent = activeAccent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(config, RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(22, 34).dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.useNativeBharatApps) {
                        val nativeDock = if (config.dockSlotCount >= 5) {
                            listOf(BharatNativeApp.PHONE, BharatNativeApp.CAMERA, BharatNativeApp.GALLERY, BharatNativeApp.STORE)
                        } else {
                            listOf(BharatNativeApp.PHONE, BharatNativeApp.CAMERA, BharatNativeApp.STORE)
                        }
                        nativeDock.forEach { nativeApp ->
                            BharatNativeAppTile(
                                nativeApp = nativeApp,
                                nothingMono = config.nothingMonochrome,
                                showLabel = false,
                                iconSize = dockIconDp,
                                iconShapeMode = config.iconShapeMode,
                                lang = config.language,
                                config = config,
                                onClick = { openNativeApp(nativeApp) }
                            )
                        }
                    } else {
                        dockApps.take((config.dockSlotCount - 1).coerceIn(3, 4)).forEach { app ->
                            AppIconCell(
                                app = app,
                                nothingMono = config.nothingMonochrome,
                                showLabel = false,
                                iconSize = dockIconDp,
                                iconShapeMode = config.iconShapeMode,
                                iconThemeMode = config.iconThemeMode,
                                iconInnerScale = config.iconInnerScale,
                                accentColor = dockAccent,
                                glassConfig = config,
                                unreadCount = unreadCountsByPkg[app.packageName] ?: 0,
                                badgeStyle = config.notifBadgeStyle,
                                onClick = { handleLaunchApp(app) },
                                onLongClick = { editHomeMode = true }
                            )
                        }
                    }

                    // Native BharatOS Settings Icon + Live Red Dot Update Notification Badge
                    Box(contentAlignment = Alignment.Center) {
                        val isHeritageIcons = config.iconThemeMode == 6
                        Box(
                            modifier = Modifier
                                .size(dockIconDp)
                                .then(
                                    when {
                                        isHeritageIcons -> Modifier.clip(dockShape)
                                            .background(Brush.linearGradient(listOf(Color(0xFF43131A), Color(0xFF1A1012), Color(0xFF2B1C0E))))
                                            .border(1.5.dp, HeritageAntiqueGold, dockShape)
                                        config.iconThemeMode == 1 -> Modifier.liquidGlass(config, dockShape, borderWidth = 1.2.dp)
                                        else -> Modifier.clip(dockShape)
                                            .background(
                                                if (config.nothingMonochrome || config.iconThemeMode == 3) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                                                else Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), dockShape)
                                    }
                                )
                                .clickable {
                                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                    settingsStartPage = null
                                    showSettings = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isHeritageIcons) {
                                Heritage1857CustomGlyph(kind = "settings", iconSize = dockIconDp)
                            } else {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(dockIconDp * 0.52f))
                            }
                        }
                        if (availableOtaUpdate?.isUpdateAvailable == true) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .size(19.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "1",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }
                }

                // Sleek iOS Gesture Pill Bar (Tap or Drag Up -> iOS Card-Style Recent Apps & RAM Cleaner!)
                Box(
                    modifier = Modifier
                        .width(124.dp)
                        .height(14.dp)
                        .pointerInput(Unit) {
                            var dy = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dy = 0f },
                                onVerticalDrag = { _, amt ->
                                    dy += amt
                                    if (dy < -24f) {
                                        dy = 0f
                                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                        showRecents = true
                                    }
                                }
                            )
                        }
                        .clickable {
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            showRecents = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                    )
                }
            }
        }

        // Smart Sidebar Right-Edge Handle (Tap or Drag Left -> Translucent Smart Sidebar!)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(bottom = 60.dp)
                .width(10.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                .background(Color.White.copy(alpha = 0.45f))
                .clickable {
                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                    showEdgePanel = true
                }
        )

        // ================= SILKY SPRING OVERLAYS =================
        AnimatedVisibility(
            visible = showAppDrawer,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = animStiffness)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerOverlay(
                apps = visibleApps,
                config = config,
                unreadCounts = unreadCountsByPkg,
                onToggleCategoryMode = { cat -> updateConfig(config.copy(drawerCategoryMode = cat)) },
                onLaunchApp = { handleLaunchApp(it) },
                onLongClickApp = { contextMenuApp = it },
                onDismiss = { showAppDrawer = false }
            )
        }

        AnimatedVisibility(
            visible = showSpotlight,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = silkySpring),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            SpotlightSearchOverlay(
                apps = visibleApps,
                config = config,
                unreadCounts = unreadCountsByPkg,
                onOpenSettingsPage = { pageKey ->
                    settingsStartPage = pageKey
                    showSettings = true
                },
                onLaunchApp = { handleLaunchApp(it) },
                onLongClickApp = { contextMenuApp = it },
                onDismiss = { showSpotlight = false }
            )
        }

        AnimatedVisibility(
            visible = showEdgePanel,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = animStiffness)) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            SmartSidebarOverlay(
                apps = visibleApps,
                config = config,
                torchOn = torchOn,
                gameModeActive = gameModeActive,
                onToggleTorch = {
                    val next = !torchOn
                    if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) torchOn = next
                },
                onCycleTorchLevel = {
                    val nextLvl = (config.torchBrightnessLevel % 3) + 1
                    updateConfig(config.copy(torchBrightnessLevel = nextLvl))
                    if (torchOn) DeviceSystemHelper.setTorchWithLevel(context, true, nextLvl)
                },
                onTakeScreenshot = { triggerCaptureScreenshot(cropMode = false) },
                onTakePartialScreenshot = { triggerCaptureScreenshot(cropMode = true) },
                onOpenMiniWindow = { mode -> miniWindowMode = mode },
                onOpenFilePocket = { showFilePocket = true },
                onOpenClipboard = { showClipboardHistory = true },
                onOpenLiveOcr = { showLiveOcr = true },
                onOpenRecents = { showRecents = true },
                onToggleGameMode = {
                    gameModeActive = !gameModeActive
                    gameModeTitle = if (config.language == "bn") "ভারত গেম স্পেস" else "Bharat Game Space"
                },
                onLaunchApp = { handleLaunchApp(it) },
                onDismiss = { showEdgePanel = false }
            )
        }

        AnimatedVisibility(
            visible = showControlCenter,
            enter = slideInVertically(
                initialOffsetY = { -it / 4 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = animStiffness)
            ) + scaleIn(initialScale = 0.94f, animationSpec = silkySpring) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it / 4 }) + scaleOut(targetScale = 0.94f) + fadeOut()
        ) {
            IosControlCenterOverlay(
                config = config,
                metrics = metrics,
                liveMedia = liveMedia,
                brightnessFraction = brightnessFraction,
                torchOn = torchOn,
                rotationLocked = rotationLocked,
                ccViewModel = ccViewModel,
                screenRecordState = screenRecordState,
                onBrightnessChange = { v ->
                    brightnessFraction = v
                    activity?.window?.let { BharatBrightnessController.updateWindowBrightness(it, v) }
                    BharatBrightnessController.updateSystemBrightness(context, v)
                },
                onVolumeChange = { v ->
                    DeviceSystemHelper.setMediaVolumeFraction(context, v)
                    metrics = DeviceSystemHelper.readMetrics(context)
                },
                onToggleTorch = {
                    val next = !torchOn
                    if (flashlightManager.setFlashlight(next, config.torchBrightnessLevel).isSuccess) {
                        torchOn = next
                    } else if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) {
                        torchOn = next
                    }
                },
                onToggleRotationLock = { rotationLocked = !rotationLocked },
                onToggleMono = { updateConfig(config.copy(nothingMonochrome = !config.nothingMonochrome)) },
                onCycleFocusMode = {
                    val entries = RoutineMode.entries
                    val nextMode = entries[(entries.indexOf(config.routineMode) + 1) % entries.size]
                    updateConfig(config.copy(routineMode = nextMode))
                },
                onStartQuickTimer = {
                    timerSeconds = 180
                    timerRunning = true
                    islandExpanded = true
                },
                onOpenLockScreen = { showLockScreen = true },
                onOpenHiddenVault = { pendingAuth = PendingAuthAction.OpenHiddenSpace },
                onOpenSpotlight = { showSpotlight = true },
                onOpenSettings = { showSettings = true },
                onOpenNativeCamera = { activeNativeApp = BharatNativeApp.CAMERA },
                onOpenNativeCalculator = { activeNativeApp = BharatNativeApp.CALCULATOR },
                onTakeScreenshot = { triggerCaptureScreenshot(cropMode = false) },
                onToggleGameMode = {
                    gameModeActive = !gameModeActive
                    gameModeTitle = if (config.language == "bn") "ভারত গেম স্পেস" else "Bharat Game Space"
                },
                onOpenRecorder = { activeNativeApp = BharatNativeApp.RECORDER },
                onToggleScreenRecord = { triggerScreenRecordToggle() },
                onSetTorchLevel = { lvl ->
                    updateConfig(config.copy(torchBrightnessLevel = lvl))
                    if (torchOn) flashlightManager.setFlashlight(true, lvl)
                },
                onToggleAutoBrightness = {
                    val nextAuto = !config.autoBrightnessEnabled
                    BharatBrightnessController.setAutoBrightness(context, nextAuto)
                    updateConfig(config.copy(autoBrightnessEnabled = nextAuto))
                },
                onOpenAiAssistant = { activeNativeApp = BharatNativeApp.AI_ASSISTANT },
                onUpdateConfig = { updateConfig(it) },
                onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) },
                onDismiss = { showControlCenter = false }
            )
        }

        AnimatedVisibility(
            visible = showNotificationCenter,
            enter = slideInVertically(
                initialOffsetY = { -it / 4 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = animStiffness)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it / 4 }) + fadeOut()
        ) {
            BharatNotificationCenterOverlay(
                timeText = timeText,
                dateText = dateText,
                weather = weather,
                notifications = liveNotifications,
                lang = config.language,
                config = config,
                onOpenControlCenter = { showControlCenter = true },
                onDismiss = { showNotificationCenter = false }
            )
        }

        // iOS Card-Style Recent Apps Multitasking Switcher + RAM Cleaner + Dual Apps!
        AnimatedVisibility(
            visible = showRecents,
            enter = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = silkySpring),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            RecentsCardStackOverlay(
                recentPackages = recentPackages,
                allApps = visibleApps,
                config = config,
                metrics = metrics,
                onLaunchApp = { handleLaunchApp(it) },
                onToggleLockRecent = { pkg ->
                    val next = if (pkg in config.lockedRecentPkgs) config.lockedRecentPkgs - pkg else config.lockedRecentPkgs + pkg
                    updateConfig(config.copy(lockedRecentPkgs = next))
                },
                onClearUnlockedRecents = {
                    recentPackages = recentPackages.filter { it in config.lockedRecentPkgs }
                    metrics = DeviceSystemHelper.readMetrics(context)
                },
                onOpenMiniWindow = { mode -> miniWindowMode = mode },
                onDismiss = { showRecents = false }
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn() + scaleIn(initialScale = 0.95f, animationSpec = silkySpring),
            exit = fadeOut() + scaleOut(targetScale = 0.95f)
        ) {
            BharatOSSettingsScreen(
                config = config,
                allApps = allApps,
                metrics = metrics,
                weather = weather,
                brightnessFraction = brightnessFraction,
                onBrightnessChange = { v ->
                    brightnessFraction = v
                    DeviceSystemHelper.setWindowBrightness(context, v)
                },
                onVolumeChange = { v ->
                    DeviceSystemHelper.setMediaVolumeFraction(context, v)
                    metrics = DeviceSystemHelper.readMetrics(context)
                },
                onUpdateConfig = { updateConfig(it) },
                onOpenWallpaperGallery = { showWallpaperGallery = true },
                onOpenWidgetGallery = { showWidgetGallery = true },
                onOpenBharatStore = { activeNativeApp = BharatNativeApp.STORE },
                onOpenThemeStudio = { activeNativeApp = BharatNativeApp.THEMES },
                onOpenPasswordVault = { activeNativeApp = BharatNativeApp.PASSWORD_MANAGER },
                onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) },
                onEnterHomeEditMode = { editHomeMode = true },
                onPreviewEdgeLighting = { edgeLightActive = true },
                initialPageKey = settingsStartPage,
                availableOtaUpdate = availableOtaUpdate,
                onOtaChecked = { availableOtaUpdate = if (it?.isUpdateAvailable == true) it else null },
                onPreviewLockScreen = { showLockScreen = true },
                onPreviewAodSleep = { triggerDoubleTapSleep() },
                onPreviewCharging = { showChargingAnim = true },
                onOpenHiddenSpace = { pendingAuth = PendingAuthAction.OpenHiddenSpace },
                onOpenZenMode = { showSettings = false; showZenMode = true },
                onPreviewBootAnim = { showSettings = false; showBootAnim = true },
                onPreviewSetupWizard = { showSettings = false; showFirstTimeWizard = true },
                onPreviewPostUpdate = { showSettings = false; showPostUpdateAnim = true },
                onDismiss = {
                    showSettings = false
                    settingsStartPage = null
                }
            )
        }

        AnimatedVisibility(
            visible = showWallpaperGallery,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = animStiffness)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
        ) {
            WallpaperGalleryOverlay(
                config = config,
                weather = weather,
                timeText = timeText,
                dateText = dateText,
                onUpdateConfig = { updateConfig(it) },
                onDismiss = { showWallpaperGallery = false }
            )
        }

        AnimatedVisibility(
            visible = showWidgetGallery,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = animStiffness)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
        ) {
            WidgetGalleryOverlay(
                config = config,
                onUpdateConfig = { updateConfig(it) },
                onOpenClockCustomizer = {
                    settingsStartPage = "clock"
                    showSettings = true
                },
                onDismiss = { showWidgetGallery = false }
            )
        }

        // Sleek Liquid Glass Home Quick Customizer Sheet (Long-press or 2-Finger Pinch-In on Home Screen!)
        AnimatedVisibility(
            visible = showHomeQuickMenu,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val bn = config.language == "bn"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showHomeQuickMenu = false }
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(config, RoundedCornerShape(30.dp), opacityBoost = 0.18f)
                        .clickable(enabled = false) {}
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (bn) "✨ BharatOS কাস্টমাইজ করুন" else "✨ Customize BharatOS",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeQuickActionTile(Icons.Rounded.Wallpaper, if (bn) "HD ওয়ালপেপার" else "Wallpapers", Color(0xFFFF9933), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; showWallpaperGallery = true
                        }
                        HomeQuickActionTile(Icons.Rounded.Widgets, if (bn) "১৫+ উইজেট" else "15+ Widgets", Color(0xFF10B981), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; showWidgetGallery = true
                        }
                        HomeQuickActionTile(Icons.Rounded.Schedule, if (bn) "হোম ক্লক" else "Home Clock", Color(0xFF38BDF8), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; settingsStartPage = "clock"; showSettings = true
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeQuickActionTile(Icons.Rounded.AutoAwesome, if (bn) "আইকন ও গ্লাস" else "Icons & Glass", Color(0xFFA855F7), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; settingsStartPage = "icons"; showSettings = true
                        }
                        HomeQuickActionTile(Icons.Rounded.PhonelinkLock, if (bn) "লক স্ক্রিন" else "Lock Screen", Color(0xFFEC4899), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; settingsStartPage = "lock"; showSettings = true
                        }
                        HomeQuickActionTile(Icons.Rounded.OpenWith, if (bn) "আইকন সাজান" else "Move Icons", Color(0xFFF59E0B), Modifier.weight(1f)) {
                            showHomeQuickMenu = false; editHomeMode = true
                        }
                    }
                }
            }
        }

        // Native Built-In BharatOS Flagship Apps Suite (Camera, Phone, Contacts, Gallery, BharatStore, Calculator, Clock, Notes)
        AnimatedVisibility(
            visible = activeNativeApp != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = silkySpring),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            when (activeNativeApp) {
                BharatNativeApp.CAMERA -> {
                    BharatCameraApp(
                        config = config,
                        onOpenGallery = { activeNativeApp = BharatNativeApp.GALLERY },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.PHONE -> {
                    BharatPhoneContactsApp(
                        config = config,
                        initialTab = 0,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CONTACTS -> {
                    BharatPhoneContactsApp(
                        config = config,
                        initialTab = 2,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.MESSAGES -> {
                    BharatMessagesApp(
                        config = config,
                        activeAccent = activeAccent,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.FILES -> {
                    BharatFilesApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.RECORDER -> {
                    BharatRecorderApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.BROWSER -> {
                    BharatBrowserApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.MEDIA_PLAYER -> {
                    BharatMediaPlayerApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.GALLERY -> {
                    BharatGalleryApp(
                        config = config,
                        onSetAsWallpaper = {
                            updateConfig(
                                config.copy(
                                    wallpaperId = WallpaperEngine.CUSTOM_PHOTO,
                                    customWallpaperRev = System.currentTimeMillis()
                                )
                            )
                        },
                        onOpenCamera = { activeNativeApp = BharatNativeApp.CAMERA },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.STORE -> {
                    BharatStoreApp(
                        config = config,
                        installedApps = allApps,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CALCULATOR -> {
                    BharatCalculatorApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CLOCK -> {
                    BharatClockApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.NOTES -> {
                    BharatNotesApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.VIDEO -> {
                    BharatVideoApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CALENDAR -> {
                    BharatCalendarApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.WEATHER -> {
                    BharatWeatherApp(
                        config = config,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.COMPASS -> {
                    BharatCompassApp(
                        config = config,
                        metrics = metrics,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.SECURITY -> {
                    BharatSecurityApp(
                        config = config,
                        allApps = allApps,
                        onOpenHiddenVault = { activeNativeApp = null; pendingAuth = PendingAuthAction.OpenHiddenSpace },
                        onOpenPasswordVault = { activeNativeApp = BharatNativeApp.PASSWORD_MANAGER },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.THEMES -> {
                    BharatThemesApp(
                        config = config,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CLOUD -> {
                    BharatCloudApp(
                        config = config,
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.AI_ASSISTANT -> {
                    BharatAiAssistantApp(
                        config = config,
                        metrics = metrics,
                        allApps = allApps,
                        onOpenSettingsPage = { key ->
                            settingsStartPage = key.takeIf { it != "root" }
                            showSettings = true
                        },
                        onToggleTorch = {
                            val next = !torchOn
                            if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) torchOn = next
                        },
                        onLockScreen = { showLockScreen = true },
                        onUpdateConfig = { updateConfig(it) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.PASSWORD_MANAGER -> {
                    BharatPasswordManagerApp(
                        config = config,
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.DEVICE_MANAGER -> {
                    BharatDeviceManagerApp(
                        config = config,
                        metrics = metrics,
                        onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) },
                        onDismiss = { activeNativeApp = null }
                    )
                }
                else -> {}
            }
        }

        AnimatedVisibility(
            visible = showHiddenSpace,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = silkySpring),
            exit = fadeOut()
        ) {
            HiddenSpaceOverlay(
                hiddenApps = hiddenAppsList,
                nothingMono = config.nothingMonochrome,
                lang = config.language,
                onLaunchApp = { AppRepository.launchApp(context, it) },
                onUnhideApp = { pkg -> updateConfig(config.copy(hiddenPackages = config.hiddenPackages - pkg)) },
                onDismiss = { showHiddenSpace = false }
            )
        }

        val activeFolder = config.folders.firstOrNull { it.id == expandedFolderId }
        AnimatedVisibility(
            visible = activeFolder != null,
            enter = fadeIn() + scaleIn(initialScale = 0.88f, animationSpec = silkySpring),
            exit = fadeOut() + scaleOut(targetScale = 0.88f)
        ) {
            activeFolder?.let { folder ->
                FolderExpandedOverlay(
                    folder = folder,
                    allApps = visibleApps,
                    nothingMono = config.nothingMonochrome,
                    lang = config.language,
                    onLaunchApp = { handleLaunchApp(it) },
                    onRename = { newName ->
                        val updated = config.folders.map { if (it.id == folder.id) it.copy(name = newName) else it }
                        updateConfig(config.copy(folders = updated))
                    },
                    onRemoveApp = { pkg ->
                        val updated = config.folders.map {
                            if (it.id == folder.id) it.copy(packages = it.packages - pkg) else it
                        }
                        updateConfig(config.copy(folders = updated))
                    },
                    onDeleteFolder = {
                        updateConfig(config.copy(folders = config.folders.filterNot { it.id == folder.id }))
                    },
                    onToggleEnlarged = {
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        val updated = config.folders.map {
                            if (it.id == folder.id) it.copy(enlarged = !it.enlarged) else it
                        }
                        updateConfig(config.copy(folders = updated))
                    },
                    onDismiss = { expandedFolderId = null }
                )
            }
        }

        AnimatedVisibility(
            visible = showLockScreen,
            enter = fadeIn(),
            exit = fadeOut() + scaleOut(targetScale = 1.05f)
        ) {
            BharatLockScreenOverlay(
                config = config,
                timeText = timeText,
                dateText = dateText,
                weather = weather,
                notifications = liveNotifications,
                torchOn = torchOn,
                metrics = metrics,
                onToggleTorch = {
                    val next = !torchOn
                    if (DeviceSystemHelper.setTorchWithLevel(context, next, config.torchBrightnessLevel)) torchOn = next
                },
                onUnlock = {
                    BharatSoundEngine.playUnlockChime(config.uiSoundEffectsEnabled)
                    showLockScreen = false
                    if (config.autoShuffleWallpaper) {
                        val nextWp = WallpaperEngine.catalog.random().id
                        updateConfig(config.copy(wallpaperId = nextWp))
                    }
                },
                onDoubleTapSleep = {
                    if (config.doubleTapToLock) triggerDoubleTapSleep()
                },
                onOpenCamera = {
                    showLockScreen = false
                    if (config.useNativeBharatApps) {
                        activeNativeApp = BharatNativeApp.CAMERA
                    } else {
                        DeviceSystemHelper.openCamera(context)
                    }
                },
                onLockShortcutAction = { id ->
                    when (id) {
                        "phone" -> activeNativeApp = BharatNativeApp.PHONE
                        "calculator" -> activeNativeApp = BharatNativeApp.CALCULATOR
                        "store" -> activeNativeApp = BharatNativeApp.STORE
                        "notes" -> activeNativeApp = BharatNativeApp.NOTES
                        "camera" -> activeNativeApp = BharatNativeApp.CAMERA
                    }
                }
            )
        }

        // OLED Sleep / Always-On Display Overlay — Double-Tap wakes straight into BharatOS Lock Screen!
        AnimatedVisibility(
            visible = showAodSleep,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BharatAodOverlay(
                timeText = timeText,
                dateText = dateText,
                batteryPct = metrics.batteryPct,
                charging = metrics.isCharging,
                showAodClock = config.aodEnabled,
                bn = config.language == "bn",
                useDotMatrix = config.lockClockStyle == LockClockStyle.NOTHING_DOT || config.nothingMonochrome,
                ownerInfo = config.lockScreenOwnerInfo,
                notifCount = liveNotifications.size,
                liveMedia = liveMedia,
                onWake = { wakeFromSleepToLockScreen() }
            )
        }

        AnimatedVisibility(
            visible = showChargingAnim,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            ChargingAnimationOverlay(
                style = config.chargingStyle,
                metrics = metrics,
                lang = config.language,
                onDismiss = { showChargingAnim = false }
            )
        }

        if (showExitOsDialog) {
            ExitOriginalOsDialog(
                lang = config.language,
                onSwitchDefaultLauncher = { DeviceSystemHelper.openHomeLauncherSettings(context) },
                onMinimizeToOriginalOs = { DeviceSystemHelper.exitToOriginalOs(context) },
                onDismiss = { showExitOsDialog = false }
            )
        }

        contextMenuApp?.let { selectedApp ->
            val pinned = selectedApp.packageName in config.pinnedPackages
            val locked = selectedApp.packageName in config.lockedPackages
            val superKey = "app:${selectedApp.packageName}"
            val isSuper = superKey in config.superIconKeys
            AppContextDialog(
                app = selectedApp,
                isPinned = pinned,
                isLocked = locked,
                lang = config.language,
                customLabel = config.customAppLabels[selectedApp.packageName],
                config = config,
                isSuperIcon = isSuper,
                onToggleSuperIcon = {
                    val nextSuper = if (isSuper) config.superIconKeys - superKey else config.superIconKeys + superKey
                    updateConfig(config.copy(superIconKeys = nextSuper))
                },
                onRenameApp = { newName ->
                    val nextMap = config.customAppLabels.toMutableMap()
                    if (newName.isBlank() || newName == selectedApp.label) nextMap.remove(selectedApp.packageName)
                    else nextMap[selectedApp.packageName] = newName
                    updateConfig(config.copy(customAppLabels = nextMap))
                },
                onQuickShortcut = { key ->
                    when (key) {
                        "selfie", "video" -> activeNativeApp = BharatNativeApp.CAMERA
                        "dial" -> activeNativeApp = BharatNativeApp.PHONE
                        "contacts" -> activeNativeApp = BharatNativeApp.CONTACTS
                        "new_note" -> activeNativeApp = BharatNativeApp.NOTES
                        "mini" -> miniWindowMode = MiniWindowMode.CALCULATOR
                    }
                },
                onTogglePin = {
                    val updated = if (pinned) config.pinnedPackages - selectedApp.packageName
                    else listOf(selectedApp.packageName) + config.pinnedPackages
                    updateConfig(config.copy(pinnedPackages = updated))
                },
                onAddToFolder = { addToFolderApp = selectedApp },
                onToggleLock = {
                    val updated = if (locked) config.lockedPackages - selectedApp.packageName
                    else config.lockedPackages + selectedApp.packageName
                    updateConfig(config.copy(lockedPackages = updated))
                },
                onHideApp = {
                    updateConfig(config.copy(hiddenPackages = config.hiddenPackages + selectedApp.packageName))
                },
                onOpenInfo = { AppRepository.openAppInfo(context, selectedApp.packageName) },
                onUninstall = { AppRepository.requestUninstall(context, selectedApp.packageName) },
                onDismiss = { contextMenuApp = null }
            )
        }

        addToFolderApp?.let { targetApp ->
            AddToFolderDialog(
                app = targetApp,
                folders = config.folders,
                lang = config.language,
                onAddToExisting = { folderId ->
                    val updated = config.folders.map { f ->
                        if (f.id == folderId && targetApp.packageName !in f.packages) {
                            f.copy(packages = f.packages + targetApp.packageName)
                        } else f
                    }
                    updateConfig(config.copy(folders = updated))
                },
                onCreateNew = { name ->
                    val newFolder = AppFolder(
                        id = "f_${System.currentTimeMillis()}",
                        name = name,
                        packages = listOf(targetApp.packageName)
                    )
                    updateConfig(config.copy(folders = config.folders + newFolder))
                },
                onDismiss = { addToFolderApp = null }
            )
        }

        pendingAuth?.let { action ->
            val title = when (action) {
                is PendingAuthAction.LaunchLockedApp -> action.app.label
                PendingAuthAction.OpenHiddenSpace -> if (config.language == "bn") "হাইডেন স্পেস ভল্ট" else "Hidden Space Vault"
            }
            AppLockAuthOverlay(
                title = title,
                expectedPin = config.appLockPin,
                useBiometric = config.useBiometricLock,
                lang = config.language,
                onUnlocked = {
                    val act = pendingAuth
                    pendingAuth = null
                    when (act) {
                        is PendingAuthAction.LaunchLockedApp -> AppRepository.launchApp(context, act.app)
                        PendingAuthAction.OpenHiddenSpace -> showHiddenSpace = true
                        null -> {}
                    }
                },
                onDismiss = { pendingAuth = null }
            )
        }

        // === v2.5.7 FLOATING TOOLS, CAPTURE, GAME MODE, VOLUME & EDGE LIGHTING OVERLAYS ===
        FloatingMiniWindowOverlay(
            mode = miniWindowMode,
            config = config,
            onUpdateNote = { updateConfig(config.copy(quickNote = it)) },
            onDismiss = { miniWindowMode = null }
        )

        BharatGameModeHud(
            active = gameModeActive,
            gameTitle = gameModeTitle,
            config = config,
            metrics = metrics,
            onUpdateConfig = { updateConfig(it) },
            onRamBoost = { metrics = DeviceSystemHelper.readMetrics(context) },
            onCaptureScreenshot = { triggerCaptureScreenshot(cropMode = false) },
            onExitGameMode = { gameModeActive = false }
        )

        // OnePlus OxygenOS Zen Mode Deep Focus Overlay
        AnimatedVisibility(visible = showZenMode, enter = fadeIn(), exit = fadeOut()) {
            OxygenZenModeOverlay(
                config = config,
                onOpenEmergencyDialer = { showZenMode = false; activeNativeApp = BharatNativeApp.PHONE },
                onDismiss = { showZenMode = false }
            )
        }

        // Bharat OS 3.0 Minimal Dark + Glowing Gold Sparks Restart Boot Sequence (matches AOSP bootanimation.zip!)
        AnimatedVisibility(visible = showBootAnim, enter = fadeIn(), exit = fadeOut(tween(420))) {
            Bharat30RestartBootAnimation(
                bn = config.language == "bn",
                onFinish = { showBootAnim = false }
            )
        }

        // Bharat OS 3.0 Post-Update Celebration (Plays automatically ONCE after upgrading to Kranti 1857!)
        AnimatedVisibility(visible = showPostUpdateAnim, enter = fadeIn(), exit = fadeOut(tween(460))) {
            Bharat30PostUpdateCelebration(
                bn = config.language == "bn",
                onDone = {
                    showPostUpdateAnim = false
                    if (config.lastSeenVersionCode < currentBuildCode) {
                        updateConfig(config.copy(lastSeenVersionCode = currentBuildCode))
                    }
                }
            )
        }

        // Bharat OS 3.0 First-Time Download Cinematic Kranti 1857 Welcome & 6-Step Setup Wizard
        AnimatedVisibility(visible = showFirstTimeWizard, enter = fadeIn(), exit = fadeOut(tween(480))) {
            Bharat30FirstTimeSetupWizard(
                config = config,
                onUpdateConfig = { updateConfig(it) },
                onComplete = { finalized ->
                    updateConfig(finalized.copy(firstLaunchCompleted = true, lastSeenVersionCode = currentBuildCode))
                    showFirstTimeWizard = false
                }
            )
        }

        SmartClipboardBanner(
            copiedText = copiedClipText,
            config = config,
            onSaveToPocket = { txt -> addTextToPocket(txt) },
            onOpenHistory = { copiedClipText = null; showClipboardHistory = true },
            onDismiss = { copiedClipText = null }
        )

        if (showFilePocket) {
            FilePocketAndClipboardModal(
                titleBn = "📂 ইউনিভার্সাল ফাইল পকেট",
                titleEn = "📂 Universal File Pocket",
                items = filePocketItems,
                config = config,
                onAddTextItem = { txt -> addTextToPocket(txt) },
                onDeleteItem = { id -> filePocketItems = filePocketItems.filterNot { it.id == id } },
                onDismiss = { showFilePocket = false }
            )
        }

        if (showClipboardHistory) {
            FilePocketAndClipboardModal(
                titleBn = "📋 স্মার্ট ক্লিপবোর্ড হিস্ট্রি",
                titleEn = "📋 Smart Clipboard History",
                items = clipboardHistory,
                config = config,
                onAddTextItem = { txt ->
                    val entry = FilePocketItem("clip_${System.currentTimeMillis()}", "Note", textContent = txt)
                    clipboardHistory = (listOf(entry) + clipboardHistory).take(20)
                },
                onDeleteItem = { id -> clipboardHistory = clipboardHistory.filterNot { it.id == id } },
                onDismiss = { showClipboardHistory = false }
            )
        }

        ScreenshotStudioOverlay(
            bitmap = screenshotBitmap,
            startInCropMode = screenshotStartCrop,
            config = config,
            onSavedToPocket = { uri ->
                val item = FilePocketItem(
                    id = "ss_${System.currentTimeMillis()}",
                    label = if (config.language == "bn") "স্ক্রিনশট" else "Screenshot",
                    imageUri = uri
                )
                filePocketItems = (listOf(item) + filePocketItems).take(25)
            },
            onOpenOcr = { showLiveOcr = true },
            onDismiss = { screenshotBitmap = null }
        )

        if (showLiveOcr) {
            val ocrSeed = remember(timeText, dateText, weather, config.quickNote, copiedClipText) {
                buildString {
                    appendLine("Bharat OS 3.0 • Kranti 1857 Edition")
                    appendLine("$dateText • $timeText")
                    appendLine("${weather.city.nameEn}: ${weather.tempC}°C (${weather.labelEn})")
                    if (config.quickNote.isNotBlank()) appendLine(config.quickNote)
                    if (!copiedClipText.isNullOrBlank()) appendLine(copiedClipText)
                }.trim()
            }
            LiveOcrExtractorModal(
                config = config,
                screenSummaryText = ocrSeed,
                onSaveToPocket = { txt -> addTextToPocket(txt) },
                onDismiss = { showLiveOcr = false }
            )
        }

        timerBlockedApp?.let { blocked ->
            val limit = config.appTimersMinutes[blocked.packageName] ?: 60
            val used = DailyUsageTracker.getUsedMinutes(context, blocked.packageName)
            AppTimerLimitDialog(
                appName = config.customAppLabels[blocked.packageName] ?: blocked.label,
                packageName = blocked.packageName,
                limitMinutes = limit,
                usedMinutes = used,
                config = config,
                onDismiss = { timerBlockedApp = null },
                onGrantFiveMinutes = {
                    DailyUsageTracker.grantBonusMinutes(context, blocked.packageName, 5)
                    timerBlockedApp = null
                    handleLaunchApp(blocked)
                }
            )
        }

        GlassVolumePanelOverlay(
            visible = showVolumePanel,
            config = config,
            allApps = visibleApps,
            volumeTriggerTick = volumeKeyTick,
            onUpdateConfig = { updateConfig(it) },
            onDismiss = { showVolumePanel = false }
        )

        // Smart Notification Edge Lighting Glow (perimeter neon ring on incoming notifications!)
        EdgeLightingOverlay(
            visible = edgeLightActive && config.edgeLightingEnabled && !showAodSleep,
            paletteIndex = config.edgeLightingColorIdx,
            modifier = Modifier.fillMaxSize()
        )

        // 1857 Heritage Light Parchment Subtle Atmospheric Tint (non-interactive)
        if (config.heritageLightMode && !showAodSleep) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HeritageParchment.copy(alpha = 0.12f))
            )
        }

        // System-Wide Reading Mode Warm Paper Filter (non-interactive)
        if (config.displayColorProfile == 2 && !showAodSleep) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFDFB982).copy(alpha = 0.20f))
            )
        }

        // System-Wide Eye Comfort / Night Shift Warm Filter Overlay (non-interactive)
        if (config.eyeComfortEnabled && !showAodSleep) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF8C1A).copy(alpha = (config.eyeComfortIntensity * 0.42f).coerceIn(0.04f, 0.30f)))
            )
        }

        // System-Wide Extra Dim Night Screen Dimmer Overlay (non-interactive)
        if (config.extraDimEnabled && !showAodSleep) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f))
            )
        }

        // Developer Options: Live Choreographer FPS + Panel Mode Pill
        if (config.showLiveFpsOverlay && !showAodSleep) {
            var devLiveFps by remember { mutableIntStateOf(metrics.currentRefreshHz) }
            DisposableEffect(Unit) {
                var frames = 0
                var startNs = 0L
                val ch = android.view.Choreographer.getInstance()
                val cb = object : android.view.Choreographer.FrameCallback {
                    override fun doFrame(frameTimeNanos: Long) {
                        if (startNs == 0L) startNs = frameTimeNanos
                        frames++
                        val ms = (frameTimeNanos - startNs) / 1_000_000L
                        if (ms >= 500L) {
                            devLiveFps = ((frames * 1000f) / ms).toInt().coerceIn(1, 240)
                            frames = 0
                            startNs = frameTimeNanos
                        }
                        ch.postFrameCallback(this)
                    }
                }
                ch.postFrameCallback(cb)
                onDispose { ch.removeFrameCallback(cb) }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 34.dp, end = 12.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0A0F18))
                    .border(1.dp, Color(0xFF34D399), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$devLiveFps FPS / ${metrics.currentRefreshHz}Hz",
                    color = Color(0xFF34D399),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        }
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Built-In Flagship BharatOS System App Tile (all 14 self-contained micro-apps!). */
@Composable
private fun BharatNativeAppTile(
    nativeApp: BharatNativeApp,
    nothingMono: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    iconShapeMode: Int,
    lang: String,
    config: LauncherConfig? = null,
    activeAccent: Color? = null,
    isSuperIcon: Boolean = false,
    enableInternalClick: Boolean = true,
    onClick: () -> Unit
) {
    val mono = nothingMono || config?.iconThemeMode == 3
    val effectiveSize = if (isSuperIcon) (iconSize * 1.18f).coerceAtMost(78.dp) else iconSize
    val customCorner = config?.iconCornerRadiusDp ?: 16
    val shape = when {
        mono || iconShapeMode == 2 -> CircleShape
        iconShapeMode == 0 && customCorner != 16 -> RoundedCornerShape(customCorner.dp)
        else -> resolveAppIconShape(iconShapeMode, mono)
    }
    val accent = activeAccent ?: OS_ACCENT_COLORS.getOrElse(config?.accentColorIndex ?: 0) { Color(0xFFFF9933) }
    val borderW = (config?.iconBorderWidthDp ?: 1.0f).coerceIn(0f, 2.5f).dp
    val shadowMod = if (config?.iconShadowEnabled != false) {
        Modifier.graphicsLayer {
            shadowElevation = if (isSuperIcon) 14f else 8f
            this.shape = shape
            clip = false
        }
    } else Modifier

    val isHeritageBronze = config?.iconThemeMode == 6
    val boxMod = when (config?.iconThemeMode ?: 0) {
        1 -> if (config != null) shadowMod.size(effectiveSize).liquidGlass(config, shape, borderWidth = borderW.coerceAtLeast(0.8.dp)) else shadowMod.size(effectiveSize).clip(shape).background(Color.White.copy(alpha = 0.2f))
        2 -> shadowMod.size(effectiveSize).clip(shape).background(Color(0xEE11151E)).border(borderW, nativeApp.gradStart.copy(alpha = 0.55f), shape)
        3 -> shadowMod.size(effectiveSize).clip(shape).background(Color(0xE816181D)).border(borderW, Color.White.copy(alpha = 0.3f), shape)
        4 -> shadowMod.size(effectiveSize).clip(shape).background(accent.copy(alpha = 0.26f)).border(borderW.coerceAtLeast(1.dp), accent, shape)
        5 -> shadowMod.size(effectiveSize).clip(shape).background(Color(0xCC0D121D)).border((borderW + 0.6.dp), accent, shape)
        6 -> shadowMod
            .size(effectiveSize)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF47141C), Color(0xFF1A1012), Color(0xFF2D1D0F))))
            .border(1.5.dp, HeritageAntiqueGold, shape)
        else -> shadowMod
            .size(effectiveSize)
            .clip(shape)
            .background(
                if (mono) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                else Brush.linearGradient(listOf(nativeApp.gradStart, nativeApp.gradEnd))
            )
            .border(if (isSuperIcon) 1.5.dp else borderW, if (isSuperIcon) accent else Color.White.copy(alpha = 0.28f), shape)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (enableInternalClick) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = boxMod,
            contentAlignment = Alignment.Center
        ) {
            val heritageKind = if (isHeritageBronze) hasHeritageCustomGlyph(nativeApp) else null
            if (heritageKind != null) {
                Heritage1857CustomGlyph(kind = heritageKind, iconSize = effectiveSize)
            } else {
                Icon(
                    imageVector = nativeApp.icon,
                    contentDescription = nativeApp.labelEn,
                    tint = when (config?.iconThemeMode) {
                        6 -> Color(0xFFFFE08A)
                        2 -> nativeApp.gradStart
                        else -> Color.White
                    },
                    modifier = Modifier.size(effectiveSize * 0.50f)
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (lang == "bn") nativeApp.labelBn else nativeApp.labelEn,
                color = Color.White,
                fontSize = ((config?.iconLabelSizeSp ?: 11) * (config?.fontSizeScale ?: 1f)).coerceIn(9f, 16f).sp,
                fontFamily = HybridDesignEngine.resolveFontFamily(config?.systemFontStyle ?: 0),
                fontWeight = if (isSuperIcon) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Built-In App Icon on Home Screen for cleanly exiting BharatOS back to the phone's Original OS. */
@Composable
private fun ExitOsAppTile(
    nothingMono: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    iconShapeMode: Int,
    lang: String,
    config: LauncherConfig? = null,
    enableInternalClick: Boolean = true,
    onClick: () -> Unit
) {
    val mono = nothingMono || config?.iconThemeMode == 3
    val shape = resolveAppIconShape(iconShapeMode, mono)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (enableInternalClick) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .then(
                    if (config?.iconThemeMode == 1) Modifier.liquidGlass(config, shape, borderWidth = 1.2.dp)
                    else Modifier.clip(shape)
                        .background(
                            if (mono) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                            else Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFFD71921)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "Original OS", tint = Color.White, modifier = Modifier.size(iconSize * 0.48f))
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (lang == "bn") "অরিজিনাল OS" else "Original OS",
                color = Color.White,
                fontSize = (config?.iconLabelSizeSp ?: 11).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


