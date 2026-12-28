package com.bharatos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.Strings
import com.bharatos.launcher.ui.components.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    private var refreshTick = mutableIntStateOf(0)
    private var powerConnectedTick = mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshTick.intValue++
        }
    }

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_CONNECTED) {
                powerConnectedTick.intValue++
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)

        val pwrFilter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
        ContextCompat.registerReceiver(this, powerReceiver, pwrFilter, ContextCompat.RECEIVER_EXPORTED)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                BharatOSLauncherRoot(
                    reloadKey = refreshTick.intValue,
                    powerPlugTick = powerConnectedTick.intValue
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(packageReceiver) } catch (_: Throwable) {}
        try { unregisterReceiver(powerReceiver) } catch (_: Throwable) {}
    }
}

private sealed class PendingAuthAction {
    data class LaunchLockedApp(val app: InstalledApp) : PendingAuthAction()
    data object OpenHiddenSpace : PendingAuthAction()
}

@Composable
fun BharatOSLauncherRoot(reloadKey: Int, powerPlugTick: Int) {
    val context = LocalContext.current
    val prefs = remember { LauncherPrefs(context) }

    var config by remember { mutableStateOf(prefs.load()) }
    var allApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var metrics by remember { mutableStateOf(DeviceSystemHelper.readMetrics(context)) }
    var weather by remember { mutableStateOf(WeatherRepository.fallbackFor(config.city)) }

    // Real NotificationListener Live Media & Notifications
    val liveMedia by LiveMediaAndNotifBus.mediaState.collectAsState()
    val liveNotifications by LiveMediaAndNotifBus.notifications.collectAsState()

    // Live Time & Date
    var timeText by remember { mutableStateOf("12:00") }
    var dateText by remember { mutableStateOf("BharatOS") }

    // Dynamic Island & Hardware States
    var islandExpanded by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(180) }
    var timerRunning by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var rotationLocked by remember { mutableStateOf(true) }
    var brightnessFraction by remember { mutableFloatStateOf(0.88f) }
    var smartWidgetPage by remember { mutableIntStateOf(0) }

    // Full OS Overlays
    var showControlCenter by remember { mutableStateOf(false) }
    var showEdgePanel by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showLockScreen by remember { mutableStateOf(false) }
    var showChargingAnim by remember { mutableStateOf(false) }
    var showHiddenSpace by remember { mutableStateOf(false) }

    // Folders & App Lock Modals
    var expandedFolderId by remember { mutableStateOf<String?>(null) }
    var addToFolderApp by remember { mutableStateOf<InstalledApp?>(null) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var pendingAuth by remember { mutableStateOf<PendingAuthAction?>(null) }

    fun updateConfig(newCfg: LauncherConfig) {
        config = newCfg
        prefs.save(newCfg)
    }

    // Trigger Super-Fast Charging Animation when real charger is plugged in
    LaunchedEffect(powerPlugTick) {
        if (powerPlugTick > 0 && config.showChargingAnimOnPlug) {
            metrics = DeviceSystemHelper.readMetrics(context)
            showChargingAnim = true
        }
    }

    // Fetch live Open-Meteo weather when city changes
    LaunchedEffect(config.city) {
        weather = WeatherRepository.fallbackFor(config.city)
        weather = WeatherRepository.fetchLiveWeather(config.city)
    }

    // Launch app with BharatOS Settings intercept + App Lock enforcement
    fun handleLaunchApp(app: InstalledApp) {
        if (app.packageName == "com.android.settings") {
            showSettings = true
            return
        }
        if (app.packageName in config.lockedPackages) {
            pendingAuth = PendingAuthAction.LaunchLockedApp(app)
            return
        }
        AppRepository.launchApp(context, app)
    }

    // Load all installed Android apps
    LaunchedEffect(reloadKey) {
        loadingApps = true
        allApps = AppRepository.loadInstalledApps(context)
        loadingApps = false
    }

    // Live 1-second ticker for clock, Dynamic Island timer & metrics
    LaunchedEffect(config.language) {
        while (true) {
            val now = Date()
            val locale = if (config.language == "bn") Locale("bn", "IN") else Locale("en", "IN")
            timeText = SimpleDateFormat("HH:mm", Locale.US).format(now)
            dateText = SimpleDateFormat("EEE, d MMM", locale).format(now)
            if (timerRunning && timerSeconds > 0) {
                timerSeconds--
                if (timerSeconds == 0) timerRunning = false
            }
            metrics = DeviceSystemHelper.readMetrics(context)
            delay(1000L)
        }
    }

    // Filter out Hidden Apps from Home & Drawer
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
    val homeApps = remember(visibleApps, config.pinnedPackages, dockApps, folderedPackages, config.gridColumns, config.folders) {
        val pinned = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        val remaining = visibleApps.filter { it !in dockApps && it !in pinned && it.packageName !in folderedPackages }
        val slots = (config.gridColumns * 3 - config.folders.size).coerceAtLeast(4)
        (pinned + remaining).take(slots)
    }

    BackHandler(enabled = true) {
        when {
            pendingAuth != null -> pendingAuth = null
            addToFolderApp != null -> addToFolderApp = null
            expandedFolderId != null -> expandedFolderId = null
            contextMenuApp != null -> contextMenuApp = null
            showChargingAnim -> showChargingAnim = false
            showLockScreen -> showLockScreen = false
            showHiddenSpace -> showHiddenSpace = false
            showSettings -> showSettings = false
            showControlCenter -> showControlCenter = false
            showEdgePanel -> showEdgePanel = false
            showSpotlight -> showSpotlight = false
            showAppDrawer -> showAppDrawer = false
            islandExpanded -> islandExpanded = false
        }
    }

    val springSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    val anyOpen = showAppDrawer || showControlCenter || showSettings || showLockScreen || showHiddenSpace
                    if (!anyOpen) {
                        if (dragAmount < -42f) showAppDrawer = true
                        else if (dragAmount > 48f) showControlCenter = true
                    }
                }
            }
    ) {
        // Live Animated Weather / Curated Backdrop
        BharatWallpaperBackdrop(
            style = config.wallpaperStyle,
            weather = weather,
            modifier = Modifier.fillMaxSize()
        )

        // ================= MAIN HOME SCREEN =================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    DynamicIslandBar(
                        expanded = islandExpanded,
                        metrics = metrics,
                        liveMedia = liveMedia,
                        notifCount = liveNotifications.size,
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

                    if (!islandExpanded) {
                        IconButton(
                            onClick = { showControlCenter = true },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Control Center", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Dual Flagship Widgets: Nothing Dot-Matrix Weather Clock + Smart Stack
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NothingDotClockWidget(
                        timeText = timeText,
                        dateText = dateText,
                        weatherCity = if (config.language == "bn") weather.city.nameBn else weather.city.nameEn,
                        weatherTempC = weather.tempC,
                        weatherLabel = if (config.language == "bn") weather.labelBn else weather.labelEn,
                        onClick = { showLockScreen = true },
                        modifier = Modifier.weight(1f)
                    )
                    SmartStackWidget(
                        pageIndex = smartWidgetPage,
                        metrics = metrics,
                        routineMode = config.routineMode,
                        quickNote = config.quickNote,
                        lang = config.language,
                        onCycle = { smartWidgetPage = (smartWidgetPage + 1) % 3 },
                        modifier = Modifier.weight(1f)
                    )
                }

                // BharatOS Status Strip + Quick Lock + Spotlight Search
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.clickable { showSettings = true }
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFFF9933)))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF138808)))
                        Text(
                            text = "BharatOS 2.0 • Tiranga Edition",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape)
                                .clickable { showLockScreen = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = "Lock Screen", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape)
                                .clickable { showSpotlight = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (config.language == "bn") "খুঁজুন" else "Search",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Middle: Home Folders + Real Installed Apps Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (loadingApps) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(Strings.get(config.language, "loading_apps"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(config.gridColumns),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Home Folders first!
                        items(config.folders, key = { "folder_${it.id}" }) { folder ->
                            HomeFolderCell(
                                folder = folder,
                                allApps = visibleApps,
                                nothingMono = config.nothingMonochrome,
                                onClick = { expandedFolderId = folder.id }
                            )
                        }
                        // Home Apps
                        items(homeApps, key = { it.packageName }) { app ->
                            AppIconCell(
                                app = app,
                                nothingMono = config.nothingMonochrome,
                                onClick = { handleLaunchApp(app) },
                                onLongClick = { contextMenuApp = app }
                            )
                        }
                    }
                }
            }

            // Bottom: App Library Pill + iOS Frosted Glass Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassSurface)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { showAppDrawer = true }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        text = Strings.get(config.language, "all_apps"),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(GlassSurface)
                        .border(1.dp, GlassBorder, RoundedCornerShape(30.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppIconCell(
                            app = app,
                            nothingMono = config.nothingMonochrome,
                            showLabel = false,
                            iconSize = 52.dp,
                            onClick = { handleLaunchApp(app) },
                            onLongClick = { contextMenuApp = app }
                        )
                    }

                    // Native BharatOS Settings Icon
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(if (config.nothingMonochrome) CircleShape else RoundedCornerShape(16.dp))
                            .background(
                                if (config.nothingMonochrome) Brush.linearGradient(listOf(Color(0xFF191B20), Color(0xFF111317)))
                                else Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.25f), if (config.nothingMonochrome) CircleShape else RoundedCornerShape(16.dp))
                            .clickable { showSettings = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "BharatOS Settings", tint = Color.White, modifier = Modifier.size(27.dp))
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
                .background(Color.White.copy(alpha = 0.45f))
                .clickable { showEdgePanel = true }
        )

        // ================= SILKY SPRING ANIMATED OVERLAYS =================
        AnimatedVisibility(
            visible = showAppDrawer,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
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
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = springSpec),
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
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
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
            enter = slideInVertically(initialOffsetY = { -it / 3 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it / 3 }) + fadeOut()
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
                onOpenSettings = { showSettings = true },
                onDismiss = { showControlCenter = false }
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn() + scaleIn(initialScale = 0.95f, animationSpec = springSpec),
            exit = fadeOut() + scaleOut(targetScale = 0.95f)
        ) {
            BharatOSSettingsScreen(
                config = config,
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
                onPreviewLockScreen = { showLockScreen = true },
                onPreviewCharging = { showChargingAnim = true },
                onOpenHiddenSpace = { pendingAuth = PendingAuthAction.OpenHiddenSpace },
                onDismiss = { showSettings = false }
            )
        }

        AnimatedVisibility(
            visible = showHiddenSpace,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = springSpec),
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

        // Expanded Folder Sheet
        val activeFolder = config.folders.firstOrNull { it.id == expandedFolderId }
        AnimatedVisibility(
            visible = activeFolder != null,
            enter = fadeIn() + scaleIn(initialScale = 0.88f, animationSpec = springSpec),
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

        // Depth Lock Screen + In-Display Fingerprint Animation
        AnimatedVisibility(
            visible = showLockScreen,
            enter = fadeIn(),
            exit = fadeOut() + scaleOut(targetScale = 1.06f)
        ) {
            BharatLockScreenOverlay(
                config = config,
                timeText = timeText,
                dateText = dateText,
                weather = weather,
                notifications = liveNotifications,
                torchOn = torchOn,
                onToggleTorch = {
                    val next = !torchOn
                    if (DeviceSystemHelper.setTorch(context, next)) torchOn = next
                },
                onUnlock = { showLockScreen = false }
            )
        }

        // Super-Fast Charging Animation Overlay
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

        // App Long-Press Menu (Pin, Folder, Lock, Hide, Info, Uninstall)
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

        // Add to Folder Picker Dialog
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

        // App Lock & Hidden Space PIN/Biometric Gate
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
    }
}
