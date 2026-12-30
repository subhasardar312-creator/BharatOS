package com.bharatos.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
        enableEdgeToEdge()

        // Request highest available display refresh rate (90Hz/120Hz/144Hz)
        DeviceSystemHelper.requestMaxRefreshRate(this)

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
                    wakeTick = wakeLockTick.intValue
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            DeviceSystemHelper.requestMaxRefreshRate(this)
            applyImmersiveMode(this, LauncherPrefs(this).load().immersiveStatusBar)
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
fun BharatOSLauncherRoot(reloadKey: Int, powerPlugTick: Int, wakeTick: Int) {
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
    var islandExpanded by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(180) }
    var timerRunning by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var rotationLocked by remember { mutableStateOf(true) }
    var brightnessFraction by remember { mutableFloatStateOf(0.88f) }
    var smartWidgetPage by remember { mutableIntStateOf(0) }

    // Dynamic Island completely hidden unless enabled in Settings AND a live activity (Music / Zomato / Swiggy / Timer) runs!
    val hasDynamicIslandActivity = config.dynamicIslandEnabled && (
        (liveMedia.hasActiveSession && liveMedia.isPlaying) ||
            liveActivity != null ||
            timerRunning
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

    LaunchedEffect(config.highRefreshRate120Hz) {
        if (config.highRefreshRate120Hz && activity != null) {
            DeviceSystemHelper.requestMaxRefreshRate(activity)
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
    var showExitOsDialog by remember { mutableStateOf(false) }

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

    fun triggerDoubleTapSleep() {
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 18L)
        showControlCenter = false
        showNotificationCenter = false
        showAppDrawer = false
        showEdgePanel = false
        showSpotlight = false
        showLockScreen = true
        if (config.doubleTapLockMode == 0 && BharatLockAccessibilityService.isRunning(context)) {
            if (!BharatLockAccessibilityService.lockHardwareScreen()) {
                showAodSleep = true
            }
        } else {
            showAodSleep = true
        }
    }

    fun wakeFromSleepToLockScreen() {
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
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

    // Auto-show Super-Fast Charging Animation on charger plug-in
    LaunchedEffect(powerPlugTick) {
        if (powerPlugTick > 0 && config.showChargingAnimOnPlug) {
            metrics = DeviceSystemHelper.readMetrics(context)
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
        if (app.packageName in config.lockedPackages) {
            pendingAuth = PendingAuthAction.LaunchLockedApp(app)
            return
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
            val locale = if (config.language == "bn") Locale("bn", "IN") else Locale("en", "IN")
            val timeFmt = if (config.use24HourClock) "HH:mm" else "hh:mm"
            timeText = SimpleDateFormat(timeFmt, Locale.US).format(now)
            secondsText = SimpleDateFormat("ss", Locale.US).format(now)
            dateText = SimpleDateFormat("EEE, d MMM", locale).format(now)
            if (timerRunning && timerSeconds > 0) {
                timerSeconds--
                if (timerSeconds == 0) timerRunning = false
            }
            metrics = DeviceSystemHelper.readMetrics(context)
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
            .take(3)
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
                // BharatOS's own flagship built-in apps on Home (Phone, Camera & BharatStore sit right in the Liquid Glass Dock!)
                add(HomeItem.NativeApp(BharatNativeApp.CONTACTS))
                add(HomeItem.NativeApp(BharatNativeApp.GALLERY))
                add(HomeItem.NativeApp(BharatNativeApp.CALCULATOR))
                add(HomeItem.NativeApp(BharatNativeApp.CLOCK))
                add(HomeItem.NativeApp(BharatNativeApp.NOTES))
                add(HomeItem.NativeApp(BharatNativeApp.WALLPAPERS))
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

    // Split ALL Home items across HorizontalPager pages (Swipe right/left for more apps!)
    val homePages: List<List<HomeItem>> = remember(orderedHomeItems, config.gridColumns) {
        val page0Cap = config.gridColumns * 2 // Page 0 has swipeable widgets + 2 rows of apps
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

    val pagerState = rememberPagerState(pageCount = { homePages.size })

    // Strict BackHandler: closes overlays or returns to Home Page 0 — NEVER exits BharatOS!
    BackHandler(enabled = true) {
        when {
            showAodSleep -> wakeFromSleepToLockScreen()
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
            pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    val silkySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                var accumY = 0f
                var startX = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        accumY = 0f
                        startX = offset.x
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (triggered) return@detectVerticalDragGestures
                        val anyOpen = showAppDrawer || showControlCenter || showNotificationCenter ||
                            showSettings || showWallpaperGallery || showWidgetGallery || showHomeQuickMenu ||
                            activeNativeApp != null || editHomeMode || draggingKey != null ||
                            showLockScreen || showAodSleep || showHiddenSpace
                        if (anyOpen) return@detectVerticalDragGestures

                        accumY += dragAmount
                        if (accumY < -56f) {
                            // Swipe UP anywhere -> Smooth All Apps Drawer!
                            triggered = true
                            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 12L)
                            showAppDrawer = true
                        } else if (accumY > 64f) {
                            // Swipe DOWN: Right Half -> iOS Control Center | Left Half -> Notification Center
                            triggered = true
                            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 12L)
                            if (startX >= screenWidthPx * 0.45f) {
                                showControlCenter = true
                            } else {
                                showNotificationCenter = true
                            }
                        }
                    }
                )
            }
    ) {
        // Real HD Photo Wallpaper / Gallery Photo / Animated Live Weather Backdrop
        BharatWallpaperBackdrop(
            wallpaperId = config.wallpaperId,
            weather = weather,
            modifier = Modifier.fillMaxSize(),
            rev = config.customWallpaperRev
        )

        // Smooth iOS / HyperOS Home Depth Zoom-Out when any overlay opens
        val overlayOpen = showControlCenter || showNotificationCenter || showAppDrawer ||
            showSettings || showWallpaperGallery || showWidgetGallery || showHomeQuickMenu ||
            showEdgePanel || showHiddenSpace || expandedFolderId != null
        val homeScale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (overlayOpen) 0.93f else 1f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 320f),
            label = "home_depth_scale"
        )
        val homeAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (overlayOpen) 0.65f else 1f,
            animationSpec = spring(dampingRatio = 0.90f, stiffness = 340f),
            label = "home_depth_alpha"
        )

        // ================= ULTRA-CLEAN HOME SCREEN =================
        Column(
            modifier = Modifier
                .fillMaxSize()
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
            // Top Custom BharatOS Status Bar + Clean Dynamic Island (No 3-line Tune icon, No BharatOS heading!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                if (!islandExpanded) {
                    // Left Status: Live Time (Tap -> BharatOS Notification Center)
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(CircleShape)
                            .clickable { showNotificationCenter = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = timeText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Right Status: 5G + Wi-Fi + Battery % (Tap -> iOS Control Center)
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(CircleShape)
                            .clickable { showControlCenter = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("5G", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${metrics.batteryPct}%",
                            color = if (metrics.isCharging) Color(0xFF34D399) else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Center Dynamic Island — Hidden completely when idle! Appears smoothly ONLY for Music, Zomato/Swiggy/Ride Live Activity, or Timer
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasDynamicIslandActivity,
                    modifier = Modifier.align(Alignment.TopCenter),
                    enter = scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f)) + fadeIn(),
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
                            if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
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

            // Middle: Smooth Multi-Page HorizontalPager (Swipe Right/Left for More Apps + Free 2D Drag & Drop!)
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
                    val accentCol = OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Color(0xFFFF9933) }
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = draggingKey == null,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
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
                                            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 18L)
                                            showHomeQuickMenu = true
                                        }
                                    )
                                }
                                .padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Page 0 displays the Swipeable 14+ Interactive Liquid Glass Widget Deck!
                            if (pageIndex == 0) {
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
                                        if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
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
                            val itemsOnPage = homePages.getOrElse(pageIndex) { emptyList() }
                            val rows = itemsOnPage.chunked(config.gridColumns)
                            val iconDp = config.appIconSizeDp.coerceIn(38, if (config.gridColumns >= 6) 46 else if (config.gridColumns == 5) 56 else 72).dp
                            val pageStartGlobalIdx = if (pageIndex == 0) 0 else (config.gridColumns * 2) + (pageIndex - 1) * (config.gridColumns * 4)

                            var gridW by remember(pageIndex) { mutableFloatStateOf(1f) }
                            var gridH by remember(pageIndex) { mutableFloatStateOf(1f) }
                            val latestPageItems by rememberUpdatedState(itemsOnPage)
                            val latestCols by rememberUpdatedState(config.gridColumns)
                            val latestEditMode by rememberUpdatedState(editHomeMode)
                            val latestHaptics by rememberUpdatedState(config.hapticFeedbackEnabled)
                            val latestPageStart by rememberUpdatedState(pageStartGlobalIdx)
                            val latestTotalItems by rememberUpdatedState(orderedHomeItems.size)
                            val latestPageCount by rememberUpdatedState(homePages.size)
                            val latestCurrentPage by rememberUpdatedState(pagerState.currentPage)

                            fun handleHomeItemTap(tapped: HomeItem) {
                                when (tapped) {
                                    is HomeItem.Folder -> expandedFolderId = tapped.folder.id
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
                                    .pointerInput(pageIndex) {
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
                                                // In Jiggle Edit Mode: moving slightly starts instant drag; short tap opens options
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
                                                // Normal Mode: hold 260ms to lift & drag freely; quick tap opens app; quick swipe flips pages!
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
                                                // Cross-page edge drag hop (hold near far left/right edge)
                                                if (curPos.x > gridW - 36f && latestCurrentPage < latestPageCount - 1 && nowMs - lastPageHopAt > 650L) {
                                                    lastPageHopAt = nowMs
                                                    val targetIdx = (latestPageStart + latestPageItems.size).coerceAtMost(latestTotalItems - 1)
                                                    moveHomeItemToSlot(startItem.stableKey, targetIdx)
                                                    scope.launch { pagerState.animateScrollToPage((latestCurrentPage + 1).coerceAtMost(latestPageCount - 1)) }
                                                } else if (curPos.x < 36f && latestCurrentPage > 0 && nowMs - lastPageHopAt > 650L) {
                                                    lastPageHopAt = nowMs
                                                    val targetIdx = (latestPageStart - 1).coerceAtLeast(0)
                                                    moveHomeItemToSlot(startItem.stableKey, targetIdx)
                                                    scope.launch { pagerState.animateScrollToPage((latestCurrentPage - 1).coerceAtLeast(0)) }
                                                } else if (dragTotalY > -110f) {
                                                    // Live 2D grid slot calculation across ALL columns & rows!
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
                                                                onClick = {}
                                                            )
                                                        }
                                                        is HomeItem.App -> {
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
                                                                    onClick = {},
                                                                    onLongClick = {}
                                                                )
                                                                if (editHomeMode && !isBeingDragged) {
                                                                    // 1-Tap Direct Uninstall Badge (Top-Left)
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
                                                                    // Options Badge (Lock / Hide / Folder)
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
                                                                    // Settings Icon Red Dot Update Notification Badge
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
                                                onClick = {},
                                                onLongClick = {}
                                            )
                                            is HomeItem.NativeApp -> BharatNativeAppTile(floatingItem.nativeApp, config.nothingMonochrome, config.showAppLabels, iconDp, config.iconShapeMode, config.language, config, enableInternalClick = false, onClick = {})
                                            HomeItem.ExitOriginalOs -> ExitOsAppTile(config.nothingMonochrome, config.showAppLabels, iconDp, config.iconShapeMode, config.language, config, enableInternalClick = false, onClick = {})
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom: Clean iOS Page Dots + Liquid / Frosted Glass Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Smooth iOS Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(homePages.size) { i ->
                        val active = pagerState.currentPage == i
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 18.dp else 6.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "page_dot"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.36f))
                                .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                        )
                    }
                }

                // Liquid / Frosted Glass Dock (BharatOS Native Phone, Camera, BharatStore & Settings!)
                val dockIconDp = config.appIconSizeDp.coerceIn(44, 60).dp
                val dockShape = resolveAppIconShape(config.iconShapeMode, config.nothingMonochrome || config.iconThemeMode == 3)
                val dockAccent = OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Color(0xFFFF9933) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(config, RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(22, 34).dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.useNativeBharatApps) {
                        listOf(BharatNativeApp.PHONE, BharatNativeApp.CAMERA, BharatNativeApp.STORE).forEach { nativeApp ->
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
                        dockApps.forEach { app ->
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
                                onClick = { handleLaunchApp(app) },
                                onLongClick = { editHomeMode = true }
                            )
                        }
                    }

                    // Native BharatOS Settings Icon + Live Red Dot Update Notification Badge
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(dockIconDp)
                                .then(
                                    if (config.iconThemeMode == 1) Modifier.liquidGlass(config, dockShape, borderWidth = 1.2.dp)
                                    else Modifier.clip(dockShape)
                                        .background(
                                            if (config.nothingMonochrome || config.iconThemeMode == 3) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                                            else Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), dockShape)
                                )
                                .clickable {
                                    settingsStartPage = null
                                    showSettings = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(dockIconDp * 0.52f))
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
            }
        }

        // Samsung One UI Right-Edge Handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(bottom = 60.dp)
                .width(7.dp)
                .height(86.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                .background(Color.White.copy(alpha = 0.42f))
                .clickable { showEdgePanel = true }
        )

        // ================= SILKY SPRING OVERLAYS =================
        AnimatedVisibility(
            visible = showAppDrawer,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerOverlay(
                apps = visibleApps,
                config = config,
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
                onLaunchApp = { handleLaunchApp(it) },
                onLongClickApp = { contextMenuApp = it },
                onDismiss = { showSpotlight = false }
            )
        }

        AnimatedVisibility(
            visible = showEdgePanel,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            EdgePanelOverlay(
                apps = visibleApps,
                config = config,
                torchOn = torchOn,
                onToggleTorch = {
                    val next = !torchOn
                    if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
                },
                onUpdateNote = { updateConfig(config.copy(quickNote = it)) },
                onLaunchApp = { handleLaunchApp(it) },
                onOpenSettings = { showSettings = true },
                onDismiss = { showEdgePanel = false }
            )
        }

        AnimatedVisibility(
            visible = showControlCenter,
            enter = slideInVertically(
                initialOffsetY = { -it / 4 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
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
                onBrightnessChange = { v ->
                    brightnessFraction = v
                    DeviceSystemHelper.setWindowBrightness(context, v)
                },
                onVolumeChange = { v ->
                    DeviceSystemHelper.setMediaVolumeFraction(context, v)
                    metrics = DeviceSystemHelper.readMetrics(context)
                },
                onToggleTorch = {
                    val next = !torchOn
                    if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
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
                onUpdateConfig = { updateConfig(it) },
                onRefreshMetrics = { metrics = DeviceSystemHelper.readMetrics(context) },
                onDismiss = { showControlCenter = false }
            )
        }

        AnimatedVisibility(
            visible = showNotificationCenter,
            enter = slideInVertically(
                initialOffsetY = { -it / 4 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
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
                onEnterHomeEditMode = { editHomeMode = true },
                initialPageKey = settingsStartPage,
                availableOtaUpdate = availableOtaUpdate,
                onOtaChecked = { availableOtaUpdate = if (it?.isUpdateAvailable == true) it else null },
                onPreviewLockScreen = { showLockScreen = true },
                onPreviewAodSleep = { triggerDoubleTapSleep() },
                onPreviewCharging = { showChargingAnim = true },
                onOpenHiddenSpace = { pendingAuth = PendingAuthAction.OpenHiddenSpace },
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
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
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
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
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

        // Sleek Liquid Glass Home Quick Customizer Sheet (Long-press any empty spot on Home Screen!)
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
                        HomeQuickActionTile(Icons.Rounded.Widgets, if (bn) "১৪+ উইজেট" else "14+ Widgets", Color(0xFF10B981), Modifier.weight(1f)) {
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
                        onDismiss = { activeNativeApp = null }
                    )
                }
                BharatNativeApp.CONTACTS -> {
                    BharatPhoneContactsApp(
                        config = config,
                        initialTab = 2,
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
                    if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
                },
                onUnlock = {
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
            AppContextDialog(
                app = selectedApp,
                isPinned = pinned,
                isLocked = locked,
                lang = config.language,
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

        // System-Wide Eye Comfort / Night Shift Warm Filter Overlay (non-interactive)
        if (config.eyeComfortEnabled && !showAodSleep) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF8C1A).copy(alpha = (config.eyeComfortIntensity * 0.42f).coerceIn(0.04f, 0.30f)))
            )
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

/** Built-In Flagship BharatOS System App Tile (Phone, Camera, Contacts, Gallery, BharatStore, Calculator, Clock, Notes, Wallpapers). */
@Composable
private fun BharatNativeAppTile(
    nativeApp: BharatNativeApp,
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
    val accent = OS_ACCENT_COLORS.getOrElse(config?.accentColorIndex ?: 0) { Color(0xFFFF9933) }
    val boxMod = when (config?.iconThemeMode ?: 0) {
        1 -> if (config != null) Modifier.size(iconSize).liquidGlass(config, shape, borderWidth = 1.2.dp) else Modifier.size(iconSize).clip(shape).background(Color.White.copy(alpha = 0.2f))
        2 -> Modifier.size(iconSize).clip(shape).background(Color(0xEE11151E)).border(1.dp, nativeApp.gradStart.copy(alpha = 0.55f), shape)
        3 -> Modifier.size(iconSize).clip(shape).background(Color(0xE816181D)).border(1.dp, Color.White.copy(alpha = 0.3f), shape)
        4 -> Modifier.size(iconSize).clip(shape).background(accent.copy(alpha = 0.26f)).border(1.2.dp, accent, shape)
        5 -> Modifier.size(iconSize).clip(shape).background(Color(0xCC0D121D)).border(1.8.dp, accent, shape)
        else -> Modifier
            .size(iconSize)
            .clip(shape)
            .background(
                if (mono) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                else Brush.linearGradient(listOf(nativeApp.gradStart, nativeApp.gradEnd))
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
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
            Icon(
                imageVector = nativeApp.icon,
                contentDescription = nativeApp.labelEn,
                tint = if (config?.iconThemeMode == 2) nativeApp.gradStart else Color.White,
                modifier = Modifier.size(iconSize * 0.50f)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (lang == "bn") nativeApp.labelBn else nativeApp.labelEn,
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


