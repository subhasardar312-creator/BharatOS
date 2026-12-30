package com.bharatos.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.ui.Strings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconCell(
    app: InstalledApp,
    nothingMono: Boolean,
    showLabel: Boolean = true,
    iconSize: Dp = 54.dp,
    iconShapeMode: Int = 0,
    iconThemeMode: Int = 0,
    iconInnerScale: Float = 0.82f,
    labelSizeSp: Int = 11,
    accentColor: Color = Color(0xFFFF9933),
    glassConfig: LauncherConfig? = null,
    enableInternalClick: Boolean = true,
    unreadCount: Int = 0,
    badgeStyle: Int = 0,
    forceGrayscale: Boolean = false,
    customLabel: String? = null,
    isSuperIcon: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val mono = nothingMono || iconThemeMode == 3 || forceGrayscale
    val grayFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val tintFilter = remember(accentColor) {
        ColorFilter.tint(accentColor.copy(alpha = 0.85f), androidx.compose.ui.graphics.BlendMode.Modulate)
    }
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && enableInternalClick) 0.88f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "icon_bounce"
    )
    val effectiveSize = if (isSuperIcon) (iconSize * 1.18f).coerceAtMost(78.dp) else iconSize
    val customCorner = glassConfig?.iconCornerRadiusDp ?: 16
    val outerShape = when {
        mono || iconShapeMode == 2 -> CircleShape
        iconShapeMode == 0 && customCorner != 16 -> RoundedCornerShape(customCorner.dp)
        else -> resolveAppIconShape(iconShapeMode, mono)
    }
    val innerShape = if (mono || iconShapeMode == 2) CircleShape else RoundedCornerShape((customCorner - 4).coerceIn(4, 24).dp)
    val customBorderW = (glassConfig?.iconBorderWidthDp ?: 1.0f).coerceIn(0f, 2.5f).dp
    val showShadow = glassConfig?.iconShadowEnabled ?: true

    val clickMod = if (enableInternalClick) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    val shadowMod = if (showShadow) {
        Modifier.graphicsLayer {
            shadowElevation = if (isSuperIcon) 14f else 8f
            shape = outerShape
            clip = false
        }
    } else Modifier

    val iconBoxMod = when (iconThemeMode) {
        1 -> { // Liquid Glass Icons
            if (glassConfig != null) shadowMod.size(effectiveSize).liquidGlass(glassConfig, outerShape, borderWidth = customBorderW.coerceAtLeast(0.8.dp))
            else shadowMod.size(effectiveSize).clip(outerShape).background(Color.White.copy(alpha = 0.22f)).border(customBorderW, Color.White.copy(alpha = 0.55f), outerShape)
        }
        2 -> { // Dark Mode Tinted (iOS Dark)
            shadowMod.size(effectiveSize).clip(outerShape).background(Color(0xEE11151E)).border(customBorderW, Color.White.copy(alpha = 0.24f), outerShape)
        }
        3 -> { // Nothing Monochrome
            shadowMod.size(effectiveSize).clip(outerShape).background(Color(0xE816181D)).border(customBorderW, Color.White.copy(alpha = 0.30f), outerShape)
        }
        4 -> { // Accent / Material You Tinted
            shadowMod.size(effectiveSize).clip(outerShape).background(accentColor.copy(alpha = 0.24f)).border(customBorderW.coerceAtLeast(1.dp), accentColor.copy(alpha = 0.78f), outerShape)
        }
        5 -> { // Neon Glow Rim
            shadowMod.size(effectiveSize).clip(outerShape).background(Color(0xCC0D121D)).border((customBorderW + 0.6.dp), accentColor, outerShape)
        }
        6 -> { // 1857 Heritage Metallic Bronze & Antique Gold Squircle
            shadowMod.size(effectiveSize).clip(outerShape)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xEE2B1116), Color(0xEE170F11), Color(0xEE2F1E10))))
                .border((customBorderW + 0.4.dp).coerceAtLeast(1.4.dp), androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFFE08A), HeritageAntiqueGold, HeritageWarmBronze)), outerShape)
        }
        else -> { // Original Vibrant with subtle Liquid Glass backing
            if (mono) {
                shadowMod.size(effectiveSize).clip(outerShape).background(Color(0xE016181D)).border(customBorderW, Color.White.copy(alpha = 0.24f), outerShape)
            } else if (glassConfig?.liquidGlassEverywhere == true) {
                shadowMod.size(effectiveSize).liquidGlass(glassConfig, outerShape, borderWidth = if (isSuperIcon) 1.5.dp else customBorderW, opacityBoost = -0.14f)
            } else {
                shadowMod.size(effectiveSize).clip(outerShape).background(Color.White.copy(alpha = 0.14f)).border(customBorderW, Color.White.copy(alpha = 0.18f), outerShape)
            }
        }
    }

    val appliedFilter = when {
        mono -> grayFilter
        iconThemeMode == 4 -> tintFilter
        else -> null
    }
    val resolvedInnerScale = if (mono) (iconInnerScale * 0.78f).coerceIn(0.50f, 0.88f) else iconInnerScale.coerceIn(0.58f, 0.96f)
    val displayLabel = customLabel?.takeIf { it.isNotBlank() } ?: app.label
    val fontFamily = HybridDesignEngine.resolveFontFamily(glassConfig?.systemFontStyle ?: 0)

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .then(clickMod)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = iconBoxMod.then(
                    if (isSuperIcon) Modifier.border(1.4.dp, accentColor.copy(alpha = 0.85f), outerShape) else Modifier
                ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = app.icon,
                    contentDescription = displayLabel,
                    colorFilter = appliedFilter,
                    modifier = Modifier
                        .size(effectiveSize * resolvedInnerScale)
                        .clip(innerShape)
                )
            }
            if (unreadCount > 0) {
                AppNotificationBadge(
                    count = unreadCount,
                    style = badgeStyle,
                    accentColor = accentColor,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp)
                )
            }
            if (forceGrayscale) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD11151E))
                        .border(1.dp, Color(0xFFFFB266), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.HourglassDisabled, null, tint = Color(0xFFFFB266), modifier = Modifier.size(10.dp))
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = displayLabel,
                color = if (forceGrayscale) Color.White.copy(alpha = 0.55f) else Color.White,
                fontSize = (labelSizeSp * (glassConfig?.fontSizeScale ?: 1f)).coerceIn(9f, 16f).sp,
                fontFamily = fontFamily,
                fontWeight = if (isSuperIcon) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun EdgePanelOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onUpdateNote: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var noteDraft by remember(config.quickNote) { mutableStateOf(config.quickNote) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(268.dp)
                .fillMaxHeight(0.82f)
                .liquidGlass(config, RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp), opacityBoost = 0.22f)
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.get(config.language, "edge_panel"),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Apps", "Tools", "Notes").forEachIndexed { idx, label ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (tab == idx) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (tab) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(apps.take(15), key = { it.packageName }) { app ->
                            AppIconCell(
                                app = app,
                                nothingMono = config.nothingMonochrome,
                                iconSize = 46.dp,
                                onClick = {
                                    onDismiss()
                                    onLaunchApp(app)
                                },
                                onLongClick = {}
                            )
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EdgeToolButton(Icons.Rounded.FlashlightOn, if (torchOn) "Torch: ON" else "Torch: OFF", torchOn) {
                            onToggleTorch()
                        }
                        EdgeToolButton(Icons.Rounded.QrCodeScanner, "Quick UPI Pay", false) {
                            DeviceSystemHelper.launchUpiApp(context)
                        }
                        EdgeToolButton(Icons.Rounded.Wifi, "Internet Panel", false) {
                            DeviceSystemHelper.openInternetPanel(context)
                        }
                        EdgeToolButton(Icons.Rounded.Settings, "BharatOS Settings", false) {
                            onDismiss()
                            onOpenSettings()
                        }
                        EdgeToolButton(Icons.Rounded.Home, Strings.get(config.language, "set_default_home"), false) {
                            DeviceSystemHelper.openHomeLauncherSettings(context)
                        }
                    }
                }
                else -> {
                    Text(
                        text = Strings.get(config.language, "quick_note_title"),
                        color = Color(0xFFFBBF24),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = {
                            noteDraft = it
                            onUpdateNote(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFBBF24),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeToolButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) NothingRed else Color.White.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

internal data class OfflineSettingMatch(
    val titleEn: String,
    val titleBn: String,
    val keywords: List<String>,
    val targetPage: String,
    val icon: ImageVector
)

internal val OFFLINE_SETTINGS_INDEX = listOf(
    OfflineSettingMatch("Wi-Fi & Internet", "ওয়াইফাই ও ইন্টারনেট", listOf("wifi", "hotspot", "network", "internet", "5g", "vpn", "dns"), "wifi", Icons.Rounded.Wifi),
    OfflineSettingMatch("Connected Devices & Bluetooth", "কানেক্টেড ডিভাইস ও ব্লুটুথ", listOf("bluetooth", "nfc", "cast", "nearby", "devices", "headphones"), "devices", Icons.Rounded.DevicesOther),
    OfflineSettingMatch("Display, Refresh Rate & Dark Mode", "ডিসপ্লে ও ডার্ক/AMOLED মোড", listOf("dark", "light", "amoled", "display", "hz", "refresh", "eye", "brightness", "color"), "display", Icons.Rounded.DarkMode),
    OfflineSettingMatch("Liquid Glass & Theme Studio", "লিকুইড গ্লাস ও থিম স্টুডিও", listOf("glass", "liquid", "blur", "opacity", "theme", "accent", "wallpaper", "icon"), "liquid_glass", Icons.Rounded.AutoAwesome),
    OfflineSettingMatch("Home Screen, Clock & Widgets", "হোম স্ক্রিন, ক্লক ও উইজেট", listOf("home", "clock", "widget", "grid", "dock", "gesture"), "home", Icons.Rounded.Widgets),
    OfflineSettingMatch("Lock Screen & AOD", "লক স্ক্রিন ও AOD", listOf("lock", "aod", "fingerprint", "double tap"), "lockscreen", Icons.Rounded.Lock),
    OfflineSettingMatch("Notifications & Control Center", "নোটিফিকেশন ও কন্ট্রোল সেন্টার", listOf("status", "edge", "badge", "speed", "notification", "control"), "notifications", Icons.Rounded.NotificationsActive),
    OfflineSettingMatch("Sound, Volume & Equalizer", "সাউন্ড, ভলিউম ও ইকুয়ালাইজার", listOf("volume", "sound", "audio", "eq", "equalizer", "bass", "haptic", "silent", "ring"), "sound", Icons.Rounded.VolumeUp),
    OfflineSettingMatch("Privacy Dashboard", "প্রাইভেসি ড্যাশবোর্ড", listOf("privacy", "dot", "mic", "camera", "permission"), "privacy", Icons.Rounded.PrivacyTip),
    OfflineSettingMatch("Security & App Lock", "সিকিউরিটি ও অ্যাপ লক", listOf("security", "app lock", "pin", "biometric", "vault"), "security", Icons.Rounded.Security),
    OfflineSettingMatch("Passwords & Accounts", "পাসওয়ার্ড ও অ্যাকাউন্টস", listOf("password", "passwords", "account", "accounts", "vault", "sync"), "passwords", Icons.Rounded.VpnKey),
    OfflineSettingMatch("Applications Manager", "অ্যাপ্লিকেশন ম্যানেজার", listOf("apps", "applications", "uninstall", "default"), "apps", Icons.Rounded.Apps),
    OfflineSettingMatch("Battery & Charging", "ব্যাটারি ও চার্জিং", listOf("battery", "charge", "charging", "watts", "health", "saver"), "battery", Icons.Rounded.BatteryChargingFull),
    OfflineSettingMatch("Storage & Cache", "স্টোরেজ ও ক্যাশ", listOf("storage", "space", "clean", "files"), "storage", Icons.Rounded.Storage),
    OfflineSettingMatch("Memory (RAM)", "মেমোরি (RAM)", listOf("memory", "ram", "trim"), "memory", Icons.Rounded.Memory),
    OfflineSettingMatch("Performance & Thermal", "পারফরম্যান্স ও থার্মাল", listOf("performance", "thermal", "fps", "motion"), "performance", Icons.Rounded.Speed),
    OfflineSettingMatch("Bharat Gaming Center", "গেমিং সেন্টার", listOf("game", "gaming", "fps", "ping", "hud"), "gaming", Icons.Rounded.SportsEsports),
    OfflineSettingMatch("Accessibility", "অ্যাক্সেসিবিলিটি", listOf("accessibility", "talkback", "zoom", "contrast", "reduced motion"), "accessibility", Icons.Rounded.AccessibilityNew),
    OfflineSettingMatch("Location & GPS", "লোকেশন ও GPS", listOf("location", "gps"), "location", Icons.Rounded.LocationOn),
    OfflineSettingMatch("Language & Region (12)", "ভাষা ও অঞ্চল (১২টি)", listOf("language", "bengali", "hindi", "tamil", "telugu", "urdu", "marathi"), "language", Icons.Rounded.Language),
    OfflineSettingMatch("Digital Wellbeing & Modes", "ওয়েলবিয়িং, টাইমার ও মোডস", listOf("timer", "focus", "grayscale", "wellbeing", "routine"), "modes", Icons.Rounded.SelfImprovement),
    OfflineSettingMatch("System Updates (OTA)", "সিস্টেম আপডেট (OTA)", listOf("update", "ota", "patch", "upgrade"), "update", Icons.Rounded.SystemUpdate),
    OfflineSettingMatch("Backup (.bharatos) & Restore", "ব্যাকআপ (.bharatos) ও রিস্টোর", listOf("backup", "restore", "export", "import", "reset"), "backup", Icons.Rounded.Backup),
    OfflineSettingMatch("Developer Options", "ডেভেলপার অপশনস", listOf("developer", "debug", "usb", "boot", "fps"), "developer", Icons.Rounded.Code),
    OfflineSettingMatch("About Bharat OS (Kranti 1857)", "Bharat OS 3.0 সম্পর্কে", listOf("about", "bharatos", "1857", "kranti", "kernel", "version", "hardware"), "about", Icons.Rounded.PhoneAndroid)
)

@Composable
fun SpotlightSearchOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    unreadCounts: Map<String, Int> = emptyMap(),
    onOpenSettingsPage: (String) -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val bn = config.language == "bn"
    var query by remember { mutableStateOf("") }
    val mathResult = remember(query) { DeviceSystemHelper.evaluateSimpleMath(query) }
    val currencyResult = remember(query) { DeviceSystemHelper.evaluateCurrencyConversion(query) }
    val settingMatches = remember(query) {
        val q = query.trim().lowercase(java.util.Locale.ROOT)
        if (q.length < 2) emptyList()
        else OFFLINE_SETTINGS_INDEX.filter { m ->
            m.titleEn.contains(q, ignoreCase = true) ||
                m.titleBn.contains(q, ignoreCase = true) ||
                m.keywords.any { it.contains(q) || q.contains(it) }
        }.take(4)
    }
    val filtered = remember(apps, query, config.customAppLabels) {
        if (query.isBlank()) apps.take(16)
        else apps.filter {
            val custom = config.customAppLabels[it.packageName].orEmpty()
            it.label.contains(query, ignoreCase = true) ||
                custom.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (config.liquidGlassEverywhere) Color(0xAA070B12) else Color(0xEB0A0C10))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (bn) "অ্যাপ, সেটিংস (hotspot/dark), 100 USD, 25*8..." else "Apps, Settings (hotspot/dark), 100 USD, 25*8...",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.85f)) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        // Instant Currency Converter Card (Offline!)
        if (currencyResult != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💱", fontSize = 18.sp)
                Text(text = currencyResult, color = Color(0xFF34D399), fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Instant Math Calculator Card
        if (mathResult != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "$query =", color = Color(0xFFFDE68A), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                Text(text = mathResult, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Offline Settings Deep-Link Results
        if (settingMatches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (bn) "⚙️ অফলাইন সেটিংস শর্টকাট" else "⚙️ OFFLINE SETTINGS",
                    color = Color(0xFFFFB266),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                settingMatches.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(config, RoundedCornerShape(16.dp))
                            .clickable {
                                onDismiss()
                                onOpenSettingsPage(m.targetPage)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(m.icon, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(19.dp))
                        Text(if (bn) m.titleBn else m.titleEn, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val accentColor = OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Color(0xFFFF9933) }
        LazyVerticalGrid(
            columns = GridCells.Fixed(config.gridColumns.coerceIn(4, 6)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppIconCell(
                    app = app,
                    nothingMono = config.nothingMonochrome,
                    iconSize = config.appIconSizeDp.dp,
                    iconShapeMode = config.iconShapeMode,
                    iconThemeMode = config.iconThemeMode,
                    iconInnerScale = config.iconInnerScale,
                    labelSizeSp = config.iconLabelSizeSp,
                    accentColor = accentColor,
                    glassConfig = config,
                    unreadCount = unreadCounts[app.packageName] ?: 0,
                    badgeStyle = config.notifBadgeStyle,
                    customLabel = config.customAppLabels[app.packageName],
                    onClick = {
                        onDismiss()
                        onLaunchApp(app)
                    },
                    onLongClick = { onLongClickApp(app) }
                )
            }
        }
    }
}

private fun categorizeApp(app: InstalledApp, bn: Boolean): String {
    val p = app.packageName.lowercase(java.util.Locale.ROOT)
    val l = app.label.lowercase(java.util.Locale.ROOT)
    return when {
        listOf("whatsapp", "instagram", "facebook", "telegram", "snapchat", "twitter", "x.", "discord", "messenger", "linkedin", "sharechat", "threads").any { p.contains(it) || l.contains(it) } ->
            if (bn) "💬 সোশ্যাল" else "💬 Social"
        listOf("pubg", "bgmi", "freefire", "garena", "cod", "clash", "minecraft", "roblox", "ludo", "candy", "chess", "game", "supercell", "subway", "asphalt").any { p.contains(it) || l.contains(it) } ->
            if (bn) "🎮 গেমস" else "🎮 Games"
        listOf("pay", "upi", "phonepe", "paytm", "gpay", "bhim", "cred", "bank", "sbi", "hdfc", "icici", "groww", "zerodha", "kite", "finance").any { p.contains(it) || l.contains(it) } ->
            if (bn) "💳 ফাইন্যান্স ও UPI" else "💳 Finance & UPI"
        listOf("youtube", "spotify", "netflix", "hotstar", "jio", "music", "video", "camera", "gallery", "photos", "mxplayer", "vlc", "prime", "zee5", "sony").any { p.contains(it) || l.contains(it) } ->
            if (bn) "🎵 মিডিয়া ও ক্যামেরা" else "🎵 Media & Camera"
        listOf("bharatos", "settings", "dialer", "phone", "contacts", "clock", "calc", "files", "android.", "system").any { p.contains(it) || l.contains(it) } ->
            if (bn) "🇮🇳 সিস্টেম ও ভারতOS" else "🇮🇳 System & BharatOS"
        else ->
            if (bn) "🛠️ টুলস ও অন্যান্য" else "🛠️ Tools & Utilities"
    }
}

@Composable
fun AppDrawerOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    unreadCounts: Map<String, Int> = emptyMap(),
    onToggleCategoryMode: (Boolean) -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var query by remember { mutableStateOf("") }
    var categoryMode by remember(config.drawerCategoryMode) { mutableStateOf(config.drawerCategoryMode) }
    val filtered = remember(apps, query, config.customAppLabels) {
        if (query.isBlank()) apps
        else apps.filter {
            val c = config.customAppLabels[it.packageName].orEmpty()
            it.label.contains(query, ignoreCase = true) || c.contains(query, ignoreCase = true)
        }
    }
    val grouped = remember(filtered, bn) {
        filtered.groupBy { categorizeApp(it, bn) }.toList().sortedByDescending { it.second.size }
    }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    var rawPullY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = rawPullY,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.85f,
            stiffness = 420f
        ),
        label = "drawer_pull"
    )

    // Overscroll NestedScrollConnection: when grid is at top, pulling down smoothly dismisses App Drawer!
    val nestedConnection = remember(gridState) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {
                    rawPullY = (rawPullY + available.y).coerceAtLeast(0f)
                    if (rawPullY > 155f) {
                        rawPullY = 0f
                        onDismiss()
                    }
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                if (rawPullY > 95f) {
                    rawPullY = 0f
                    onDismiss()
                } else {
                    rawPullY = 0f
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    val accentColor = OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Color(0xFFFF9933) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedOffsetY
                alpha = (1f - (animatedOffsetY / 520f)).coerceIn(0.45f, 1f)
            }
            .background(if (config.liquidGlassEverywhere) Color(0xA6080C14) else Color(0xF20B0D11))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Pull-down Handle + Draggable Header (Swipe down directly returns to Home!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (rawPullY > 90f) {
                                rawPullY = 0f
                                onDismiss()
                            } else {
                                rawPullY = 0f
                            }
                        },
                        onDragCancel = { rawPullY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f || rawPullY > 0f) {
                                rawPullY = (rawPullY + dragAmount).coerceAtLeast(0f)
                                if (rawPullY > 170f) {
                                    rawPullY = 0f
                                    onDismiss()
                                }
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                        .clickable { onDismiss() }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (bn) "নিচে টানলে হোম স্ক্রিন" else "Swipe down for Home",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${Strings.get(config.language, "all_apps")} (${apps.size})",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // 2-Mode Switcher Pill: A-Z vs iOS Auto-Categories
                    Row(
                        modifier = Modifier
                            .liquidGlass(config, RoundedCornerShape(50.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (!categoryMode) accentColor else Color.Transparent)
                                .clickable {
                                    categoryMode = false
                                    onToggleCategoryMode(false)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("A–Z", color = if (!categoryMode) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (categoryMode) accentColor else Color.Transparent)
                                .clickable {
                                    categoryMode = true
                                    onToggleCategoryMode(true)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(if (bn) "ক্যাটাগরি" else "iOS Cat", color = if (categoryMode) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.liquidGlass(config, CircleShape)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, RoundedCornerShape(22.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.padding(start = 6.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(Strings.get(config.language, "search_hint"), color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (categoryMode && query.isBlank()) {
            // iOS App Library Auto-Category Glass Folders!
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(grouped, key = { it.first }) { (catName, catApps) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(config, RoundedCornerShape(24.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(catName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${catApps.size}", color = accentColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        val cols = config.gridColumns.coerceIn(4, 5)
                        catApps.chunked(cols).forEach { rowApps ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowApps.forEach { app ->
                                    val timerExpired = DailyUsageTracker.isLimitReached(context, app.packageName, config)
                                    Box(modifier = Modifier.weight(1f)) {
                                        AppIconCell(
                                            app = app,
                                            nothingMono = config.nothingMonochrome,
                                            iconSize = (config.appIconSizeDp - 4).coerceIn(38, 60).dp,
                                            iconShapeMode = config.iconShapeMode,
                                            iconThemeMode = config.iconThemeMode,
                                            iconInnerScale = config.iconInnerScale,
                                            labelSizeSp = config.iconLabelSizeSp,
                                            accentColor = accentColor,
                                            glassConfig = config,
                                            unreadCount = unreadCounts[app.packageName] ?: 0,
                                            badgeStyle = config.notifBadgeStyle,
                                            forceGrayscale = timerExpired,
                                            customLabel = config.customAppLabels[app.packageName],
                                            onClick = {
                                                onDismiss()
                                                onLaunchApp(app)
                                            },
                                            onLongClick = { onLongClickApp(app) }
                                        )
                                    }
                                }
                                repeat((cols - rowApps.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(config.gridColumns.coerceIn(4, 6)),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(nestedConnection)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val timerExpired = DailyUsageTracker.isLimitReached(context, app.packageName, config)
                    AppIconCell(
                        app = app,
                        nothingMono = config.nothingMonochrome,
                        iconSize = config.appIconSizeDp.dp,
                        iconShapeMode = config.iconShapeMode,
                        iconThemeMode = config.iconThemeMode,
                        iconInnerScale = config.iconInnerScale,
                        labelSizeSp = config.iconLabelSizeSp,
                        accentColor = accentColor,
                        glassConfig = config,
                        unreadCount = unreadCounts[app.packageName] ?: 0,
                        badgeStyle = config.notifBadgeStyle,
                        forceGrayscale = timerExpired,
                        customLabel = config.customAppLabels[app.packageName],
                        onClick = {
                            onDismiss()
                            onLaunchApp(app)
                        },
                        onLongClick = { onLongClickApp(app) }
                    )
                }
            }
        }
    }
}

/** Smart Liquid Glass Icon Context Menu (Long-Press): Quick Shortcuts, Rename, Share, Lock, Hide, Folder, Info & Uninstall! */
@Composable
fun AppContextDialog(
    app: InstalledApp,
    isPinned: Boolean,
    isLocked: Boolean,
    lang: String,
    customLabel: String? = null,
    config: LauncherConfig? = null,
    isSuperIcon: Boolean = false,
    onToggleSuperIcon: () -> Unit = {},
    onRenameApp: (String) -> Unit = {},
    onQuickShortcut: (String) -> Unit = {},
    onTogglePin: () -> Unit,
    onAddToFolder: () -> Unit,
    onToggleLock: () -> Unit,
    onHideApp: () -> Unit,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = lang == "bn"
    var renaming by remember { mutableStateOf(false) }
    var nameDraft by remember(customLabel, app.label) { mutableStateOf(customLabel?.takeIf { it.isNotBlank() } ?: app.label) }
    val lowPkg = app.packageName.lowercase(java.util.Locale.ROOT)
    val shortcuts = remember(lowPkg, bn) {
        when {
            lowPkg.contains("camera") -> listOf("selfie" to (if (bn) "🤳 সেলফি" else "🤳 Selfie"), "video" to (if (bn) "🎥 ভিডিও" else "🎥 Video"))
            lowPkg.contains("phone") || lowPkg.contains("dialer") -> listOf("dial" to (if (bn) "📞 ডায়াল" else "📞 Dial"), "contacts" to (if (bn) "👤 কন্টাক্ট" else "👤 Contacts"))
            lowPkg.contains("note") -> listOf("new_note" to (if (bn) "📝 নতুন নোট" else "📝 New Note"), "mini" to (if (bn) "🪟 মিনি উইন্ডো" else "🪟 Mini Window"))
            else -> listOf("mini" to (if (bn) "🪟 ফ্লোটিং মিনি" else "🪟 Mini Window"), "share" to (if (bn) "📤 শেয়ার" else "📤 Share App"))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9905070B))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .then(
                    if (config != null) Modifier.liquidGlass(config, RoundedCornerShape(30.dp), opacityBoost = 0.25f)
                    else Modifier.clip(RoundedCornerShape(30.dp)).background(Color(0xF515181E)).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(30.dp))
                )
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header with App Icon + Title + Rename toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(nameDraft, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.packageName, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { renaming = !renaming }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Edit, null, tint = Color(0xFFFFB266), modifier = Modifier.size(18.dp))
                }
            }

            if (renaming) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        label = { Text(if (bn) "নতুন নাম" else "Rename App", fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF138808))
                            .clickable {
                                onRenameApp(nameDraft.trim())
                                renaming = false
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(if (bn) "সেভ" else "Save", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Quick App Shortcuts Pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.forEach { (key, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x33FF9933))
                            .border(1.dp, Color(0xFFFF9933).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable {
                                if (key == "share") {
                                    DeviceSystemHelper.shareAppInfo(context, nameDraft, app.packageName)
                                } else {
                                    onQuickShortcut(key)
                                }
                                onDismiss()
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            EdgeToolButton(
                icon = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.AddCircleOutline,
                label = Strings.get(lang, if (isPinned) "unpin_home" else "pin_home"),
                active = isPinned,
                onClick = { onTogglePin(); onDismiss() }
            )
            EdgeToolButton(
                icon = Icons.Rounded.AspectRatio,
                label = if (isSuperIcon) (if (bn) "HyperOS সুপার আইকন (নরমাল করুন)" else "HyperOS Super Icon (Reset)") else (if (bn) "HyperOS সুপার আইকন বড় করুন" else "Make HyperOS Super Icon"),
                active = isSuperIcon,
                onClick = { onToggleSuperIcon(); onDismiss() }
            )
            EdgeToolButton(
                icon = Icons.Rounded.CreateNewFolder,
                label = if (bn) "ফোল্ডারে যোগ করুন" else "Add to Folder",
                active = false,
                onClick = { onDismiss(); onAddToFolder() }
            )
            EdgeToolButton(
                icon = Icons.Rounded.Share,
                label = if (bn) "অ্যাপ শেয়ার করুন" else "Share App",
                active = false,
                onClick = {
                    DeviceSystemHelper.shareAppInfo(context, nameDraft, app.packageName)
                    onDismiss()
                }
            )
            EdgeToolButton(
                icon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                label = if (isLocked) {
                    if (bn) "অ্যাপ আনলক করুন" else "Remove App Lock"
                } else {
                    if (bn) "অ্যাপ লক করুন (PIN/FP)" else "Lock App (PIN/FP)"
                },
                active = isLocked,
                onClick = { onToggleLock(); onDismiss() }
            )
            EdgeToolButton(
                icon = Icons.Rounded.VisibilityOff,
                label = if (bn) "অ্যাপ হাইড করুন" else "Hide App",
                active = false,
                onClick = { onHideApp(); onDismiss() }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    EdgeToolButton(
                        icon = Icons.Rounded.Info,
                        label = Strings.get(lang, "app_info"),
                        active = false,
                        onClick = { onOpenInfo(); onDismiss() }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    EdgeToolButton(
                        icon = Icons.Rounded.DeleteOutline,
                        label = Strings.get(lang, "uninstall"),
                        active = false,
                        onClick = { onUninstall(); onDismiss() }
                    )
                }
            }
        }
    }
}
