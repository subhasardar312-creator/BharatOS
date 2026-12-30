package com.bharatos.launcher.ui.components

import android.media.AudioManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.R
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.Strings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class SettingsPage {
    ROOT,
    CONNECTIONS,
    CONNECTED_DEVICES,
    WALLPAPER_THEME,
    HOME_GESTURES,
    LOCK_AOD,
    DISPLAY_EYE,
    SOUND_VIBRATION,
    NOTIFICATIONS_CC,
    PRIVACY_DASHBOARD,
    SECURITY_PRIVACY,
    PASSWORDS_ACCOUNTS,
    APPS_MANAGER,
    MODES_WELLBEING,
    DEVICE_CARE,
    STORAGE_PAGE,
    MEMORY_PAGE,
    PERFORMANCE_PAGE,
    GAMING_PAGE,
    ACCESSIBILITY_PAGE,
    LOCATION_PAGE,
    LANGUAGE_PAGE,
    BACKUP_RESTORE_PAGE,
    DEVELOPER_PAGE,
    SYSTEM_GENERAL,
    SYSTEM_UPDATE,
    ABOUT_PHONE
}

private val Saffron = Color(0xFFFF9933)
private val ChakraNavy = Color(0xFF000080)
private val IndiaGreen = Color(0xFF138808)
private val SettingsBg = Color(0xFF0A0C10)
private val SettingsCard = Color(0xFF151820)

val OS_ACCENT_COLORS = listOf(
    Color(0xFFFF9933), // Tiranga Saffron
    Color(0xFFD71921), // Nothing Red
    Color(0xFF0A84FF), // iOS Blue
    Color(0xFF10B981), // India Emerald
    Color(0xFFA855F7), // Royal Purple
    Color(0xFF06B6D4)  // Cyber Cyan
)

private data class SettingsEntryMeta(
    val page: SettingsPage,
    val group: Int,
    val icon: ImageVector,
    val iconBg: Color,
    val titleBn: String,
    val titleEn: String,
    val subBn: String,
    val subEn: String,
    val keywords: String
)

private val LocalSettingsGlassConfig = compositionLocalOf { LauncherConfig() }

@Composable
fun BharatOSSettingsScreen(
    config: LauncherConfig,
    allApps: List<InstalledApp>,
    metrics: DeviceMetrics,
    weather: WeatherSnapshot,
    brightnessFraction: Float,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onOpenWallpaperGallery: () -> Unit,
    onOpenWidgetGallery: () -> Unit = {},
    onOpenBharatStore: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenPasswordVault: () -> Unit = {},
    onRefreshMetrics: () -> Unit = {},
    onEnterHomeEditMode: () -> Unit = {},
    onPreviewEdgeLighting: () -> Unit = {},
    initialPageKey: String? = null,
    availableOtaUpdate: OtaReleaseInfo? = null,
    onOtaChecked: (OtaReleaseInfo?) -> Unit = {},
    onPreviewLockScreen: () -> Unit,
    onPreviewAodSleep: () -> Unit,
    onPreviewCharging: () -> Unit,
    onOpenHiddenSpace: () -> Unit,
    onOpenZenMode: () -> Unit = {},
    onPreviewBootAnim: () -> Unit = {},
    onPreviewSetupWizard: () -> Unit = {},
    onPreviewPostUpdate: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val startPage = remember(initialPageKey) {
        when (initialPageKey) {
            "wifi", "connections", "hotspot" -> SettingsPage.CONNECTIONS
            "devices", "bluetooth", "cast" -> SettingsPage.CONNECTED_DEVICES
            "theme", "icons", "glass", "liquid_glass", "wallpaper" -> SettingsPage.WALLPAPER_THEME
            "home", "clock" -> SettingsPage.HOME_GESTURES
            "lock", "lockscreen" -> SettingsPage.LOCK_AOD
            "display" -> SettingsPage.DISPLAY_EYE
            "sound", "volume" -> SettingsPage.SOUND_VIBRATION
            "notifications", "status" -> SettingsPage.NOTIFICATIONS_CC
            "privacy" -> SettingsPage.PRIVACY_DASHBOARD
            "security" -> SettingsPage.SECURITY_PRIVACY
            "passwords", "accounts" -> SettingsPage.PASSWORDS_ACCOUNTS
            "battery", "care" -> SettingsPage.DEVICE_CARE
            "storage" -> SettingsPage.STORAGE_PAGE
            "memory", "ram" -> SettingsPage.MEMORY_PAGE
            "performance" -> SettingsPage.PERFORMANCE_PAGE
            "game", "gaming" -> SettingsPage.GAMING_PAGE
            "accessibility" -> SettingsPage.ACCESSIBILITY_PAGE
            "location", "gps" -> SettingsPage.LOCATION_PAGE
            "language" -> SettingsPage.LANGUAGE_PAGE
            "apps" -> SettingsPage.APPS_MANAGER
            "modes", "wellbeing" -> SettingsPage.MODES_WELLBEING
            "backup" -> SettingsPage.BACKUP_RESTORE_PAGE
            "developer" -> SettingsPage.DEVELOPER_PAGE
            "system" -> SettingsPage.SYSTEM_GENERAL
            "update" -> SettingsPage.SYSTEM_UPDATE
            "about" -> SettingsPage.ABOUT_PHONE
            else -> SettingsPage.ROOT
        }
    }
    var currentPage by remember(initialPageKey) { mutableStateOf(startPage) }
    var searchQuery by remember { mutableStateOf("") }

    // Pressing Back inside a sub-page navigates back to Settings Root instead of exiting Settings
    BackHandler(enabled = currentPage != SettingsPage.ROOT) {
        currentPage = SettingsPage.ROOT
    }

    val entries = remember(config, metrics, allApps.size) {
        listOf(
            // Group 1: Network & Connectivity
            SettingsEntryMeta(SettingsPage.CONNECTIONS, 1, Icons.Rounded.Wifi, Color(0xFF0A84FF), "নেটওয়ার্ক ও ইন্টারনেট", "Network & Internet", "Wi-Fi, 5G ডেটা, হটস্পট, VPN, Private DNS, এয়ারপ্লেন", "Wi-Fi, Mobile Data, Hotspot, VPN, Private DNS, Airplane", "wifi hotspot 5g sim network internet vpn dns airplane"),
            SettingsEntryMeta(SettingsPage.CONNECTED_DEVICES, 1, Icons.Rounded.DevicesOther, Color(0xFF2563EB), "কানেক্টেড ডিভাইস", "Connected Devices", "ব্লুটুথ (${if (metrics.isBluetoothOn) "ON" else "OFF"}), NFC, কাস্ট, নিয়ারবাই শেয়ার", "Bluetooth, NFC, Cast, Nearby Share, Audio Output", "bluetooth nfc cast nearby share headphones earbuds"),
            // Group 2: Display, Personalization & Audio
            SettingsEntryMeta(SettingsPage.DISPLAY_EYE, 2, Icons.Rounded.WbSunny, Color(0xFFFF9F0A), "ডিসপ্লে (${metrics.currentRefreshHz}Hz)", "Display (${metrics.currentRefreshHz}Hz)", "ম্যাক্স ${metrics.maxSupportedRefreshHz}Hz • ব্রাইটনেস, কালার প্রোফাইল, থিম মোড", "Hardware Max ${metrics.maxSupportedRefreshHz}Hz • Brightness, Color, Theme Mode", "display brightness refresh hz eye comfort amoled dark light"),
            SettingsEntryMeta(SettingsPage.HOME_GESTURES, 2, Icons.Rounded.Widgets, Color(0xFFEC4899), "হোম স্ক্রিন, ক্লক ও উইজেট", "Home Screen", "গ্রিড, ডক, ক্লক, ১৭+ উইজেট ও জেসচার", "Grid, Dock, Clock Studio, 17+ Widgets & Gestures", "home clock widget gesture double tap grid dock"),
            SettingsEntryMeta(SettingsPage.WALLPAPER_THEME, 2, Icons.Rounded.AutoAwesome, Saffron, "ওয়ালপেপার ও থিম স্টুডিও", "Wallpaper & Style", "লিকুইড গ্লাস, ৭টি আইকন প্যাক, থিম স্টুডিও ও ২৮৮+ HD ছবি", "Liquid Glass, 7 Icon Packs, Theme Studio & HD Wallpapers", "wallpaper theme liquid glass icon shape pack font studio"),
            SettingsEntryMeta(SettingsPage.SOUND_VIBRATION, 2, Icons.AutoMirrored.Rounded.VolumeUp, Color(0xFFFF375F), "সাউন্ড, ভলিউম ও ইকুয়ালাইজার", "Sound & Vibration", "মাল্টি-স্ট্রিম ভলিউম, বাস বুস্ট, EQ ও হ্যাপটিক", "Multi-Stream Volume, Equalizer, Bass Boost & Haptics", "sound volume eq equalizer bass ring silent vibrate dnd"),
            SettingsEntryMeta(SettingsPage.NOTIFICATIONS_CC, 2, Icons.Rounded.NotificationsActive, Color(0xFF06B6D4), "নোটিফিকেশন ও কন্ট্রোল সেন্টার", "Notifications", "স্ট্যাটাস বার, এজ লাইট, হিস্ট্রি ও কন্ট্রোল সেন্টার", "Status Bar, Edge Light, History & Control Center", "notification control center status edge badge history"),
            SettingsEntryMeta(SettingsPage.LOCK_AOD, 2, Icons.Rounded.PhonelinkLock, Color(0xFF8B5CF6), "লক স্ক্রিন ও AOD", "Lock Screen", "৭টি ঘড়ি স্টাইল, ডেপথ, শর্টকাট ও ফিঙ্গারপ্রিন্ট", "7 Clock Styles, Depth, Shortcuts & Fingerprint", "lock screen aod fingerprint depth clock pin owner"),
            // Group 3: Privacy, Security, Passwords, Apps & Resources
            SettingsEntryMeta(SettingsPage.PRIVACY_DASHBOARD, 3, Icons.Rounded.PrivacyTip, Color(0xFF0D9488), "প্রাইভেসি", "Privacy", "ক্যামেরা/মাইক ডট, প্রিভিউ মাস্ক ও পারমিশন অডিট", "Camera/Mic Dot, Lock Previews & Permissions", "privacy dot mic camera permission dashboard"),
            SettingsEntryMeta(SettingsPage.SECURITY_PRIVACY, 3, Icons.Rounded.Security, Color(0xFF14B8A6), "সিকিউরিটি ও অ্যাপ লক", "Security", "লকড (${config.lockedPackages.size}) • ভল্ট (${config.hiddenPackages.size}) • পিন ও বায়োমেট্রিক", "App Lock (${config.lockedPackages.size}) • Vault • Biometrics", "security app lock hide vault pin biometric"),
            SettingsEntryMeta(SettingsPage.PASSWORDS_ACCOUNTS, 3, Icons.Rounded.VpnKey, Color(0xFF6366F1), "পাসওয়ার্ড ও অ্যাকাউন্টস", "Passwords and accounts", "AndroidKeyStore AES-256 পাসওয়ার্ড ভল্ট ও সিঙ্ক অ্যাকাউন্ট", "AES-256 Password Vault & System Accounts", "password passwords account accounts vault sync"),
            SettingsEntryMeta(SettingsPage.APPS_MANAGER, 3, Icons.Rounded.Apps, Color(0xFF5E5CE6), "অ্যাপ্লিকেশন (${allApps.size})", "Applications (${allApps.size})", "সব অ্যাপ খুঁজুন, লক/হাইড, আনইনস্টল ও ডিফল্ট হোম", "Manage Apps, Permissions, Uninstall & Default Home", "apps applications uninstall permission default"),
            SettingsEntryMeta(SettingsPage.DEVICE_CARE, 3, Icons.Rounded.BatteryChargingFull, Color(0xFF30D158), "ব্যাটারি (${metrics.batteryPct}%)", "Battery (${metrics.batteryPct}%)", "${metrics.batteryHealthBn} • ${String.format("%.1f°C", metrics.batteryTempC)} • ${metrics.batteryPlugType}", "${metrics.batteryHealthEn} • ${String.format("%.1f°C", metrics.batteryTempC)} • ${metrics.batteryPlugType}", "battery health charging temp watts saver"),
            SettingsEntryMeta(SettingsPage.STORAGE_PAGE, 3, Icons.Rounded.Storage, Color(0xFFF59E0B), "স্টোরেজ", "Storage", String.format("%.1f / %.0f GB ব্যবহৃত", metrics.storageUsedGb, metrics.storageTotalGb), String.format("%.1f / %.0f GB used", metrics.storageUsedGb, metrics.storageTotalGb), "storage space clean cache files"),
            SettingsEntryMeta(SettingsPage.MEMORY_PAGE, 3, Icons.Rounded.Memory, Color(0xFF3B82F6), "মেমোরি (RAM)", "Memory", String.format("%.1f / %.1f GB ব্যবহৃত", metrics.ramUsedGb, metrics.ramTotalGb), String.format("%.1f / %.1f GB used", metrics.ramUsedGb, metrics.ramTotalGb), "memory ram boost trim"),
            SettingsEntryMeta(SettingsPage.PERFORMANCE_PAGE, 3, Icons.Rounded.Speed, Color(0xFF10B981), "পারফরম্যান্স ও থার্মাল", "Performance", "থার্মাল: ${metrics.thermalStatusLabel} • রিডিউসড মোশন", "Thermal: ${metrics.thermalStatusLabel} • Motion & FPS", "performance thermal fps motion gpu cpu"),
            SettingsEntryMeta(SettingsPage.GAMING_PAGE, 3, Icons.Rounded.SportsEsports, Color(0xFFA855F7), "গেমিং সেন্টার", "Gaming", "গেম স্পেস HUD, লাইভ FPS/Ping ও গেম লাইব্রেরি", "Game Space HUD, Live FPS/Ping & Game Library", "game gaming fps ping hud bypass"),
            // Group 4: Accessibility, System, OTA & About
            SettingsEntryMeta(SettingsPage.ACCESSIBILITY_PAGE, 4, Icons.Rounded.AccessibilityNew, Color(0xFF22C55E), "অ্যাক্সেসিবিলিটি", "Accessibility", "রিডিউসড মোশন, হাই-কনট্রাস্ট, বড় ফন্ট ও TalkBack", "Reduced Motion, Contrast, Font Scale & Services", "accessibility talkback zoom contrast caption motion"),
            SettingsEntryMeta(SettingsPage.LOCATION_PAGE, 4, Icons.Rounded.LocationOn, Color(0xFF06B6D4), "লোকেশন (GPS)", "Location", "সিস্টেম GPS ও Wi-Fi স্ক্যান পারমিশন", "System GPS & Wi-Fi Scan Permission", "location gps fine"),
            SettingsEntryMeta(SettingsPage.LANGUAGE_PAGE, 4, Icons.Rounded.Language, Color(0xFF64748B), "ভাষা ও অঞ্চল (১২টি)", "Language (12)", "${Strings.languageDisplayName(config.language)} • ১২টি ভারতীয় ও আন্তর্জাতিক ভাষা", "${Strings.languageDisplayName(config.language)} • 12 Indian & Global Languages", "language bangla hindi tamil telugu malayalam kannada marathi gujarati punjabi urdu"),
            SettingsEntryMeta(SettingsPage.MODES_WELLBEING, 4, Icons.Rounded.SelfImprovement, Color(0xFFEAB308), "ডিজিটাল ওয়েলবিয়িং", "Digital Wellbeing", "ফোকাস মোড: ${config.routineMode.label} • অ্যাপ টাইমার ও রুটিন", "Focus Mode: ${config.routineMode.label} • App Timers & Routines", "wellbeing digital timer focus mode routine grayscale"),
            SettingsEntryMeta(SettingsPage.SYSTEM_UPDATE, 4, Icons.Rounded.SystemUpdate, IndiaGreen, "সিস্টেম আপডেট (OTA)", "System Updates", "Bharat OS ${OtaUpdateManager.currentVersionName(context)} • অটো-আপডেট", "Bharat OS ${OtaUpdateManager.currentVersionName(context)} • Auto-Update", "update ota software version patch"),
            SettingsEntryMeta(SettingsPage.BACKUP_RESTORE_PAGE, 4, Icons.Rounded.Backup, Color(0xFF0EA5E9), "ব্যাকআপ ও রিস্টোর", "Backup and Restore", ".bharatos ফাইল এক্সপোর্ট, ইমপোর্ট ও রিসেট", ".bharatos Export, Import & Factory Reset", "backup restore export import reset bharatos"),
            SettingsEntryMeta(SettingsPage.DEVELOPER_PAGE, 4, Icons.Rounded.Code, Color(0xFF6366F1), "ডেভেলপার অপশনস", "Developer Options", "বুট অ্যানিমেশন, FPS ওভারলে ও ডায়াগনস্টিকস", "Boot Sequence, FPS Overlay & Diagnostics", "developer debug fps boot animation usb"),
            SettingsEntryMeta(SettingsPage.ABOUT_PHONE, 4, Icons.Rounded.PhoneAndroid, HeritageRoyalMaroon, "Bharat OS 3.0 সম্পর্কে", "About BHARAT OS", "Kranti 1857 • Android ${metrics.androidRelease} • ${metrics.currentRefreshHz}Hz", "Kranti 1857 • Android ${metrics.androidRelease} • ${metrics.currentRefreshHz}Hz", "about phone bharatos 3.0 kranti 1857 android model ram kernel")
        )
    }

    val screenBg = when (config.themeColorSchemeMode) {
        2 -> Color(0xFF000000)
        1 -> Color(0xE81C1714)
        else -> if (config.liquidGlassEverywhere) Color(0xAD060911) else SettingsBg
    }

    CompositionLocalProvider(LocalSettingsGlassConfig provides config) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState != SettingsPage.ROOT
                if (forward) {
                    (slideInHorizontally(tween(250)) { it / 3 } + fadeIn(tween(210))) togetherWith
                        (slideOutHorizontally(tween(230)) { -it / 5 } + fadeOut(tween(170)))
                } else {
                    (slideInHorizontally(tween(250)) { -it / 3 } + fadeIn(tween(210))) togetherWith
                        (slideOutHorizontally(tween(230)) { it / 3 } + fadeOut(tween(170)))
                }
            },
            label = "settings_nav"
        ) { page ->
            when (page) {
                SettingsPage.ROOT -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = if (q.isEmpty()) entries else entries.filter {
                        it.titleBn.lowercase().contains(q) ||
                            it.titleEn.lowercase().contains(q) ||
                            it.subBn.lowercase().contains(q) ||
                            it.subEn.lowercase().contains(q) ||
                            it.keywords.contains(q)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BHARAT OS 3.0 • KRANTI 1857 EDITION",
                                color = HeritageAntiqueGold.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.4.sp
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        Text(
                            text = if (bn) "সেটিংস" else "Settings",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    if (bn) "সব সেটিংস খুঁজুন (Kranti 1857, ওয়ালপেপার, ডাবল ট্যাপ...)" else "Search all OS settings...",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, null, tint = Color.White.copy(alpha = 0.6f))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = HeritageAntiqueGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                focusedContainerColor = SettingsCard,
                                unfocusedContainerColor = SettingsCard
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (q.isEmpty()) {
                            // Bharat OS 3.0 Kranti 1857 Profile Hero Card -> About Bharat OS 3.0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF3A0B14), Color(0xFF1A1214), Color(0xFF281D0D))))
                                    .border(1.2.dp, HeritageAntiqueGold.copy(alpha = 0.48f), RoundedCornerShape(26.dp))
                                    .clickable { currentPage = SettingsPage.ABOUT_PHONE }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(HeritageRoyalMaroon, Color(0xFF2B0E12))))
                                        .border(1.5.dp, HeritageAntiqueGold, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "3.0",
                                        color = Color(0xFFFFE599),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Serif
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bharat OS 3.0", color = Color(0xFFFFE599), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                                    Text(
                                        text = if (bn) "Kranti 1857 • Android ${metrics.androidRelease} • ${metrics.currentRefreshHz}Hz" else "Kranti 1857 Edition • Android ${metrics.androidRelease} • ${metrics.currentRefreshHz}Hz",
                                        color = HeritageParchment.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = HeritageAntiqueGold)
                            }

                            // Red Dot Software Update Available Banner (like iOS Settings!)
                            availableOtaUpdate?.takeIf { it.isUpdateAvailable }?.let { pendingOta ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF3A1216), Color(0xFF231319))))
                                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                                        .clickable { currentPage = SettingsPage.SYSTEM_UPDATE }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("1", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (bn) "নতুন BharatOS আপডেট এসেছে!" else "BharatOS Update Available!",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (bn) "${pendingOta.versionName} • ইনস্টল করতে ট্যাপ করুন" else "${pendingOta.versionName} • Tap to install",
                                            color = Color(0xFFFCA5A5),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, null, tint = Color.White)
                                }
                            }

                            val hasOtaUpdate = availableOtaUpdate?.isUpdateAvailable == true
                            listOf(1, 2, 3, 4).forEach { grp ->
                                val grpItems = entries.filter { it.group == grp }
                                SettingsGroupCard {
                                    grpItems.forEachIndexed { idx, item ->
                                        if (idx > 0) SettingsDivider()
                                        SettingsRowItem(
                                            icon = item.icon,
                                            iconBg = item.iconBg,
                                            title = if (bn) item.titleBn else item.titleEn,
                                            subtitle = if (item.page == SettingsPage.SYSTEM_UPDATE && hasOtaUpdate) {
                                                if (bn) "🔴 নতুন আপডেট প্রস্তুত: ${availableOtaUpdate?.versionName}" else "🔴 New Update Ready: ${availableOtaUpdate?.versionName}"
                                            } else {
                                                if (bn) item.subBn else item.subEn
                                            },
                                            showRedDot = item.page == SettingsPage.SYSTEM_UPDATE && hasOtaUpdate,
                                            onClick = { currentPage = item.page }
                                        )
                                    }
                                }
                            }
                        } else {
                            if (filtered.isEmpty()) {
                                Text(
                                    text = if (bn) "কোনো সেটিংস পাওয়া যায়নি" else "No matching settings found",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(16.dp)
                                )
                            } else {
                                val hasOtaUpdate = availableOtaUpdate?.isUpdateAvailable == true
                                SettingsGroupCard {
                                    filtered.forEachIndexed { idx, item ->
                                        if (idx > 0) SettingsDivider()
                                        SettingsRowItem(
                                            icon = item.icon,
                                            iconBg = item.iconBg,
                                            title = if (bn) item.titleBn else item.titleEn,
                                            subtitle = if (bn) item.subBn else item.subEn,
                                            showRedDot = item.page == SettingsPage.SYSTEM_UPDATE && hasOtaUpdate,
                                            onClick = { currentPage = item.page }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // 1. NETWORK & INTERNET
                SettingsPage.CONNECTIONS -> {
                    var wifiEnabled by remember { mutableStateOf(metrics.isWifiOn) }
                    var btEnabled by remember { mutableStateOf(metrics.isBluetoothOn) }
                    SubSettingsScaffold(if (bn) "নেটওয়ার্ক ও ইন্টারনেট" else "Network & Internet", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = "Wi-Fi",
                                subtitle = if (wifiEnabled) (if (bn) "চালু আছে • নেটওয়ার্ক পাল্টাতে নিচে ট্যাপ করুন" else "Connected • Tap below for networks") else (if (bn) "বন্ধ আছে" else "Off"),
                                checked = wifiEnabled,
                                onCheckedChange = {
                                    DeviceSystemHelper.toggleWifiDirect(context)
                                    wifiEnabled = !wifiEnabled
                                }
                            )
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.WifiFind, Color(0xFF0A84FF), if (bn) "Wi-Fi নেটওয়ার্ক তালিকা" else "Wi-Fi Networks", if (bn) "নতুন Wi-Fi কানেক্ট করুন" else "Choose Wi-Fi network") {
                                DeviceSystemHelper.openInternetPanel(context)
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ব্লুটুথ (Bluetooth)" else "Bluetooth",
                                subtitle = if (btEnabled) (if (bn) "চালু আছে • সরাসরি অন/অফ" else "Active • Direct toggle") else (if (bn) "বন্ধ আছে" else "Off"),
                                checked = btEnabled,
                                onCheckedChange = {
                                    DeviceSystemHelper.toggleBluetoothDirect(context)
                                    btEnabled = !btEnabled
                                }
                            )
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Headphones, Color(0xFF2563EB), if (bn) "পেয়ার করা ব্লুটুথ ডিভাইস" else "Paired Bluetooth Devices", if (bn) "ইয়ারবাডস, স্পিকার ও ঘড়ি কানেক্ট করুন" else "Earbuds, speakers & watches") {
                                DeviceSystemHelper.openBluetoothSettings(context)
                            }
                        }

                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.CellTower, Color(0xFF30D158), if (bn) "সিম ও 5G মোবাইল ডেটা" else "SIM & 5G Mobile Network", if (bn) "মোবাইল ডেটা, VoLTE ও রোমিং" else "5G data, SIMs & roaming") {
                                DeviceSystemHelper.openMobileDataSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.WifiTethering, Saffron, if (bn) "পার্সোনাল হটস্পট ও টিথারিং" else "Personal Hotspot & Tethering", if (bn) "Wi-Fi হটস্পট নাম ও পাসওয়ার্ড" else "Share internet via Wi-Fi Hotspot") {
                                DeviceSystemHelper.openHotspotSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.DataUsage, Color(0xFF06B6D4), if (bn) "ডেটা ব্যবহার ও ডেটা সেভার" else "Data Usage & Data Saver", if (bn) "কোন অ্যাপ কত ইন্টারনেট ব্যবহার করছে" else "Monitor mobile & Wi-Fi data usage") {
                                DeviceSystemHelper.openDataUsageSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.VpnKey, Color(0xFF8B5CF6), if (bn) "VPN ও প্রাইভেট DNS" else "VPN & Private DNS", if (bn) "সুরক্ষিত নেটওয়ার্ক ও অ্যাড-ব্লক DNS" else "Manage VPN profiles & DNS") {
                                DeviceSystemHelper.openVpnSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.AirplanemodeActive, Color(0xFFFF9F0A), if (bn) "এয়ারপ্লেন মোড" else "Airplane Mode", if (bn) "সব ওয়্যারলেস নেটওয়ার্ক নিয়ন্ত্রণ" else "Disable all wireless radios") {
                                DeviceSystemHelper.openAirplaneSettings(context)
                            }
                        }
                    }
                }

                // 2. WALLPAPERS, GLOBAL HYBRID OS ENGINE & THEME STUDIO
                SettingsPage.WALLPAPER_THEME -> {
                    SubSettingsScaffold(if (bn) "হাইব্রিড OS, ওয়ালপেপার ও থিম ল্যাব" else "Hybrid OS, Wallpapers & Theme Lab", { currentPage = SettingsPage.ROOT }) {
                        // 1-Click Global Hybrid OS Look Switcher (iOS, One UI, ColorOS, Nothing, HyperOS, Pixel You, Hybrid Mix)
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (bn) "🌐 গ্লোবাল হাইব্রিড OS লুক (১ ক্লিকে বদলান)" else "🌐 Global Hybrid OS Look (1-Click Switch)",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (bn) "iOS, One UI, ColorOS/OriginOS, Nothing OS, HyperOS বা Pixel Material You—যেকোনো OS-এর লুক বা মিক্স মোড বেছে নিন:" else "Instantly transform into iOS, One UI, ColorOS, Nothing OS, HyperOS, Pixel Material You, or Hybrid Mix:",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(OsLookPreset.entries) { preset ->
                                        val selected = config.osLookPreset == preset
                                        Column(
                                            modifier = Modifier
                                                .width(146.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(if (selected) Saffron else Color.White.copy(alpha = 0.09f))
                                                .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                                .clickable {
                                                    onUpdateConfig(HybridDesignEngine.applyPreset(config, preset))
                                                    DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
                                                    Toast.makeText(context, "✓ ${if (bn) preset.nameBn else preset.nameEn}", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (bn) preset.nameBn else preset.nameEn,
                                                color = if (selected) Color.Black else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (bn) preset.tagBn else preset.tagEn,
                                                color = if (selected) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.62f),
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "🎨 Pixel Material You (ওয়ালপেপার অটো-কালার)" else "🎨 Pixel Material You (Wallpaper Dynamic Color)",
                                subtitle = if (bn) "ওয়ালপেপারের রঙ অনুযায়ী পুরো সিস্টেম ও আইকনের রঙ অটোমেটিক বদলে যাবে" else "Automatically extracts vibrant accent color from your active wallpaper",
                                checked = config.materialYouDynamicColor,
                                onCheckedChange = { onUpdateConfig(config.copy(materialYouDynamicColor = it)) }
                            )
                            SettingsDivider()
                            SettingsRowItem(
                                icon = Icons.Rounded.Palette,
                                iconBg = Color(0xFFA855F7),
                                title = if (bn) "Bharat থিম স্টুডিও (সেভ / এক্সপোর্ট .json)" else "Custom Theme Studio (Save / Export / Import)",
                                subtitle = if (bn) "নিজের থিম তৈরি, সেভ, শেয়ার ও ইমপোর্ট করুন" else "Create, save, export & import custom .bharattheme.json"
                            ) {
                                onDismiss()
                                onOpenThemeStudio()
                            }
                        }

                        // Hero Launch Card -> 288+ Wallpaper Store
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(SettingsCard)
                                .border(1.dp, Saffron.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(66.dp)
                                        .height(126.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                ) {
                                    BharatWallpaperBackdrop(
                                        wallpaperId = config.wallpaperId,
                                        weather = weather,
                                        modifier = Modifier.fillMaxSize(),
                                        rev = config.customWallpaperRev
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (bn) "বর্তমান ওয়ালপেপার" else "Active Wallpaper",
                                        color = Saffron,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = WallpaperEngine.displayName(config.wallpaperId, bn),
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (bn) "${WallpaperEngine.catalog.size}+ ইন-বিল্ট HD ওয়ালপেপার (ভারত, তাজমহল, মন্ডালা, iOS মেশ, অরোরা, প্রকৃতি, Nothing ও স্পেস) এবং ফোনের গ্যালারি ছবি!" else "${WallpaperEngine.catalog.size}+ Built-in HD Wallpapers + Gallery Photo support!",
                                        color = Color.White.copy(alpha = 0.68f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onOpenWallpaperGallery,
                                    colors = ButtonDefaults.buttonColors(containerColor = Saffron),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Icon(Icons.Rounded.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (bn) "২৮৮+ ওয়ালপেপার স্টোর খুলুন" else "Open 288+ Wallpaper Store",
                                        color = Color.Black,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val pick = WallpaperEngine.catalog.random()
                                        onUpdateConfig(config.copy(wallpaperId = pick.id))
                                        DeviceSystemHelper.vibrateHaptic(context, 16L)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Live Weather & Auto-Shuffle
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "লাইভ ওয়েদার অ্যানিমেটেড ওয়ালপেপার" else "Live Weather Animated Wallpaper",
                                subtitle = "${if (bn) weather.city.nameBn else weather.city.nameEn} • ${weather.tempC}°C (${if (bn) weather.labelBn else weather.labelEn})",
                                checked = config.wallpaperId == WallpaperEngine.WEATHER_LIVE,
                                onCheckedChange = {
                                    onUpdateConfig(config.copy(wallpaperId = if (it) WallpaperEngine.WEATHER_LIVE else WallpaperEngine.DEFAULT_ID))
                                }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (bn) "আবহাওয়ার শহর নির্বাচন করুন" else "Weather City", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(IndianCity.entries) { city ->
                                        val active = config.city == city
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(city = city)) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(if (bn) city.nameBn else city.nameEn, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "অটো ওয়ালপেপার চেঞ্জ (আনলক করলে)" else "Auto-Shuffle Wallpaper on Unlock",
                                subtitle = if (bn) "প্রতিবার ফোন আনলক করলে নতুন HD ওয়ালপেপার দেখাবে" else "Fresh HD wallpaper automatically when unlocking",
                                checked = config.autoShuffleWallpaper,
                                onCheckedChange = { onUpdateConfig(config.copy(autoShuffleWallpaper = it)) }
                            )
                        }

                        // Global Liquid Glass & Frosted Glass Studio (Applied Everywhere!)
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "সব জায়গায় লিকুইড গ্লাস (Liquid Glass Everywhere)" else "Apply Liquid Glass Everywhere",
                                subtitle = if (bn) "হোম উইজেট, ডক, সেটিংস, কন্ট্রোল সেন্টার, নোটিফিকেশন, অ্যাপ ড্রয়ার, লক স্ক্রিন ও সব অ্যাপে" else "Widgets, Dock, Settings, Control/Notification Center, Drawer, Lock Screen & Apps",
                                checked = config.liquidGlassEverywhere,
                                onCheckedChange = { onUpdateConfig(config.copy(liquidGlassEverywhere = it)) }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (bn) "💎 লিকুইড গ্লাস ও ফ্রস্টেড স্টুডিও (৬টি স্টাইল)" else "💎 Liquid & Frosted Glass Studio (6 Styles)",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                // Live Liquid Glass Preview Card over current HD wallpaper
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                ) {
                                    BharatWallpaperBackdrop(
                                        wallpaperId = config.wallpaperId,
                                        weather = weather,
                                        modifier = Modifier.fillMaxSize(),
                                        rev = config.customWallpaperRev
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                            .align(Alignment.Center)
                                            .liquidGlass(config, RoundedCornerShape(config.glassCornerRadiusDp.dp))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = glassStyleLabel(config.glassStyle, bn),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${(config.glassOpacity * 100).toInt()}% • ${config.glassCornerRadiusDp}dp",
                                            color = Saffron,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items((0..5).toList()) { idx ->
                                        val active = config.glassStyle == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(glassStyle = idx, liquidGlassEverywhere = true)) }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = glassStyleLabel(idx, bn),
                                                color = if (active) Color.Black else Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Glass Tint Color Picker
                                Text(if (bn) "লিকুইড গ্লাস টিন্ট কালার" else "Liquid Glass Tint Color", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GLASS_TINT_COLORS.forEachIndexed { idx, col ->
                                        val active = config.glassTintIndex == idx
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (idx == 0) Brush.sweepGradient(listOf(Saffron, Color.White, IndiaGreen, Color(0xFF38BDF8))) else Brush.linearGradient(listOf(col, col)))
                                                .border(if (active) 3.dp else 1.dp, if (active) Color.White else Color.White.copy(alpha = 0.3f), CircleShape)
                                                .clickable { onUpdateConfig(config.copy(glassTintIndex = idx)) }
                                        )
                                    }
                                }

                                Column {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (bn) "গ্লাস ফ্রস্ট / স্বচ্ছতা (Opacity)" else "Glass Frost / Opacity", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                        Text("${(config.glassOpacity * 100).toInt()}%", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Slider(
                                        value = config.glassOpacity,
                                        onValueChange = { onUpdateConfig(config.copy(glassOpacity = it)) },
                                        valueRange = 0.14f..0.85f
                                    )
                                }

                                Column {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (bn) "গ্লাস কার্ডের কর্নার রাউন্ডনেস" else "Liquid Glass Corner Radius", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                        Text("${config.glassCornerRadiusDp} dp", color = Color(0xFF38BDF8), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Slider(
                                        value = config.glassCornerRadiusDp.toFloat(),
                                        onValueChange = { onUpdateConfig(config.copy(glassCornerRadiusDp = it.toInt().coerceIn(14, 34))) },
                                        valueRange = 14f..34f
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (bn) "লিকুইড স্পেকুলার রিফ্র্যাকশন বর্ডার" else "Liquid Specular Edge Highlight", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(if (bn) "iOS 26 স্টাইল গ্লাসের চকচকে প্রান্ত" else "iOS 26 prismatic glass edge sheen", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = config.liquidSpecularHighlight,
                                        onCheckedChange = { onUpdateConfig(config.copy(liquidSpecularHighlight = it)) }
                                    )
                                }
                            }
                        }

                        // Complete App Icon Customization Studio (Live Multi-App Preview + 6 Packs + 6 Shapes + Size + Scale + Labels!)
                        SettingsGroupCard {
                            val accentCol = OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Saffron }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (bn) "🎨 অ্যাপ আইকন কাস্টমাইজেশন স্টুডিও" else "🎨 App Icon Customization Studio",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                // Live Interactive Icon Preview Strip over User's Real HD Wallpaper!
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(112.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                ) {
                                    BharatWallpaperBackdrop(
                                        wallpaperId = config.wallpaperId,
                                        weather = weather,
                                        modifier = Modifier.fillMaxSize(),
                                        rev = config.customWallpaperRev
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val sampleApps = remember(allApps) { allApps.take(4) }
                                        if (sampleApps.isNotEmpty()) {
                                            sampleApps.forEach { app ->
                                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                                    AppIconCell(
                                                        app = app,
                                                        nothingMono = config.nothingMonochrome,
                                                        showLabel = config.showAppLabels,
                                                        iconSize = config.appIconSizeDp.coerceIn(38, 66).dp,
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
                                                }
                                            }
                                        } else {
                                            val previewShape = resolveAppIconShape(config.iconShapeMode, config.nothingMonochrome)
                                            Box(
                                                modifier = Modifier.size(config.appIconSizeDp.dp).clip(previewShape).background(Brush.linearGradient(listOf(Saffron, IndiaGreen))),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size((config.appIconSizeDp * 0.5f).dp))
                                            }
                                        }
                                    }
                                }

                                // 7 App Icon Theme Packs (including v3.0 1857 Heritage Bronze Squircle!)
                                Text(if (bn) "অ্যাপ আইকন থিম / প্যাক (৭টি স্টাইল)" else "App Icon Theme Pack (7 Styles)", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                val iconThemes = if (bn) {
                                    listOf("অরিজিনাল", "লিকুইড গ্লাস", "ডার্ক মোড", "Nothing মনো", "অ্যাকসেন্ট টিন্ট", "নিওন গ্লো", "🏛️ ১৮৫৭ হেরিটেজ ব্রোঞ্জ")
                                } else {
                                    listOf("Original", "Liquid Glass", "iOS Dark", "Nothing Mono", "Accent Tint", "Neon Glow", "🏛️ 1857 Heritage Bronze")
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(iconThemes.indices.toList()) { idx ->
                                        val act = config.iconThemeMode == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) (if (idx == 6) HeritageAntiqueGold else Saffron) else Color.White.copy(alpha = 0.12f))
                                                .clickable {
                                                    onUpdateConfig(config.copy(iconThemeMode = idx, nothingMonochrome = (idx == 3)))
                                                }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Text(iconThemes[idx], color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // 6 App Icon Shapes
                                Text(if (bn) "অ্যাপ আইকন শেপ (৬টি আকার)" else "App Icon Shape (6 Shapes)", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                val shapes = if (bn) listOf("iOS স্কোয়ার্কল", "One UI", "গোল", "শার্প", "টিয়ারড্রপ", "সফট পিল") else listOf("Squircle", "One UI", "Circle", "Sharp", "Teardrop", "Soft Pill")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(shapes.indices.toList()) { idx ->
                                        val active = config.iconShapeMode == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(iconShapeMode = idx)) }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Text(shapes[idx], color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Icon Size Slider (38..72 dp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "অ্যাপ আইকন সাইজ (ছোট ↔ বড়)" else "App Icon Size", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${config.appIconSizeDp} dp", color = Color(0xFF34D399), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = config.appIconSizeDp.toFloat(),
                                    onValueChange = { onUpdateConfig(config.copy(appIconSizeDp = it.toInt().coerceIn(38, 72))) },
                                    valueRange = 38f..72f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        44 to (if (bn) "ছোট" else "Small"),
                                        54 to (if (bn) "মাঝারি" else "Medium"),
                                        62 to (if (bn) "বড়" else "Large"),
                                        70 to (if (bn) "বিশাল" else "XL")
                                    ).forEach { (dpVal, lbl) ->
                                        val act = config.appIconSizeDp == dpVal
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Color.White else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(appIconSizeDp = dpVal)) }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Inner Icon Zoom / Padding Slider
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "আইকন ভেতরের ছবি জুম" else "Inner Icon Artwork Scale", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${(config.iconInnerScale * 100).toInt()}%", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.iconInnerScale,
                                    onValueChange = { onUpdateConfig(config.copy(iconInnerScale = it)) },
                                    valueRange = 0.58f..0.96f
                                )

                                // Label Size Slider
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "অ্যাপ নামের ফন্ট সাইজ" else "App Label Font Size", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${config.iconLabelSizeSp} sp", color = Color(0xFF38BDF8), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.iconLabelSizeSp.toFloat(),
                                    onValueChange = { onUpdateConfig(config.copy(iconLabelSizeSp = it.toInt().coerceIn(9, 14))) },
                                    valueRange = 9f..14f
                                )

                                // Icon Corner Roundness Slider (4..28 dp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "আইকন কর্নার রাউন্ডনেস" else "Icon Corner Roundness", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${config.iconCornerRadiusDp} dp", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.iconCornerRadiusDp.toFloat(),
                                    onValueChange = { onUpdateConfig(config.copy(iconCornerRadiusDp = it.toInt().coerceIn(4, 28))) },
                                    valueRange = 4f..28f
                                )

                                // Icon Border Thickness Slider (0..2.5 dp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "আইকন বর্ডার পুরুত্ব" else "Icon Border Thickness", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text(String.format("%.1f dp", config.iconBorderWidthDp), color = Color(0xFF34D399), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.iconBorderWidthDp,
                                    onValueChange = { onUpdateConfig(config.copy(iconBorderWidthDp = it.coerceIn(0f, 2.5f))) },
                                    valueRange = 0f..2.5f
                                )

                                // System Font Family Picker (5 Styles)
                                Text(if (bn) "সিস্টেম ফন্ট স্টাইল (Typography)" else "System Font Style", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        listOf(
                                            0 to "Default Sans",
                                            1 to "Nothing Dot",
                                            2 to "Classic Serif",
                                            3 to "Rounded UI",
                                            4 to "Art Display"
                                        )
                                    ) { (fIdx, fName) ->
                                        val act = config.systemFontStyle == fIdx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.10f))
                                                .clickable { onUpdateConfig(config.copy(systemFontStyle = fIdx)) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                fName,
                                                color = if (act) Color.Black else Color.White,
                                                fontSize = 11.sp,
                                                fontFamily = HybridDesignEngine.resolveFontFamily(fIdx),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "আইকন ৩ডি ড্রপ শ্যাডো (Icon Shadow)" else "Icon 3D Drop Shadow",
                                subtitle = if (bn) "আইকনের নিচে হালকা গভীরতা ও ছায়া যোগ করবে" else "Subtle elevation shadow under home icons",
                                checked = config.iconShadowEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(iconShadowEnabled = it)) }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "সিস্টেম অ্যাকসেন্ট কালার (Theme Accent)" else "System Accent Color", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OS_ACCENT_COLORS.forEachIndexed { idx, col ->
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(
                                                    width = if (config.accentColorIndex == idx) 3.dp else 1.dp,
                                                    color = if (config.accentColorIndex == idx) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                )
                                                .clickable { onUpdateConfig(config.copy(accentColorIndex = idx)) }
                                        )
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "হোম স্ক্রিনে অ্যাপের নাম দেখান" else "Show App Labels",
                                subtitle = if (bn) "বন্ধ করলে শুধু ক্লিন আইকন দেখাবে" else "Hide names below app icons",
                                checked = config.showAppLabels,
                                onCheckedChange = { onUpdateConfig(config.copy(showAppLabels = it)) }
                            )
                        }
                    }
                }

                // 3. HOME SCREEN, CLOCK CUSTOMIZER, 14+ WIDGETS & GESTURES
                SettingsPage.HOME_GESTURES -> {
                    val accRunning = remember { BharatLockAccessibilityService.isRunning(context) }
                    SubSettingsScaffold(if (bn) "হোম স্ক্রিন, ক্লক ও উইজেট" else "Home Screen, Clock & Widgets", { currentPage = SettingsPage.ROOT }) {
                        // Home Screen Widgets Studio Launcher
                        SettingsGroupCard {
                            SettingsRowItem(
                                icon = Icons.Rounded.Widgets,
                                iconBg = Saffron,
                                title = if (bn) "🧩 ১৪+ হোম স্ক্রিন উইজেট স্টুডিও" else "🧩 14+ Home Screen Widgets Studio",
                                subtitle = if (bn) "বর্তমানে ${config.homeWidgetIds.size}টি উইজেট যুক্ত • ক্যালেন্ডার, মিউজিক, ওয়েদার, ফটো, কুইক কন্ট্রোল..." else "${config.homeWidgetIds.size} widgets active • Calendar, Music, Weather, Photo, Toggles..."
                            ) {
                                onDismiss()
                                onOpenWidgetGallery()
                            }
                        }

                        // Home Screen Clock Customization Studio (6 Styles, Size, 8 Colors, Seconds, Weather, Glass Backing!)
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (bn) "🕒 হোম স্ক্রিন ক্লক কাস্টমাইজ (৬টি স্টাইল)" else "🕒 Home Screen Clock Customizer (6 Styles)",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                // Live Home Clock Preview over current HD Wallpaper
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(166.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                ) {
                                    BharatWallpaperBackdrop(
                                        wallpaperId = config.wallpaperId,
                                        weather = weather,
                                        modifier = Modifier.fillMaxSize(),
                                        rev = config.customWallpaperRev
                                    )
                                    Box(modifier = Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
                                        CustomizableHomeClockWidget(
                                            config = config,
                                            timeText = SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "hh:mm", Locale.US).format(Date()),
                                            secondsText = SimpleDateFormat("ss", Locale.US).format(Date()),
                                            dateText = SimpleDateFormat("EEE, d MMM", Locale.US).format(Date()),
                                            weather = weather,
                                            onClick = {}
                                        )
                                    }
                                }

                                val clockStyles = if (bn) {
                                    listOf("Nothing ডট", "iOS বোল্ড", "অ্যানালগ তিরঙ্গা", "বিশাল স্ট্যাক", "মিনিমাল", "ক্লাসিক সেরিফ")
                                } else {
                                    listOf("Nothing Dot", "iOS Bold", "Analog Dial", "Giant Stacked", "Minimal", "Classic Serif")
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(clockStyles.indices.toList()) { idx ->
                                        val active = config.homeClockStyle == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(homeClockStyle = idx)) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(clockStyles[idx], color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Home Clock Color Picker (8 colors)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    HOME_CLOCK_COLORS.forEachIndexed { idx, col ->
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(if (config.homeClockColorIndex == idx) 3.dp else 1.dp, if (config.homeClockColorIndex == idx) NothingRed else Color.White.copy(alpha = 0.3f), CircleShape)
                                                .clickable { onUpdateConfig(config.copy(homeClockColorIndex = idx)) }
                                        )
                                    }
                                }

                                // Clock Size Scale Slider
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "ঘড়ির সাইজ" else "Clock Scale", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${(config.homeClockSizeScale * 100).toInt()}%", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.homeClockSizeScale,
                                    onValueChange = { onUpdateConfig(config.copy(homeClockSizeScale = it)) },
                                    valueRange = 0.75f..1.35f
                                )
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ঘড়িতে লিকুইড গ্লাস ব্যাকগ্রাউন্ড" else "Liquid Glass Backing on Clock",
                                subtitle = if (bn) "বন্ধ করলে ওয়ালপেপারের ওপর ট্রান্সপারেন্ট ঘড়ি দেখাবে" else "Turn OFF for clean floating transparent clock",
                                checked = config.homeClockGlassBacking,
                                onCheckedChange = { onUpdateConfig(config.copy(homeClockGlassBacking = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ঘড়ির সাথে সেকেন্ড দেখান" else "Show Seconds on Clock",
                                subtitle = if (bn) "লাইভ সেকেন্ড (HH:MM:SS) বা অ্যানালগ সেকেন্ড কাঁটা" else "Display ticking seconds on Home clock",
                                checked = config.homeClockShowSeconds,
                                onCheckedChange = { onUpdateConfig(config.copy(homeClockShowSeconds = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ঘড়িতে লাইভ ওয়েদার ও তাপমাত্রা" else "Show Live Weather on Clock",
                                subtitle = if (bn) "শহরের নাম ও তাপমাত্রা দেখাবে" else "Show city name & live °C on clock",
                                checked = config.homeClockShowWeather,
                                onCheckedChange = { onUpdateConfig(config.copy(homeClockShowWeather = it)) }
                            )
                        }

                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "ডাবল ট্যাপে স্ক্রিন লক (Double-Tap to Lock)" else "Double-Tap to Lock Screen",
                                subtitle = if (bn) "হোম স্ক্রিন বা লক স্ক্রিনের ফাঁকা জায়গায় দুবার ট্যাপ করলে স্ক্রিন অফ/লক হবে" else "Double-tap empty space on Home or Lock Screen to sleep",
                                checked = config.doubleTapToLock,
                                onCheckedChange = { onUpdateConfig(config.copy(doubleTapToLock = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ডাবল ট্যাপে স্ক্রিন অন — লক স্ক্রিনে (Double-Tap Wake)" else "Double-Tap to Wake to Lock Screen",
                                subtitle = if (bn) "স্ক্রিন অফ অবস্থায় দুবার ট্যাপ করলে আবার BharatOS লক স্ক্রিন অন হবে" else "Double-tap sleeping screen to turn on BharatOS Lock Screen",
                                checked = config.doubleTapToWake,
                                onCheckedChange = { onUpdateConfig(config.copy(doubleTapToWake = it)) }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "ডাবল ট্যাপ স্ক্রিন লক মোড" else "Double-Tap Sleep Mode", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        1 to (if (bn) "OLED স্লিপ + ডাবল ট্যাপ অন" else "OLED Sleep + Double-Tap Wake"),
                                        0 to (if (bn) "হার্ডওয়্যার লক" else "Hardware Screen Off")
                                    ).forEach { (modeVal, label) ->
                                        val active = config.doubleTapLockMode == modeVal
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(doubleTapLockMode = modeVal)) }
                                                .padding(vertical = 9.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                                if (config.doubleTapLockMode == 0 && !accRunning) {
                                    OutlinedButton(
                                        onClick = { BharatLockAccessibilityService.openAccessibilitySettings(context) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (bn) "হার্ডওয়্যার লক পারমিশন চালু করুন (Accessibility)" else "Enable Hardware Lock Accessibility", color = Saffron, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (bn) "হোম স্ক্রিন অ্যাপ গ্রিড (কলাম)" else "Home Screen Columns", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 5, 6).forEach { cols ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (config.gridColumns == cols) Saffron else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(gridColumns = cols)) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("${cols}×4", color = if (config.gridColumns == cols) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ইমার্সিভ BharatOS স্ট্যাটাস বার" else "Immersive BharatOS Status Bar",
                                subtitle = if (bn) "উপর থেকে নিচে টানলে সরাসরি BharatOS কন্ট্রোল ও নোটিফিকেশন খুলবে" else "Hide stock bar for full BharatOS swipe-down",
                                checked = config.immersiveStatusBar,
                                onCheckedChange = { onUpdateConfig(config.copy(immersiveStatusBar = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ডাইনামিক আইল্যান্ড (শুধু গান/Zomato/Swiggy)" else "Dynamic Island (Live Media/Delivery Only)",
                                subtitle = if (bn) "ডিফল্ট বন্ধ • চালু করলে শুধু গান বা ডেলিভারি চললে দেখাবে" else "Appears only when music or delivery is active",
                                checked = config.dynamicIslandEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(dynamicIslandEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "BharatOS নিজস্ব ইন-বিল্ট অ্যাপস (ক্যামেরা/ফোন/কন্টাক্টস/গ্যালারি)" else "Use BharatOS Native Built-In Apps",
                                subtitle = if (bn) "ক্যামেরা, ফোন, কন্টাক্টস, গ্যালারি, ক্যালকুলেটর, ঘড়ি ও নোটস BharatOS-এর নিজস্ব অ্যাপে খুলবে" else "Open BharatOS Camera, Phone, Contacts, Photos, Calc, Clock & Notes",
                                checked = config.useNativeBharatApps,
                                onCheckedChange = { onUpdateConfig(config.copy(useNativeBharatApps = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "মাইনাস-ওয়ান (-1) স্ক্রিন: Bharat Hub" else "Minus-One (-1) Screen: Bharat Hub",
                                subtitle = if (bn) "হোম স্ক্রিন থেকে বামে সোয়াইপ করলে RAM ক্লিনার, স্টেপস, ক্রিকেট ও নোটস খুলবে" else "Swipe left from Home for RAM Cleaner, Steps, Cricket & Notes",
                                checked = config.bharatHubEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(bharatHubEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "অ্যাপ ড্রয়ার অটো-ক্যাটাগরি মোড (iOS স্টাইল)" else "2-Mode App Drawer: iOS Auto-Categories",
                                subtitle = if (bn) "বন্ধ করলে A–Z গ্রিড, চালু করলে Social/Games/UPI ক্যাটাগরি ফোল্ডার দেখাবে" else "OFF for A–Z grid, ON for auto-grouped categories",
                                checked = config.drawerCategoryMode,
                                onCheckedChange = { onUpdateConfig(config.copy(drawerCategoryMode = it)) }
                            )
                            SettingsDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (bn) "ফ্লোটিং গ্লাস ডক আইকন সংখ্যা" else "Floating Glass Dock Slots", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 5).forEach { cnt ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (config.dockSlotCount == cnt) Saffron else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(dockSlotCount = cnt)) }
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text("$cnt Apps", color = if (config.dockSlotCount == cnt) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "৩ আঙুলে স্ক্রিনশট ও পার্শিয়াল ক্রপ" else "3-Finger Screenshot & Partial Crop",
                                subtitle = if (bn) "৩ আঙুল নিচে টানলে ফুল SS, ৩ আঙুল ধরে রাখলে ক্রপ স্টুডিও খুলবে" else "3-finger swipe down for full SS, hold for partial crop",
                                checked = config.threeFingerScreenshot,
                                onCheckedChange = { onUpdateConfig(config.copy(threeFingerScreenshot = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "স্মার্ট ক্লিপবোর্ড প্রিভিউ কার্ড" else "Smart Clipboard Preview Card",
                                subtitle = if (bn) "টেক্সট কপি করলে শেয়ার, সার্চ, এডিট, অনুবাদ ও ফাইল পকেট কার্ড দেখাবে" else "Show Share/Search/Edit/Translate/Pocket bar on copy",
                                checked = config.clipboardPreviewEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(clipboardPreviewEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "One UI এক হাতে ব্যবহার মোড (Reachability)" else "One UI One-Handed Reachability",
                                subtitle = if (bn) "হোম স্ক্রিনের আইকন ও মেনু নিচের দিকে নামিয়ে আনবে যাতে এক আঙুলে সহজে চালানো যায়" else "Pulls home screen grid into thumb-friendly lower zone",
                                checked = config.oneHandedLayout,
                                onCheckedChange = { onUpdateConfig(config.copy(oneHandedLayout = it)) }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "👆 কর্নার সোয়াইপ ও হ্যাপটিক স্টুডিও" else "👆 Corner Swipe & Haptic Studio", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                val swipeOpts = listOf(0 to (if (bn) "নোটিফিকেশন" else "Notif"), 1 to (if (bn) "কন্ট্রোল" else "Control"), 2 to (if (bn) "সার্চ" else "Search"))
                                Text(if (bn) "বাম কোণা নিচে টানলে:" else "Top-Left Swipe Down:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    swipeOpts.forEach { (id, lbl) ->
                                        val act = config.swipeLeftDownAction == id
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(swipeLeftDownAction = id)) }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Text(if (bn) "ডান কোণা নিচে টানলে:" else "Top-Right Swipe Down:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    swipeOpts.forEach { (id, lbl) ->
                                        val act = config.swipeRightDownAction == id
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(swipeRightDownAction = id)) }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Text(if (bn) "হ্যাপটিক ভাইব্রেশন পাওয়ার:" else "Haptic Vibration Power:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(1 to (if (bn) "হালকা" else "Light"), 2 to (if (bn) "মাঝারি" else "Medium"), 3 to (if (bn) "শক্তিশালী" else "Strong")).forEach { (pwr, lbl) ->
                                        val act = config.hapticStrength == pwr
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                .background(if (act) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f))
                                                .clickable {
                                                    onUpdateConfig(config.copy(hapticStrength = pwr))
                                                    DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(pwr))
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.OpenWith, Color(0xFF8B5CF6), if (bn) "হোম স্ক্রিন সাজান ও আনইনস্টল (Drag & Drop)" else "Arrange Home Icons & Direct Uninstall", if (bn) "অ্যাপ আইকন চেপে ধরে এদিক-ওদিক সরান বা সরাসরি আনইনস্টল করুন" else "Enter jiggle edit mode to drag icons anywhere or uninstall") {
                                onDismiss()
                                onEnterHomeEditMode()
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Storefront, Saffron, if (bn) "ভারত অ্যাপ স্টোর (BharatStore) খুলুন" else "Open BharatStore (App Store)", if (bn) "BharatOS-এর নিজস্ব অ্যাপ স্টোর ও APK ম্যানেজার" else "Install & manage apps inside BharatStore") {
                                onOpenBharatStore()
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Home, IndiaGreen, if (bn) "BharatOS-কে ডিফল্ট সিস্টেম হোম করুন" else "Set BharatOS as Default Home OS", if (bn) "হোম বা ব্যাক করলেও ফোনের পুরনো লঞ্চারে যাবে না" else "Keep BharatOS locked as your primary OS") {
                                DeviceSystemHelper.openHomeLauncherSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.AutoMirrored.Rounded.ExitToApp, Saffron, if (bn) "ফোনের অরিজিনাল OS-এ যান" else "Switch to Phone's Original OS", if (bn) "সাময়িকভাবে অরিজিনাল সিস্টেম লঞ্চারে প্রবেশ করুন" else "Temporarily open stock launcher") {
                                DeviceSystemHelper.exitToOriginalOs(context)
                            }
                        }
                    }
                }

                // 4. LOCK SCREEN LIVE CUSTOMIZER STUDIO & ALWAYS-ON DISPLAY
                SettingsPage.LOCK_AOD -> {
                    var ownerDraft by remember(config.lockScreenOwnerInfo) { mutableStateOf(config.lockScreenOwnerInfo) }
                    val previewTime = remember { SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "hh:mm", Locale.US).format(Date()) }
                    val previewDate = remember { SimpleDateFormat("EEE, d MMM", Locale.US).format(Date()) }
                    val lockClockColor = LOCK_CLOCK_COLORS.getOrElse(config.lockClockColorIndex) { Color.White }

                    SubSettingsScaffold(if (bn) "লক স্ক্রিন কাস্টমাইজ স্টুডিও" else "Lock Screen Customize Studio", { currentPage = SettingsPage.ROOT }) {
                        // Interactive Live Lock Screen Mini-Preview Canvas!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
                        ) {
                            BharatWallpaperBackdrop(
                                wallpaperId = config.wallpaperId,
                                weather = weather,
                                modifier = Modifier.fillMaxSize(),
                                rev = config.customWallpaperRev
                            )
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0x18000000), Color(0x77000000)))))
                            if (config.depthEffectEnabled) {
                                DepthForegroundLayer(scene = config.depthScene, modifier = Modifier.fillMaxWidth().fillMaxHeight(0.65f).align(Alignment.BottomCenter))
                            }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$previewDate • ${weather.tempC}°C", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    RenderLockClockDisplay(
                                        style = config.lockClockStyle,
                                        timeText = previewTime,
                                        sizeSp = (config.lockClockSizeSp * 0.62f).toInt().coerceIn(36, 68),
                                        clockColor = lockClockColor
                                    )
                                    if (config.lockWidgetIds.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            config.lockWidgetIds.take(3).forEach { wId ->
                                                Box(
                                                    modifier = Modifier.liquidGlass(config, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    val lbl = when (wId) {
                                                        "weather" -> "${weather.tempC}°C"
                                                        "battery" -> "${metrics.batteryPct}%"
                                                        "calendar" -> previewDate
                                                        "ram" -> "RAM"
                                                        "focus" -> config.routineMode.label
                                                        else -> "6.4k"
                                                    }
                                                    Text(lbl, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(config.lockLeftShortcut.uppercase(), color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp, modifier = Modifier.liquidGlass(config, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp))
                                    Icon(Icons.Rounded.Fingerprint, null, tint = Saffron, modifier = Modifier.size(28.dp))
                                    Text(config.lockRightShortcut.uppercase(), color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp, modifier = Modifier.liquidGlass(config, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }

                        // Clock Font (6 Styles), Size Slider (54..108 sp), 8 Colors & Depth Effect
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(if (bn) "🕒 লক স্ক্রিন ঘড়ির স্টাইল (৬টি ফন্ট)" else "🕒 Lock Clock Font Style (6 Fonts)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(LockClockStyle.entries) { st ->
                                        val active = config.lockClockStyle == st
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
                                                .clickable { onUpdateConfig(config.copy(lockClockStyle = st)) }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Text(st.label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "লক ঘড়ির সাইজ" else "Lock Clock Size", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${config.lockClockSizeSp} sp", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.lockClockSizeSp.toFloat(),
                                    onValueChange = { onUpdateConfig(config.copy(lockClockSizeSp = it.toInt().coerceIn(54, 108))) },
                                    valueRange = 54f..108f
                                )

                                Text(if (bn) "ঘড়ির কালার (৮টি শেড)" else "Clock Color (8 Shades)", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LOCK_CLOCK_COLORS.forEachIndexed { idx, col ->
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(if (config.lockClockColorIndex == idx) 3.dp else 1.dp, if (config.lockClockColorIndex == idx) NothingRed else Color.White.copy(alpha = 0.3f), CircleShape)
                                                .clickable { onUpdateConfig(config.copy(lockClockColorIndex = idx)) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                // Lock Screen Mini-Widgets Picker (Max 3 pills under clock!)
                                Text(if (bn) "লক স্ক্রিন মিনি-উইজেট (সর্বোচ্চ ৩টি বেছে নিন)" else "Lock Screen Widgets (Pick up to 3)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                val lockWidgetOpts = listOf(
                                    "weather" to (if (bn) "ওয়েদার" else "Weather"),
                                    "battery" to (if (bn) "ব্যাটারি" else "Battery"),
                                    "calendar" to (if (bn) "তারিখ" else "Calendar"),
                                    "ram" to "RAM",
                                    "focus" to (if (bn) "ফোকাস" else "Focus"),
                                    "steps" to (if (bn) "স্টেপস" else "Steps")
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(lockWidgetOpts) { (wId, lbl) ->
                                        val selected = wId in config.lockWidgetIds
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50.dp))
                                                .background(if (selected) Color(0xFF138808) else Color.White.copy(alpha = 0.12f))
                                                .clickable {
                                                    val next = config.lockWidgetIds.toMutableList()
                                                    if (selected) next.remove(wId)
                                                    else if (next.size < 3) next.add(wId)
                                                    onUpdateConfig(config.copy(lockWidgetIds = next))
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(if (selected) "✓ $lbl" else "+ $lbl", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                // Lock Screen Left & Right Bottom Shortcuts Customizer
                                val shortcutOpts = listOf(
                                    "torch" to (if (bn) "টর্চ" else "Torch"),
                                    "camera" to (if (bn) "ক্যামেরা" else "Camera"),
                                    "phone" to (if (bn) "ফোন" else "Phone"),
                                    "calculator" to (if (bn) "ক্যালকুলেটর" else "Calc"),
                                    "store" to (if (bn) "স্টোর" else "Store"),
                                    "notes" to (if (bn) "নোটস" else "Notes"),
                                    "none" to (if (bn) "বন্ধ" else "None")
                                )
                                Text(if (bn) "বাম কর্নার শর্টকাট বাটন" else "Left Corner Shortcut", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(shortcutOpts) { (id, lbl) ->
                                        val act = config.lockLeftShortcut == id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(lockLeftShortcut = id)) }
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(if (bn) "ডান কর্নার শর্টকাট বাটন" else "Right Corner Shortcut", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(shortcutOpts) { (id, lbl) ->
                                        val act = config.lockRightShortcut == id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (act) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(lockRightShortcut = id)) }
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(if (bn) "3D ডেপ্থ ওয়ালপেপার এফেক্ট" else "3D Depth Wallpaper Effect", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text(if (bn) "ঘড়ির ওপর ফোরগ্রাউন্ড সিলুয়েট লেয়ার" else "iOS Depth silhouette over clock", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                    }
                                    Switch(checked = config.depthEffectEnabled, onCheckedChange = { onUpdateConfig(config.copy(depthEffectEnabled = it)) })
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(DepthScene.entries) { scene ->
                                        val active = config.depthScene == scene
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(depthScene = scene)) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(scene.label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Lock Screen Behavior & Privacy Toggles
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "লক স্ক্রিনে লিকুইড গ্লাস নোটিফিকেশন কার্ড" else "Liquid Glass Lock Notifications",
                                subtitle = if (bn) "নোটিফিকেশন কার্ডে ফ্রস্টেড লিকুইড গ্লাস এফেক্ট" else "Frosted Liquid Glass notification cards on Lock Screen",
                                checked = config.lockShowLiquidNotifs,
                                onCheckedChange = { onUpdateConfig(config.copy(lockShowLiquidNotifs = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "অলওয়েজ-অন ডিসপ্লে ঘড়ি (AOD)" else "Always-On Display (AOD) Clock",
                                subtitle = if (bn) "স্লিপ স্ক্রিনে হালকা ঘড়ি দেখাবে, বন্ধ করলে পিওর ব্ল্যাক OLED" else "Show dim clock when sleeping, or pure black OLED off",
                                checked = config.aodEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(aodEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "স্ক্রিন অন হলেই BharatOS লক স্ক্রিন" else "BharatOS Lock Screen on Wake",
                                subtitle = if (bn) "পাওয়ার বাটন বা ডাবল ট্যাপ করলে BharatOS ডেপ্থ লক স্ক্রিন খুলবে" else "Show BharatOS Lock Screen whenever screen turns on",
                                checked = config.lockScreenOnWake,
                                onCheckedChange = { onUpdateConfig(config.copy(lockScreenOnWake = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "রিয়েল ফিঙ্গারপ্রিন্ট ও পাসকোড লক" else "Require Fingerprint or Passcode",
                                subtitle = if (bn) "সঠিক ফিঙ্গারপ্রিন্ট বা ৪-সংখ্যার পিন ছাড়া আনলক হবে না" else "Verify enrolled fingerprint or 4-digit PIN",
                                checked = config.lockScreenRequireAuth,
                                onCheckedChange = { onUpdateConfig(config.copy(lockScreenRequireAuth = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "লক স্ক্রিনে নোটিফিকেশন মেসেজ গোপন রাখুন" else "Hide Notification Content on Lock Screen",
                                subtitle = if (bn) "আনলক না করা পর্যন্ত মেসেজের ভেতরের লেখা লুকানো থাকবে" else "Protect private messages on Lock Screen",
                                checked = config.hideLockNotificationContent,
                                onCheckedChange = { onUpdateConfig(config.copy(hideLockNotificationContent = it)) }
                            )
                        }

                        // Fingerprint Animation + Owner Signature + Live Previews
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "ইন-ডিসপ্লে ফিঙ্গারপ্রিন্ট অ্যানিমেশন" else "In-Display Fingerprint Animation", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                                var testPulse by remember { mutableStateOf(false) }
                                InDisplayFingerprintSensor(style = config.fingerprintStyle, active = testPulse) { testPulse = !testPulse }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(FingerprintStyle.entries) { fp ->
                                        val active = config.fingerprintStyle == fp
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) NothingRed else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(fingerprintStyle = fp)) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(fp.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                Text(if (bn) "লক স্ক্রিনে আপনার নাম বা মেসেজ (Owner Info)" else "Lock Screen Signature / Owner Info", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = ownerDraft,
                                        onValueChange = { if (it.length <= 40) ownerDraft = it },
                                        placeholder = { Text(if (bn) "যেমন: শুভ্র • BharatOS" else "e.g. Subha • BharatOS", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    Button(
                                        onClick = {
                                            onUpdateConfig(config.copy(lockScreenOwnerInfo = ownerDraft.trim()))
                                            Toast.makeText(context, "✓ Saved", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(if (bn) "সেভ" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onDismiss(); onPreviewLockScreen() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (bn) "🔒 লক স্ক্রিন দেখুন" else "🔒 Lock Preview", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { onDismiss(); onPreviewAodSleep() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (bn) "🌙 স্লিপ/AOD টেস্ট" else "🌙 Test Sleep/AOD", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. DISPLAY, REFRESH RATE & EYE COMFORT (100% HARDWARE-ACCURATE)
                SettingsPage.DISPLAY_EYE -> {
                    var bright by remember(brightnessFraction) { mutableFloatStateOf(brightnessFraction) }
                    SubSettingsScaffold(if (bn) "ডিসপ্লে (${metrics.currentRefreshHz}Hz) ও আই কমফোর্ট" else "Display & Refresh Rate", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "স্ক্রিন ব্রাইটনেস" else "Screen Brightness", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text("${(bright * 100).toInt()}%", color = Color(0xFFFF9F0A), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                                }
                                Slider(value = bright, onValueChange = { bright = it; onBrightnessChange(it) }, valueRange = 0.08f..1f)
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "থিম মোড (Dark / Light / AMOLED)" else "Theme Color Scheme", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        0 to (if (bn) "ডার্ক গ্লাস" else "Dark Glass"),
                                        1 to (if (bn) "লাইট" else "Light"),
                                        2 to "AMOLED Black"
                                    ).forEach { (modeIdx, lbl) ->
                                        val act = config.themeColorSchemeMode == modeIdx
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(themeColorSchemeMode = modeIdx, heritageLightMode = (modeIdx == 1))) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "ডিসপ্লে কালার প্রোফাইল" else "Display Color Profile", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0 to "Natural", 1 to "Vivid", 2 to (if (bn) "রিডিং" else "Reading")).forEach { (pIdx, lbl) ->
                                        val act = config.displayColorProfile == pIdx
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(displayColorProfile = pIdx)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "আই কমফোর্ট / নাইট শিল্ড (Eye Comfort)" else "Eye Comfort Shield (Night Shift)",
                                subtitle = if (bn) "চোখের সুরক্ষায় নীল আলো কমিয়ে উষ্ণ রঙ চালু করবে" else "Warm amber blue-light filter for eye protection",
                                checked = config.eyeComfortEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(eyeComfortEnabled = it)) }
                            )
                            if (config.eyeComfortEnabled) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Text(if (bn) "উষ্ণতার মাত্রা (Warmth): ${(config.eyeComfortIntensity * 100).toInt()}%" else "Warmth Intensity: ${(config.eyeComfortIntensity * 100).toInt()}%", color = Saffron, fontSize = 12.sp)
                                    Slider(
                                        value = config.eyeComfortIntensity,
                                        onValueChange = { onUpdateConfig(config.copy(eyeComfortIntensity = it)) },
                                        valueRange = 0.10f..0.55f
                                    )
                                }
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "স্ক্রিন রিফ্রেশ রেট (Display Modes)" else "Display Refresh Rate", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text("Active: ${metrics.currentRefreshHz}Hz", color = Color(0xFF34D399), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                                Text(
                                    text = if (metrics.maxSupportedRefreshHz >= 120) {
                                        if (bn) "হার্ডওয়্যার প্যানেল সাপোর্ট: ${metrics.supportedRefreshRates.joinToString(" / ")} Hz • ${metrics.screenResolutionText}"
                                        else "Hardware Panel Modes: ${metrics.supportedRefreshRates.joinToString(" / ")} Hz • ${metrics.screenResolutionText}"
                                    } else {
                                        if (bn) "প্যানেল সর্বোচ্চ ${metrics.maxSupportedRefreshHz}Hz সাপোর্ট করে — উচ্চতর 120Hz এই ডিসপ্লেতে আনঅ্যাভেইলেবল"
                                        else "Max Hardware Panel: ${metrics.maxSupportedRefreshHz}Hz — 120Hz unavailable on this physical panel"
                                    },
                                    color = if (metrics.maxSupportedRefreshHz >= 120) Color(0xFF34D399) else Color(0xFFFCA5A5),
                                    fontSize = 11.sp
                                )
                                val options = (listOf(0) + metrics.supportedRefreshRates).distinct()
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(options) { hz ->
                                        val act = config.preferredRefreshRateHz == hz
                                        val lbl = if (hz == 0) (if (bn) "অ্যাডাপ্টিভ" else "Adaptive") else "${hz}Hz"
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(preferredRefreshRateHz = hz, highRefreshRate120Hz = (hz == 0 || hz >= 90))) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "রিডিউসড মোশন (অ্যাক্সেসিবিলিটি)" else "Reduced Motion Mode",
                                subtitle = if (bn) "অতিরিক্ত বাউন্স ও ট্রানজিশন কমিয়ে ব্যাটারি ও চোখ সুরক্ষা করে" else "Reduces spring bounce & visual motion",
                                checked = config.reducedMotionEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(reducedMotionEnabled = it)) }
                            )
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "অ্যানিমেশন স্পিড (Animation Speed)" else "Animation Speed", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0.5f to (if (bn) "0.5x ফাস্ট" else "0.5x Fast"), 1.0f to (if (bn) "1.0x ব্যালান্স" else "1.0x Balanced"), 1.5f to (if (bn) "1.5x স্মুথ" else "1.5x Relaxed")).forEach { (spd, lbl) ->
                                        val active = kotlin.math.abs(config.animationSpeedScale - spd) < 0.1f
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(animationSpeedScale = spd)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "ফন্ট সাইজ স্কেল" else "UI Font Size Scale", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text("${(config.fontSizeScale * 100).toInt()}%", color = Saffron, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                }
                                Slider(
                                    value = config.fontSizeScale,
                                    onValueChange = { onUpdateConfig(config.copy(fontSizeScale = it)) },
                                    valueRange = 0.85f..1.25f
                                )
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "অটো স্ক্রিন স্লিপ টাইমআউট" else "Auto Screen Sleep Timeout", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                val timeouts = listOf(15 to "15s", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m", 0 to (if (bn) "কখনোই না" else "Never"))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(timeouts) { (sec, lbl) ->
                                        val active = config.screenTimeoutSeconds == sec
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(screenTimeoutSeconds = sec)) }
                                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.Wallpaper, Saffron, if (bn) "ওয়ালপেপার স্টোর খুলুন (২৮৮+)" else "Open 288+ Wallpaper Store", WallpaperEngine.displayName(config.wallpaperId, bn)) {
                                onOpenWallpaperGallery()
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.DisplaySettings, Color(0xFF0A84FF), if (bn) "সিস্টেম ফন্ট ও ডিসপ্লে স্কেল" else "System Font & Display Size", if (bn) "ফোনের হার্ডওয়্যার ডিসপ্লে সেটিংস" else "Hardware display options") {
                                DeviceSystemHelper.openDisplaySettings(context)
                            }
                        }
                    }
                }

                // 6. SOUND, VIBRATION & DND
                SettingsPage.SOUND_VIBRATION -> {
                    var mediaVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_MUSIC)) }
                    var ringVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_RING)) }
                    var notifVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_NOTIFICATION)) }
                    var alarmVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_ALARM)) }
                    var ringerMode by remember { mutableIntStateOf(DeviceSystemHelper.getRingerMode(context)) }

                    SubSettingsScaffold(if (bn) "সাউন্ড, ভাইব্রেশন ও DND" else "Sound, Vibration & DND", { currentPage = SettingsPage.ROOT }) {
                        // 1-Tap Sound Profile Switcher
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "সাউন্ড মোড" else "Sound Profile", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        Triple(AudioManager.RINGER_MODE_NORMAL, Icons.AutoMirrored.Rounded.VolumeUp, if (bn) "রিং" else "Ring"),
                                        Triple(AudioManager.RINGER_MODE_VIBRATE, Icons.Rounded.Vibration, if (bn) "ভাইব্রেট" else "Vibrate"),
                                        Triple(AudioManager.RINGER_MODE_SILENT, Icons.Rounded.VolumeOff, if (bn) "সাইলেন্ট" else "Silent")
                                    ).forEach { (mode, ic, lbl) ->
                                        val active = ringerMode == mode
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable {
                                                    DeviceSystemHelper.setRingerModeDirect(context, mode)
                                                    ringerMode = DeviceSystemHelper.getRingerMode(context)
                                                }
                                                .padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(ic, null, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Multi-Stream Volume Sliders
                        SettingsGroupCard {
                            VolumeSliderBlock(if (bn) "মিডিয়া ও গান ভলিউম" else "Media & Music", mediaVol, Color(0xFF30D158)) {
                                mediaVol = it; onVolumeChange(it)
                            }
                            SettingsDivider()
                            VolumeSliderBlock(if (bn) "কল রিংটোন ভলিউম" else "Ringtone Volume", ringVol, Color(0xFF0A84FF)) {
                                ringVol = it; DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_RING, it)
                            }
                            SettingsDivider()
                            VolumeSliderBlock(if (bn) "নোটিফিকেশন ভলিউম" else "Notification Volume", notifVol, Saffron) {
                                notifVol = it; DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_NOTIFICATION, it)
                            }
                            SettingsDivider()
                            VolumeSliderBlock(if (bn) "অ্যালার্ম ভলিউম" else "Alarm Volume", alarmVol, Color(0xFFFF375F)) {
                                alarmVol = it; DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_ALARM, it)
                            }
                        }

                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "কাস্টম গ্লাস ভলিউম প্যানেল (iOS × ColorOS)" else "Custom Glassmorphic Volume Panel",
                                subtitle = if (bn) "ভলিউম বাটন চাপলে স্বচ্ছ কাঁচের স্লাইডার ও Per-App মিক্সার দেখাবে" else "Translucent glass slider + 3-dot Per-App volume mixer",
                                checked = config.customVolumePanelEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(customVolumePanelEnabled = it)) }
                            )
                            if (config.customVolumePanelEnabled) {
                                SettingsDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (bn) "ভলিউম প্যানেলের দিক" else "Volume Panel Side", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0 to (if (bn) "ডান দিক" else "Right"), 1 to (if (bn) "বাম দিক" else "Left")).forEach { (side, lbl) ->
                                            val active = config.volumePanelSide == side
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (active) Saffron else Color.White.copy(alpha = 0.12f))
                                                    .clickable { onUpdateConfig(config.copy(volumePanelSide = side)) }
                                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "অর্গানিক সিস্টেম UI সাউন্ড ইফেক্ট" else "Organic System UI Sound Effects",
                                subtitle = if (bn) "স্ক্রিন লক/আনলক, চার্জার, ফোল্ডার ও টগলে সফট অর্গানিক সাউন্ড" else "Soft organic tones on lock/unlock, charger, folders & toggles",
                                checked = config.uiSoundEffectsEnabled,
                                onCheckedChange = {
                                    onUpdateConfig(config.copy(uiSoundEffectsEnabled = it))
                                    if (it) BharatSoundEngine.playUnlockChime(true)
                                }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "টাচ হ্যাপটিক ভাইব্রেশন" else "System Touch Haptics",
                                subtitle = if (bn) "জেসচার ও বাটনে মৃদু ভাইব্রেশন ফিডব্যাক" else "Tactile vibration feedback on gestures & controls",
                                checked = config.hapticFeedbackEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(hapticFeedbackEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.DoNotDisturbOn, Color(0xFF8B5CF6), if (bn) "ডু নট ডিস্টার্ব (DND) পারমিশন" else "Do Not Disturb Access", if (bn) "সরাসরি সাইলেন্ট মোড নিয়ন্ত্রণের অনুমতি" else "Allow BharatOS direct silent/DND control") {
                                DeviceSystemHelper.openDndPolicySettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.LibraryMusic, Color(0xFFFF375F), if (bn) "রিংটোন ও নোটিফিকেশন টোন" else "Phone Ringtone & Sounds", if (bn) "সিম রিংটোন ও অ্যালার্ম টোন নির্বাচন করুন" else "Change call ringtone & notification sound") {
                                DeviceSystemHelper.openSoundSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.SpeakerGroup, Color(0xFF0A84FF), if (bn) "অডিও আউটপুট সুইচার" else "Audio Output Selector", if (bn) "স্পিকার বা ব্লুটুথ অডিও বেছে নিন" else "Route media to speaker / Bluetooth") {
                                DeviceSystemHelper.openVolumePanel(context)
                            }
                        }

                        // Real Hardware DSP Equalizer & Bass Boost Card
                        BharatAudioEqualizerCard(bn = bn)
                    }
                }

                // 7. NOTIFICATIONS & CONTROL CENTER
                SettingsPage.NOTIFICATIONS_CC -> {
                    val listenerEnabled = remember { LiveMediaAndNotifBus.isListenerEnabled(context) }
                    SubSettingsScaffold(if (bn) "নোটিফিকেশন ও কন্ট্রোল সেন্টার" else "Notifications & Control Center", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            SettingsRowItem(
                                icon = Icons.Rounded.NotificationsActive,
                                iconBg = if (listenerEnabled) Color(0xFF30D158) else Saffron,
                                title = if (bn) "লাইভ নোটিফিকেশন ও মিউজিক অ্যাক্সেস" else "Live Notifications & Media Access",
                                subtitle = if (listenerEnabled) (if (bn) "সক্রিয় আছে ✓ (নোটিফিকেশন সেন্টার ও গান যুক্ত)" else "Active ✓") else (if (bn) "ট্যাপ করে BharatOS-কে Allow দিন" else "Tap to grant Notification Listener access")
                            ) {
                                LiveMediaAndNotifBus.openListenerSettings(context)
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "লক স্ক্রিনে মেসেজ প্রাইভেসি" else "Hide Lock Screen Message Content",
                                subtitle = if (bn) "লক অবস্থায় নোটিফিকেশনের গোপন লেখা লুকিয়ে রাখবে" else "Mask message text until fingerprint unlock",
                                checked = config.hideLockNotificationContent,
                                onCheckedChange = { onUpdateConfig(config.copy(hideLockNotificationContent = it)) }
                            )
                        }

                        // Status Bar Micro-Details Customizer
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "স্ট্যাটাস বার আইকন কাস্টমাইজেশন" else "Status Bar Micro-Details", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(if (bn) "ব্যাটারি আইকন স্টাইল:" else "Battery Icon Style:", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0 to (if (bn) "হরাইজন্টাল" else "Horiz"), 1 to (if (bn) "ভার্টিক্যাল" else "Vert"), 2 to (if (bn) "সার্কেল" else "Ring"), 3 to "%").forEach { (st, lbl) ->
                                        val active = config.statusBatteryStyle == st
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(statusBatteryStyle = st)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "রিয়েল-টাইম ইন্টারনেট স্পিড মিটার (KB/s, MB/s)" else "Real-Time Internet Speed Meter",
                                subtitle = if (bn) "স্ট্যাটাস বারে লাইভ ডাউনলোড/আপলোড স্পিড দেখাবে" else "Show live network throughput in status bar",
                                checked = config.statusShowNetSpeed,
                                onCheckedChange = { onUpdateConfig(config.copy(statusShowNetSpeed = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "স্ট্যাটাস বার ঘড়িতে সেকেন্ড দেখান" else "Show Seconds in Status Clock",
                                subtitle = if (bn) "ঘড়ির পাশে রিয়েল-টাইম সেকেন্ড দেখাবে (HH:mm:ss)" else "Display live seconds beside clock",
                                checked = config.statusClockSeconds,
                                onCheckedChange = { onUpdateConfig(config.copy(statusClockSeconds = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "VoLTE ব্যাজ দেখান" else "Show VoLTE Icon",
                                subtitle = if (bn) "অপ্রয়োজনীয় মনে হলে বন্ধ করে হাইড করুন" else "Toggle off to hide VoLTE icon",
                                checked = config.statusShowVolte,
                                onCheckedChange = { onUpdateConfig(config.copy(statusShowVolte = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "অ্যালার্ম ও 5G নেটওয়ার্ক আইকন দেখান" else "Show Alarm & 5G Icons",
                                subtitle = if (bn) "স্ট্যাটাস বার পরিষ্কার রাখতে হাইড করতে পারেন" else "Toggle off for ultra-clean minimal bar",
                                checked = config.statusShowAlarm && config.statusShowNetwork,
                                onCheckedChange = { onUpdateConfig(config.copy(statusShowAlarm = it, statusShowNetwork = it)) }
                            )
                        }

                        // Smart Edge Lighting & Notification Badges
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "স্মার্ট নোটিফিকেশন এজ লাইটিং (Edge Lighting)" else "Smart Notification Edge Lighting",
                                subtitle = if (bn) "নতুন নোটিফিকেশন এলে স্ক্রিনের চারপাশে নিয়ন বর্ডার জ্বলে উঠবে" else "Animated glowing neon border around screen on new alerts",
                                checked = config.edgeLightingEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(edgeLightingEnabled = it)) }
                            )
                            if (config.edgeLightingEnabled) {
                                SettingsDivider()
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val palNames = listOf("🇮🇳 Tiranga", "💙 iOS Blue", "🔴 Nothing", "🌌 Aurora", "💚 Emerald")
                                        items(palNames.indices.toList()) { idx ->
                                            val active = config.edgeLightingColorIdx == idx
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                    .clickable { onUpdateConfig(config.copy(edgeLightingColorIdx = idx)) }
                                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                Text(palNames[idx], color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { onDismiss(); onPreviewEdgeLighting() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (bn) "✨ এজ লাইটিং প্রিভিউ দেখুন" else "✨ Preview Edge Lighting", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (bn) "স্ট্যাটাস বার ঘড়ির অবস্থান (Clock Position)" else "Status Bar Clock Position", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0 to (if (bn) "বামে" else "Left"), 1 to (if (bn) "মাঝে" else "Center"), 2 to (if (bn) "ডানে" else "Right")).forEach { (pos, lbl) ->
                                        val act = config.statusClockPosition == pos
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                                .background(if (act) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(statusClockPosition = pos)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (bn) "অ্যাপ আইকন নোটিফিকেশন ব্যাজ" else "App Icon Notification Badges", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0 to (if (bn) "নম্বর (1,2,9+)" else "Unread Count"), 1 to (if (bn) "অ্যাডাপ্টিভ ডট" else "Adaptive Dot"), 2 to (if (bn) "বন্ধ" else "Off")).forEach { (st, lbl) ->
                                        val active = config.notifBadgeStyle == st
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(notifBadgeStyle = st)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        // Advanced Control Center Customizer Studio
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(if (bn) "অ্যাডভান্সড কন্ট্রোল সেন্টার স্টুডিও" else "Advanced Control Center Studio", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0 to (if (bn) "গোল (Circle)" else "Circle"), 1 to (if (bn) "চারকোনা" else "Square"), 2 to (if (bn) "পিল (Pill)" else "Pill")).forEach { (sh, lbl) ->
                                        val active = config.ccButtonShape == sh
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(ccButtonShape = sh)) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf("Frost", "Navy", "Tiranga", "Emerald", "Crystal").forEachIndexed { idx, label ->
                                        val active = config.ccCardColorIdx == idx
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(ccCardColorIdx = idx)) }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text(label, color = if (active) Color.Black else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (bn) "কন্ট্রোল সেন্টার ব্লার" else "Backdrop Blur", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                    Text("${config.ccBlurDp} dp", color = Saffron, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Slider(
                                    value = config.ccBlurDp.toFloat(),
                                    onValueChange = { onUpdateConfig(config.copy(ccBlurDp = it.toInt().coerceIn(0, 28))) },
                                    valueRange = 0f..28f
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "HyperOS স্মার্ট হোম কন্ট্রোল" else "HyperOS Smart Home Card", color = Color.White, fontSize = 13.sp)
                                    Switch(checked = config.ccShowSmartHome, onCheckedChange = { onUpdateConfig(config.copy(ccShowSmartHome = it)) })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "মিডিয়া প্লেয়ার কার্ড" else "Now Playing Media Card", color = Color.White, fontSize = 13.sp)
                                    Switch(checked = config.ccShowMedia, onCheckedChange = { onUpdateConfig(config.copy(ccShowMedia = it)) })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "ব্রাইটনেস ও ভলিউম স্লাইডার" else "Brightness & Volume Sliders", color = Color.White, fontSize = 13.sp)
                                    Switch(checked = config.ccShowSliders, onCheckedChange = { onUpdateConfig(config.copy(ccShowSliders = it)) })
                                }
                                Text(if (bn) "শর্টকাট বোতাম (${config.ccShortcutIds.size}/${ControlShortcut.entries.size}):" else "Shortcut Toggles (${config.ccShortcutIds.size}/${ControlShortcut.entries.size}):", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                ControlShortcut.entries.chunked(3).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        row.forEach { sc ->
                                            val enabled = sc.id in config.ccShortcutIds
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (enabled) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.1f))
                                                    .clickable {
                                                        val next = if (enabled) {
                                                            if (config.ccShortcutIds.size > 1) config.ccShortcutIds - sc.id else config.ccShortcutIds
                                                        } else config.ccShortcutIds + sc.id
                                                        onUpdateConfig(config.copy(ccShortcutIds = next))
                                                    }
                                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (if (enabled) "✓ " else "+ ") + (if (bn) sc.labelBn else sc.labelEn),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. SECURITY, PRIVACY & APP LOCK
                SettingsPage.SECURITY_PRIVACY -> {
                    SecurityAndMediaPage(
                        bn = bn,
                        config = config,
                        allApps = allApps,
                        onUpdateConfig = onUpdateConfig,
                        onOpenHiddenSpace = {
                            onDismiss()
                            onOpenHiddenSpace()
                        },
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                }

                // 9. BATTERY, CHARGING, JUNK CLEANER & SYSTEM BRIDGE HUB
                SettingsPage.DEVICE_CARE -> {
                    var optimized by remember { mutableStateOf(false) }
                    var freedKb by remember { mutableLongStateOf(0L) }
                    var bridgeRev by remember { mutableIntStateOf(0) }
                    val bridgeStatus = remember(bridgeRev) { BharatSystemBridge.readStatus(context) }
                    SubSettingsScaffold(if (bn) "ব্যাটারি, অপ্টিমাইজার ও সিস্টেম ব্রিজ" else "Battery, Optimizer & System Bridge", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${metrics.batteryPct}% • ${if (bn) metrics.batteryHealthBn else metrics.batteryHealthEn}", color = Color(0xFF30D158), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (optimized) (if (bn) "${freedKb} KB জাঙ্ক ক্যাশ ক্লিন হয়েছে" else "Freed ${freedKb} KB App Temp Cache")
                                            else "${metrics.batteryPlugType} • ${if (metrics.batteryVoltageMv > 0) "${metrics.batteryVoltageMv}mV" else "Voltage Unavailable"} • ${if (metrics.batteryCycleCount >= 0) "${metrics.batteryCycleCount} Cycles" else "Cycles: Unavailable"}",
                                            color = Color.White.copy(alpha = 0.68f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            freedKb = BharatSystemBridge.cleanJunkCacheKb(context)
                                            optimized = true
                                            DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
                                            Toast.makeText(context, if (bn) "✓ ${freedKb} KB জাঙ্ক ও RAM বুস্ট সম্পন্ন!" else "✓ Freed ${freedKb} KB Junk & RAM Boosted!", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(if (bn) "ক্লিন ও বুস্ট" else "Clean & Boost", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                DeviceCareBar(if (bn) "ব্যাটারি (${String.format("%.1f°C", metrics.batteryTempC)}${if (metrics.isCharging) " • চার্জ হচ্ছে ⚡" else ""})" else "Battery (${String.format("%.1f°C", metrics.batteryTempC)})", "${metrics.batteryPct}%", metrics.batteryPct / 100f, Color(0xFF30D158))
                                DeviceCareBar("RAM (Memory)", String.format("%.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb), (metrics.ramUsedGb / metrics.ramTotalGb).coerceIn(0.1f, 1f), Color(0xFF0A84FF))
                                DeviceCareBar(if (bn) "ইন্টারনাল স্টোরেজ" else "Internal Storage", String.format("%.1f / %.0f GB", metrics.storageUsedGb, metrics.storageTotalGb), (metrics.storageUsedGb / metrics.storageTotalGb).coerceIn(0.05f, 1f), Saffron)
                            }
                        }

                        // Direct Control Center System Permissions & Shizuku/ADB Bridge Hub
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (bn) "🛡️ ডিরেক্ট টগল পারমিশন ব্রিজ (Control Center)" else "🛡️ Direct Toggle Bridge & Permissions",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (bn) "রিফ্রেশ" else "Refresh",
                                        color = Saffron,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { bridgeRev++ }
                                    )
                                }
                                Text(
                                    if (bn) "ফোনের অরিজিনাল সেটিংস না খুলে কন্ট্রোল সেন্টার থেকে সরাসরি ব্রাইটনেস, রোটেশন, স্ক্রিন লক ও টগল চালাতে নিচের পারমিশনগুলো চালু রাখুন:" else "Enable these native bridges for direct in-place Brightness, Rotation, Hardware Lock & Toggles:",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp
                                )
                                listOf(
                                    Triple(if (bn) "Accessibility Service (হার্ডওয়্যার লক)" else "Accessibility Service (Screen Lock)", bridgeStatus.accessibilityActive) { BharatLockAccessibilityService.openAccessibilitySettings(context) },
                                    Triple(if (bn) "Write Settings (অটো-ব্রাইটনেস ও রোটেশন)" else "Write Settings (Auto-Bright & Rotate)", bridgeStatus.writeSettingsGranted) { BharatSystemBridge.openWriteSettings(context) },
                                    Triple(if (bn) "Device Admin (ইনস্ট্যান্ট লক ব্যাকআপ)" else "Device Admin (Instant Lock Fallback)", bridgeStatus.deviceAdminActive) { BharatDeviceAdminReceiver.requestEnable(context) },
                                    Triple(if (bn) "Notification Listener (মিডিয়া ও ডেলিভারি)" else "Notification Listener (Media & Alerts)", bridgeStatus.notifListenerActive) { LiveMediaAndNotifBus.openListenerSettings(context) },
                                    Triple(if (bn) "Shizuku / ADB Bridge (Wi-Fi/Data/BT ডিরেক্ট)" else "Shizuku / ADB Bridge (Direct Wi-Fi/Data)", bridgeStatus.shizukuInstalled) { BharatSystemBridge.openShizukuApp(context) }
                                ).forEach { (label, active, onAction) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .clickable {
                                                onAction()
                                                bridgeRev++
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (active) Color(0x3330D158) else Color(0x33FF9933))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                if (active) (if (bn) "চালু ✓" else "Active ✓") else (if (bn) "চালু করুন" else "Enable"),
                                                color = if (active) Color(0xFF34D399) else Saffron,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Super-Fast Charging Animation Card
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(if (bn) "টার্বো চার্জিং অ্যানিমেশন" else "Turbo Charging Animation", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text(if (bn) "চার্জার লাগালেই অটো-অ্যানিমেশন দেখাবে" else "Play animation on charger plug-in", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                    }
                                    Switch(checked = config.showChargingAnimOnPlug, onCheckedChange = { onUpdateConfig(config.copy(showChargingAnimOnPlug = it)) })
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ChargingStyle.entries) { cs ->
                                        val active = config.chargingStyle == cs
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) IndiaGreen else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(chargingStyle = cs)) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(cs.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onDismiss(); onPreviewCharging() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (bn) "⚡ চার্জিং অ্যানিমেশন প্রিভিউ (Liquid Wave)" else "⚡ Preview Charging Animation (Liquid Wave)", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "৮০% স্মার্ট চার্জিং অ্যালার্ট" else "80% Smart Battery Health Alert",
                                subtitle = if (bn) "৮০% চার্জ পূর্ণ হলে মৃদু সাউন্ড ও নোটিফিকেশন দেবে" else "Gentle chime & alert at 80% to preserve battery health",
                                checked = config.smartChargeAlert80,
                                onCheckedChange = { onUpdateConfig(config.copy(smartChargeAlert80 = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "১০০% ফুল চার্জ অ্যালার্ট" else "100% Full Charge Alert",
                                subtitle = if (bn) "ব্যাটারি ১০০% হলেই চার্জার খোলার রিমাইন্ডার দেবে" else "Notify with chime as soon as battery reaches 100%",
                                checked = config.smartChargeAlert100,
                                onCheckedChange = { onUpdateConfig(config.copy(smartChargeAlert100 = it)) }
                            )
                        }

                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.EnergySavingsLeaf, Color(0xFF22C55E), if (bn) "ব্যাটারি সেভার মোড" else "Battery Saver Mode", if (bn) "ব্যাটারি ব্যাকআপ বাড়াতে পাওয়ার সেভার" else "Extend battery life") {
                                DeviceSystemHelper.openBatterySaverSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.BatteryStd, Color(0xFF30D158), if (bn) "বিস্তারিত ব্যাটারি রিপোর্ট" else "Detailed Battery Usage", if (bn) "কোন অ্যাপ কত ব্যাটারি খরচ করছে" else "Per-app battery stats") {
                                DeviceSystemHelper.openBatterySettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Folder, Saffron, if (bn) "স্টোরেজ ও ফাইল ম্যানেজার" else "Storage Manager", if (bn) "ফ্রি স্পেস ও বড় ফাইল পরিচালনা করুন" else "Manage storage space") {
                                DeviceSystemHelper.openStorageSettings(context)
                            }
                        }
                    }
                }

                // 10. IN-OS APPS MANAGER
                SettingsPage.APPS_MANAGER -> {
                    var appQuery by remember { mutableStateOf("") }
                    val shownApps = remember(allApps, appQuery) {
                        val q = appQuery.trim().lowercase()
                        if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
                    }
                    SubSettingsScaffold(if (bn) "অ্যাপ ম্যানেজার (${allApps.size})" else "Apps Manager (${allApps.size})", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.Home, IndiaGreen, if (bn) "ডিফল্ট হোম OS সেটিংস" else "Default Home OS App", if (bn) "BharatOS ডিফল্ট হিসেবে সেট করুন" else "Keep BharatOS as default Home") {
                                DeviceSystemHelper.openHomeLauncherSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.AppSettingsAlt, Color(0xFF5E5CE6), if (bn) "সিস্টেম পারমিশন ও ডিফল্ট অ্যাপস" else "System App Permissions & Defaults", if (bn) "ব্রাউজার, ফোন ও পারমিশন কন্ট্রোল" else "Manage default browser, phone & permissions") {
                                DeviceSystemHelper.openAppsSettings(context)
                            }
                        }

                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            placeholder = { Text(if (bn) "ইনস্টল করা অ্যাপ খুঁজুন..." else "Search installed apps...", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = SettingsCard,
                                unfocusedContainerColor = SettingsCard
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        SettingsGroupCard {
                            shownApps.take(60).forEachIndexed { idx, app ->
                                if (idx > 0) SettingsDivider()
                                val isLocked = app.packageName in config.lockedPackages
                                val isHidden = app.packageName in config.hiddenPackages
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { AppRepository.openAppInfo(context, app.packageName) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(app.packageName, color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = {
                                        val next = if (isLocked) config.lockedPackages - app.packageName else config.lockedPackages + app.packageName
                                        onUpdateConfig(config.copy(lockedPackages = next))
                                    }) {
                                        Icon(
                                            if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = "Lock",
                                            tint = if (isLocked) Saffron else Color.White.copy(alpha = 0.4f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        val next = if (isHidden) config.hiddenPackages - app.packageName else config.hiddenPackages + app.packageName
                                        onUpdateConfig(config.copy(hiddenPackages = next))
                                    }) {
                                        Icon(
                                            if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Hide",
                                            tint = if (isHidden) Color(0xFFA855F7) else Color.White.copy(alpha = 0.4f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (app.packageName != "com.android.settings") {
                                        IconButton(onClick = { AppRepository.requestUninstall(context, app.packageName) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Uninstall", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 11. MODES, ROUTINES & FOCUS
                SettingsPage.MODES_WELLBEING -> {
                    var noteDraft by remember(config.quickNote) { mutableStateOf(config.quickNote) }
                    SubSettingsScaffold(if (bn) "মোডস, ফোকাস ও ওয়েলবিয়িং" else "Modes, Routines & Focus", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "One UI মোডস ও ফোকাস প্রোফাইল" else "One UI Modes & Routines", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    RoutineMode.entries.forEach { mode ->
                                        val active = config.routineMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable {
                                                    onUpdateConfig(
                                                        config.copy(
                                                            routineMode = mode,
                                                            eyeComfortEnabled = if (mode == RoutineMode.SLEEP) true else config.eyeComfortEnabled
                                                        )
                                                    )
                                                }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(mode.label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    text = if (bn) "টিপ: Sleep মোড চালু করলে অটোমেটিক আই কমফোর্ট ওয়ার্ম শিল্ড অন হবে।" else "Tip: Sleep mode automatically activates Eye Comfort warm filter.",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // OnePlus OxygenOS Zen Mode Launcher Card
                        SettingsGroupCard {
                            SettingsRowItem(
                                icon = Icons.Rounded.Spa,
                                iconBg = Color(0xFF10B981),
                                title = if (bn) "🧘 OnePlus OxygenOS জেন মোড (Zen Mode)" else "🧘 OnePlus OxygenOS Zen Mode",
                                subtitle = if (bn) "৫–৪৫ মিনিট সম্পূর্ণ মনোযোগ ও নোটিফিকেশন-মুক্ত ফোকাস সেশন" else "5–45 min deep mindfulness focus session with breathing pulse"
                            ) {
                                onOpenZenMode()
                            }
                        }

                        // SMART ROUTINES AUTOMATION STUDIO (Time, Game Launch & Low Battery Rules!)
                        SettingsGroupCard {
                            var showAddRoutine by remember { mutableStateOf(false) }
                            var newHour by remember { mutableIntStateOf(22) }
                            var newEye by remember { mutableStateOf(true) }
                            var newMute by remember { mutableStateOf(true) }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (bn) "⚡ স্মার্ট অটোমেশন (Smart Routines)" else "⚡ Smart Routines Automation", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Saffron)
                                            .clickable { showAddRoutine = !showAddRoutine }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(if (showAddRoutine) "✕" else (if (bn) "+ নতুন নিয়ম" else "+ Add Rule"), color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Text(
                                    if (bn) "যেমন: রাত ১১টা হলে ডার্ক/আই-কমফোর্ট ও মিউট অন হবে, অথবা গেম খুললেই ব্রাইটনেস ফুল ও DND অন হবে:"
                                    else "Auto-run actions by time, game launch, or battery level:",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp
                                )

                                if (showAddRoutine) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(if (bn) "সময় বেছে নিন: ${String.format("%02d:00", newHour)}" else "Trigger Time: ${String.format("%02d:00", newHour)}", color = Saffron, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf(7, 14, 21, 22, 23).forEach { hr ->
                                                val sel = newHour == hr
                                                Box(
                                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                        .background(if (sel) Saffron else Color.White.copy(alpha = 0.1f))
                                                        .clickable { newHour = hr }.padding(vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) { Text("${hr}:00", color = if (sel) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                    .background(if (newEye) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.1f))
                                                    .clickable { newEye = !newEye }.padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) { Text(if (bn) "🌙 আই কমফোর্ট" else "🌙 Eye Comfort", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                            Box(
                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                                    .background(if (newMute) Color(0xFFEF4444) else Color.White.copy(alpha = 0.1f))
                                                    .clickable { newMute = !newMute }.padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) { Text(if (bn) "🔇 সাইলেন্ট/DND" else "🔇 Mute/DND", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                        }
                                        Button(
                                            onClick = {
                                                val hrStr = String.format("%02d:00", newHour)
                                                val rule = SmartRoutineRule(
                                                    id = "custom_${System.currentTimeMillis()}",
                                                    nameBn = "$hrStr অটো রুটিন (${if (newEye) "নাইট " else ""}${if (newMute) "+ মিউট" else ""})".trim(),
                                                    nameEn = "$hrStr Auto Routine (${if (newEye) "Night " else ""}${if (newMute) "+ Mute" else ""})".trim(),
                                                    enabled = true,
                                                    triggerType = "time",
                                                    triggerHour = newHour,
                                                    enableEyeComfort = newEye,
                                                    enableMute = newMute
                                                )
                                                onUpdateConfig(config.copy(smartRoutines = config.smartRoutines + rule))
                                                showAddRoutine = false
                                                Toast.makeText(context, if (bn) "✓ নতুন স্মার্ট রুটিন যুক্ত হয়েছে" else "✓ Smart Routine Added", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = IndiaGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (bn) "অটোমেশন সেভ করুন" else "Save Automation Rule", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                config.smartRoutines.forEach { rule ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (bn) rule.nameBn else rule.nameEn, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            val tag = when (rule.triggerType) {
                                                "time" -> if (bn) "⏰ প্রতিদিন ${String.format("%02d:00", rule.triggerHour)}" else "⏰ Daily at ${String.format("%02d:00", rule.triggerHour)}"
                                                "game" -> if (bn) "🎮 গেম চালু হলেই" else "🎮 On Game Launch"
                                                else -> if (bn) "🔋 ব্যাটারি <= ${rule.triggerBatteryPct}%" else "🔋 Battery <= ${rule.triggerBatteryPct}%"
                                            }
                                            Text(tag, color = Color(0xFF34D399), fontSize = 10.sp)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (rule.id.startsWith("custom_")) {
                                                IconButton(
                                                    onClick = { onUpdateConfig(config.copy(smartRoutines = config.smartRoutines.filterNot { it.id == rule.id })) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Switch(
                                                checked = rule.enabled,
                                                onCheckedChange = { en ->
                                                    val updated = config.smartRoutines.map { if (it.id == rule.id) it.copy(enabled = en) else it }
                                                    onUpdateConfig(config.copy(smartRoutines = updated))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "হোম উইজেট কুইক নোট" else "Home Smart Widget Note", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = noteDraft,
                                    onValueChange = { noteDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Button(
                                    onClick = {
                                        onUpdateConfig(config.copy(quickNote = noteDraft))
                                        Toast.makeText(context, "✓ Saved", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (bn) "নোট সেভ করুন" else "Save Quick Note", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Privacy Dot & Grayscale Focus Mode
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "প্রাইভেসি ইন্ডিকেটর ডট (ক্যামেরা/মাইক)" else "Live Privacy Indicator Dot (Cam/Mic)",
                                subtitle = if (bn) "কোনো অ্যাপ ক্যামেরা (সবুজ) বা মাইক (কমলা) চালু করলে স্ট্যাটাস বারে ডট জ্বলবে" else "Green dot for Camera, Orange dot for Mic in Status Bar",
                                checked = config.privacyDotEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(privacyDotEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ফোকাস মোড: গ্রে-স্কেল ডিসপ্লে (সাদা-কালো)" else "Focus Mode: Grayscale Screen",
                                subtitle = if (bn) "মনোযোগ বাড়াতে পুরো BharatOS স্ক্রিন সাদা-কালো করবে" else "Monochrome focus filter across entire BharatOS UI",
                                checked = config.grayscaleFocusEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(grayscaleFocusEnabled = it)) }
                            )
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "ভারত গেম মোড অটো-বুস্ট (FPS HUD)" else "Bharat Game Mode Auto-Boost (FPS HUD)",
                                subtitle = if (bn) "গেম খুললেই অটো নোটিফিকেশন মিউট, RAM ক্লিন ও লাইভ FPS মিটার চালু হবে" else "Auto-mute alerts, RAM boost & live FPS HUD on game launch",
                                checked = config.gameModeAutoEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(gameModeAutoEnabled = it)) }
                            )
                        }

                        // Daily App Timers (Digital Wellbeing)
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "অ্যাপ টাইমার (Digital Wellbeing)" else "Daily App Timers (Digital Wellbeing)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (bn) "নির্দিষ্ট সময় পার হলে অ্যাপটি সাদা-কালো ও লক হয়ে যাবে (ট্যাপে সাইকেল: বন্ধ → ১৫মি → ৩০মি → ৬০মি):"
                                    else "App turns grayscale & locks after daily limit (Tap to cycle: Off → 15m → 30m → 60m):",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp
                                )
                                allApps.take(10).forEach { app ->
                                    val curLimit = config.appTimersMinutes[app.packageName] ?: 0
                                    val used = DailyUsageTracker.getUsedMinutes(context, app.packageName)
                                    val inGame = app.packageName in config.gameModePackages || isKnownGamePackage(app.packageName, config)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (bn) "আজ ব্যবহৃত: ${used}মি." else "Used today: ${used}m", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (inGame) Color(0xFFFF9933).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                                                    .clickable {
                                                        val nextGames = if (app.packageName in config.gameModePackages) config.gameModePackages - app.packageName else config.gameModePackages + app.packageName
                                                        onUpdateConfig(config.copy(gameModePackages = nextGames))
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                            ) {
                                                Text(if (inGame) "🎮 Game" else "+Game", color = if (inGame) Color(0xFFFFB266) else Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (curLimit > 0) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.12f))
                                                    .clickable {
                                                        val nextMin = when (curLimit) {
                                                            0 -> 15
                                                            15 -> 30
                                                            30 -> 60
                                                            else -> 0
                                                        }
                                                        val nextMap = config.appTimersMinutes.toMutableMap()
                                                        if (nextMin == 0) nextMap.remove(app.packageName) else nextMap[app.packageName] = nextMin
                                                        onUpdateConfig(config.copy(appTimersMinutes = nextMap))
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(if (curLimit > 0) "${curLimit}m" else (if (bn) "বন্ধ" else "Off"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 12. SYSTEM, LANGUAGE, TIME, BACKUP (.bharatos) & RESET
                SettingsPage.SYSTEM_GENERAL -> {
                    var confirmReset by remember { mutableStateOf(false) }
                    val backupExporter = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.CreateDocument("application/json")
                    ) { uri ->
                        if (uri != null) {
                            try {
                                val json = LauncherPrefs(context).exportBackupJson()
                                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                                BharatSoundEngine.playUnlockChime(config.uiSoundEffectsEnabled)
                                Toast.makeText(context, if (bn) "✓ .bharatos ব্যাকআপ সফলভাবে সেভ হয়েছে!" else "✓ .bharatos backup saved successfully!", Toast.LENGTH_LONG).show()
                            } catch (e: Throwable) {
                                Toast.makeText(context, "Backup failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    val backupImporter = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.OpenDocument()
                    ) { uri ->
                        if (uri != null) {
                            try {
                                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                                val restored = LauncherPrefs(context).importBackupJson(text)
                                if (restored != null) {
                                    onUpdateConfig(restored)
                                    BharatSoundEngine.playUnlockChime(restored.uiSoundEffectsEnabled)
                                    Toast.makeText(context, if (bn) "✓ .bharatos ব্যাকআপ রিস্টোর সম্পন্ন!" else "✓ .bharatos layout & settings restored!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, if (bn) "ভুল .bharatos ব্যাকআপ ফাইল" else "Invalid .bharatos backup file", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Throwable) {
                                Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    SubSettingsScaffold(if (bn) "সিস্টেম, ভাষা, ব্যাকআপ ও রিসেট" else "System, Language & Backup", { currentPage = SettingsPage.ROOT }) {
                        SettingsGroupCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (bn) "সিস্টেম ভাষা (মাল্টি-ল্যাঙ্গুয়েজ)" else "System Language (Multi-Language)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf("bn" to "বাংলা", "en" to "English", "hi" to "हिन्दी", "ta" to "தமிழ்").forEach { (code, lbl) ->
                                        val active = config.language == code
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) Saffron else Color.White.copy(alpha = 0.1f))
                                                .clickable { onUpdateConfig(config.copy(language = code)) }
                                                .padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsToggleRow(
                                title = if (bn) "২৪-ঘণ্টার ঘড়ি ফরম্যাট (24-Hour Clock)" else "24-Hour Clock Format",
                                subtitle = if (bn) "বন্ধ করলে ১২-ঘণ্টা (AM/PM) ঘড়ি দেখাবে" else "Turn off for 12-hour clock",
                                checked = config.use24HourClock,
                                onCheckedChange = { onUpdateConfig(config.copy(use24HourClock = it)) }
                            )
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Schedule, Color(0xFF0A84FF), if (bn) "তারিখ ও টাইম জোন" else "Date & Time Zone", if (bn) "সিস্টেম সময় ও অটো টাইমজোন" else "Automatic date & time zone") {
                                DeviceSystemHelper.openDateSettings(context)
                            }
                        }

                        // Bharat OS 3.0 Boot, Setup Wizard & Post-Update Animation Studio
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = if (bn) "🚀 Bharat OS 3.0 রিস্টার্ট বুট অ্যানিমেশন (120Hz)" else "🚀 Bharat OS 3.0 Restart Boot Animation",
                                subtitle = if (bn) "ফোন চালু হলেই সোনালি গ্লো Bharat OS লোগো ও ১২০Hz লিকুইড লোডিং দেখাবে" else "Play glowing gold Bharat OS 3.0 & 120Hz liquid boot splash on startup",
                                checked = config.showBootAnimationOnStart,
                                onCheckedChange = { onUpdateConfig(config.copy(showBootAnimationOnStart = it)) }
                            )
                            SettingsDivider()
                            SettingsRowItem(
                                icon = Icons.Rounded.PlayCircle,
                                iconBg = HeritageAntiqueGold,
                                title = if (bn) "রিস্টার্ট বুট অ্যানিমেশন প্রিভিউ (v3.0)" else "Preview 3.0 Restart Boot Sequence",
                                subtitle = if (bn) "AOSP bootanimation.zip-এর মতো সোনালি আগুনের কণা ও লিকুইড লোডিং" else "Play minimal dark Bharat OS 3.0 golden sparks boot sequence"
                            ) {
                                onPreviewBootAnim()
                            }
                            SettingsDivider()
                            SettingsRowItem(
                                icon = Icons.Rounded.AutoAwesome,
                                iconBg = HeritageRoyalMaroon,
                                title = if (bn) "Kranti 1857 প্রথমবার ওয়েলকাম ও সেটআপ উইজার্ড দেখুন" else "Preview Kranti 1857 Setup Wizard",
                                subtitle = if (bn) "প্রথমবার ডাউনলোডের সিনেমাটিক Kranti 1857 ওয়েলকাম ফ্লো" else "Replay cinematic Kranti 1857 welcome & 6-step Setup Wizard"
                            ) {
                                onPreviewSetupWizard()
                            }
                            SettingsDivider()
                            SettingsRowItem(
                                icon = Icons.Rounded.Celebration,
                                iconBg = Color(0xFFD97706),
                                title = if (bn) "আপডেট-পরবর্তী উদযাপন অ্যানিমেশন দেখুন" else "Preview Post-Update 3.0 Celebration",
                                subtitle = if (bn) "Bharat OS 3.0 Kranti 1857 আপডেট উদযাপন অ্যানিমেশন" else "Replay Bharat OS 3.0 Kranti 1857 Post-Update celebration"
                            ) {
                                onPreviewPostUpdate()
                            }
                        }

                        // .bharatos Auto-Backup & Restore Card
                        SettingsGroupCard {
                            SettingsRowItem(
                                icon = Icons.Rounded.CloudUpload,
                                iconBg = Color(0xFF10B981),
                                title = if (bn) "ব্যাকআপ এক্সপোর্ট (.bharatos ফাইল)" else "Export Full Backup (.bharatos)",
                                subtitle = if (bn) "হোম লেআউট, উইজেট, ফোল্ডার ও সব সেটিংস একটি ফাইলে সেভ করুন" else "Save entire home layout, widgets, folders & settings to file"
                            ) {
                                backupExporter.launch("BharatOS-v3.0-Kranti1857-Layout.bharatos")
                            }
                            SettingsDivider()
                            SettingsRowItem(
                                icon = Icons.Rounded.CloudDownload,
                                iconBg = Color(0xFF0A84FF),
                                title = if (bn) "ব্যাকআপ রিস্টোর (.bharatos ফাইল)" else "Restore from .bharatos Backup",
                                subtitle = if (bn) "সেভ করা .bharatos ফাইল থেকে সবকিছু ১ ক্লিকে ফিরিয়ে আনুন" else "Restore saved layout, widgets & preferences in 1 tap"
                            ) {
                                backupImporter.launch(arrayOf("*/*"))
                            }
                        }

                        SettingsGroupCard {
                            SettingsRowItem(Icons.Rounded.AccessibilityNew, Color(0xFF10B981), if (bn) "অ্যাক্সেসিবিলিটি সার্ভিস" else "Accessibility Services", if (bn) "ডাবল-ট্যাপ হার্ডওয়্যার লক ও অ্যাসিস্ট্যান্স" else "Manage accessibility features") {
                                BharatLockAccessibilityService.openAccessibilitySettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.Code, Color(0xFF6366F1), if (bn) "ডেভেলপার অপশনস (Developer Options)" else "Developer Options", if (bn) "USB ডিবাগিং ও অ্যানিমেশন স্কেল" else "USB debugging & hardware acceleration") {
                                DeviceSystemHelper.openDeveloperSettings(context)
                            }
                            SettingsDivider()
                            SettingsRowItem(Icons.Rounded.RestartAlt, Color(0xFFEF4444), if (bn) "BharatOS ডিফল্ট সেটিংস রিসেট" else "Reset BharatOS Preferences", if (bn) "সব কাস্টমাইজেশন Kranti 1857 ডিফল্টে ফিরিয়ে আনুন" else "Restore default Kranti 1857 Edition configuration") {
                                confirmReset = true
                            }
                        }
                    }

                    if (confirmReset) {
                        AlertDialog(
                            onDismissRequest = { confirmReset = false },
                            containerColor = Color(0xFF141822),
                            title = { Text(if (bn) "ডিফল্ট সেটিংসে রিসেট করবেন?" else "Reset BharatOS Settings?", color = Color.White, fontWeight = FontWeight.Bold) },
                            text = { Text(if (bn) "আপনার কোনো অ্যাপ বা ছবি ডিলিট হবে না, শুধু BharatOS-এর সেটিংস Kranti 1857 ডিফল্টে ফিরে যাবে।" else "No apps or files will be deleted; BharatOS settings will reset to Kranti 1857 defaults.", color = Color.White.copy(alpha = 0.78f)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    onUpdateConfig(LauncherConfig(language = config.language))
                                    confirmReset = false
                                    Toast.makeText(context, if (bn) "✓ রিসেট সম্পন্ন!" else "✓ Reset complete!", Toast.LENGTH_SHORT).show()
                                }) {
                                    Text(if (bn) "রিসেট করুন" else "Reset", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmReset = false }) {
                                    Text(if (bn) "বাতিল" else "Cancel", color = Color.White)
                                }
                            }
                        )
                    }
                }

                SettingsPage.CONNECTED_DEVICES -> {
                    ConnectedDevicesSettingsPage(bn = bn, metrics = metrics, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.PRIVACY_DASHBOARD -> {
                    PrivacyDashboardSettingsPage(bn = bn, config = config, metrics = metrics, onUpdateConfig = onUpdateConfig, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.PASSWORDS_ACCOUNTS -> {
                    PasswordsAccountsSettingsPage(
                        bn = bn,
                        onOpenPasswordVault = { onDismiss(); onOpenPasswordVault() },
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                }

                SettingsPage.STORAGE_PAGE -> {
                    StorageSettingsPage(bn = bn, metrics = metrics, onRefreshMetrics = onRefreshMetrics, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.MEMORY_PAGE -> {
                    MemorySettingsPage(bn = bn, metrics = metrics, onRefreshMetrics = onRefreshMetrics, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.PERFORMANCE_PAGE -> {
                    PerformanceSettingsPage(bn = bn, config = config, metrics = metrics, onUpdateConfig = onUpdateConfig, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.GAMING_PAGE -> {
                    GamingSettingsPage(bn = bn, config = config, allApps = allApps, onUpdateConfig = onUpdateConfig, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.ACCESSIBILITY_PAGE -> {
                    AccessibilitySettingsPage(bn = bn, config = config, onUpdateConfig = onUpdateConfig, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.LOCATION_PAGE -> {
                    LocationSettingsPage(bn = bn, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.LANGUAGE_PAGE -> {
                    LanguageSettingsPage(bn = bn, config = config, onUpdateConfig = onUpdateConfig, onBack = { currentPage = SettingsPage.ROOT })
                }

                SettingsPage.BACKUP_RESTORE_PAGE -> {
                    var confirmBackupReset by remember { mutableStateOf(false) }
                    val bExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                        if (uri != null) {
                            runCatching {
                                val json = LauncherPrefs(context).exportBackupJson()
                                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                                Toast.makeText(context, if (bn) "✓ .bharatos ব্যাকআপ সেভ হয়েছে!" else "✓ .bharatos backup saved!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    val bImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        if (uri != null) {
                            runCatching {
                                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                                val restored = LauncherPrefs(context).importBackupJson(text)
                                if (restored != null) {
                                    onUpdateConfig(restored)
                                    Toast.makeText(context, if (bn) "✓ রিস্টোর সম্পন্ন!" else "✓ Restored!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    BackupRestoreSettingsPage(
                        bn = bn,
                        config = config,
                        onExport = { bExporter.launch("BharatOS-v3.0.1-Kranti1857-Layout.bharatos") },
                        onImport = { bImporter.launch(arrayOf("*/*")) },
                        onRequestReset = { confirmBackupReset = true },
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                    if (confirmBackupReset) {
                        AlertDialog(
                            onDismissRequest = { confirmBackupReset = false },
                            containerColor = Color(0xFF141822),
                            title = { Text(if (bn) "ডিফল্ট সেটিংসে রিসেট করবেন?" else "Reset BharatOS Settings?", color = Color.White, fontWeight = FontWeight.Bold) },
                            text = { Text(if (bn) "আপনার কোনো অ্যাপ বা ছবি ডিলিট হবে না, শুধু BharatOS সেটিংস Kranti 1857 ডিফল্টে ফিরে যাবে।" else "No apps or files will be deleted; preferences reset to Kranti 1857 defaults.", color = Color.White.copy(alpha = 0.78f)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    onUpdateConfig(LauncherConfig(language = config.language))
                                    confirmBackupReset = false
                                }) { Text(if (bn) "রিসেট" else "Reset", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmBackupReset = false }) { Text(if (bn) "বাতিল" else "Cancel", color = Color.White) }
                            }
                        )
                    }
                }

                SettingsPage.DEVELOPER_PAGE -> {
                    DeveloperSettingsPage(
                        bn = bn,
                        config = config,
                        metrics = metrics,
                        onUpdateConfig = onUpdateConfig,
                        onPreviewBootAnim = onPreviewBootAnim,
                        onPreviewSetupWizard = onPreviewSetupWizard,
                        onPreviewPostUpdate = onPreviewPostUpdate,
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                }

                // 13. SILENT IN-OS SYSTEM UPDATE (OTA)
                SettingsPage.SYSTEM_UPDATE -> {
                    OtaSystemUpdatePage(
                        bn = bn,
                        config = config,
                        onUpdateConfig = onUpdateConfig,
                        availableOtaUpdate = availableOtaUpdate,
                        onOtaChecked = onOtaChecked,
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                }

                // 14. ABOUT PHONE (TIRANGA UI)
                SettingsPage.ABOUT_PHONE -> {
                    AboutBharatOSPage(
                        bn = bn,
                        metrics = metrics,
                        onOpenSystemUpdate = { currentPage = SettingsPage.SYSTEM_UPDATE },
                        onBack = { currentPage = SettingsPage.ROOT }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SecurityAndMediaPage(
    bn: Boolean,
    config: LauncherConfig,
    allApps: List<InstalledApp>,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onOpenHiddenSpace: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pinDraft by remember(config.appLockPin) { mutableStateOf(config.appLockPin) }
    var appFilter by remember { mutableStateOf("") }

    SubSettingsScaffold(if (bn) "সিকিউরিটি, প্রাইভেসি ও অ্যাপ লক" else "Security, Privacy & App Lock", onBack) {
        // Hidden Space Vault Card
        SettingsGroupCard {
            SettingsRowItem(
                icon = Icons.Rounded.VisibilityOff,
                iconBg = Color(0xFF5E5CE6),
                title = if (bn) "হাইডেন স্পেস ভল্ট খুলুন (${config.hiddenPackages.size})" else "Open Hidden Space Vault (${config.hiddenPackages.size})",
                subtitle = if (bn) "লুকানো অ্যাপগুলো পিন বা ফিঙ্গারপ্রিন্ট দিয়ে খুলুন" else "Protected by PIN or Fingerprint"
            ) {
                onOpenHiddenSpace()
            }
            SettingsDivider()
            SettingsRowItem(
                icon = Icons.Rounded.PrivacyTip,
                iconBg = Color(0xFF14B8A6),
                title = if (bn) "প্রাইভেসি ও সিকিউরিটি ড্যাশবোর্ড" else "Privacy & Device Security",
                subtitle = if (bn) "ক্যামেরা, মাইক্রোফোন ও লোকেশন পারমিশন কন্ট্রোল" else "Manage camera, mic & device security"
            ) {
                DeviceSystemHelper.openPrivacySettings(context)
            }
        }

        // App Lock PIN & Biometric Settings
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (bn) "বায়োমেট্রিক ফিঙ্গারপ্রিন্ট আনলক" else "Biometric Fingerprint Unlock", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(if (bn) "লক স্ক্রিন ও অ্যাপ লকে ফিঙ্গারপ্রিন্ট ব্যবহার করুন" else "Use enrolled fingerprint for locked apps & Vault", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    }
                    Switch(checked = config.useBiometricLock, onCheckedChange = { onUpdateConfig(config.copy(useBiometricLock = it)) })
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Text(if (bn) "৪-সংখ্যার সিস্টেম ও অ্যাপ লক পিন পরিবর্তন করুন" else "Change 4-Digit System & App Lock PIN", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pinDraft = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            if (pinDraft.length == 4) {
                                onUpdateConfig(config.copy(appLockPin = pinDraft))
                                Toast.makeText(context, if (bn) "✓ নতুন পিন সেভ হয়েছে" else "✓ PIN Saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (bn) "সেভ" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick App Lock Toggle List right inside Security Settings
        Text(
            text = if (bn) "সরাসরি অ্যাপ লক বা হাইড করুন:" else "Quick App Lock & Hide:",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = appFilter,
            onValueChange = { appFilter = it },
            placeholder = { Text(if (bn) "অ্যাপের নাম লিখুন..." else "Filter apps...", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = SettingsCard,
                unfocusedContainerColor = SettingsCard
            ),
            modifier = Modifier.fillMaxWidth()
        )
        val filteredApps = remember(allApps, appFilter) {
            val q = appFilter.trim().lowercase()
            if (q.isEmpty()) allApps.take(30) else allApps.filter { it.label.lowercase().contains(q) }.take(40)
        }
        SettingsGroupCard {
            filteredApps.forEachIndexed { idx, app ->
                if (idx > 0) SettingsDivider()
                val locked = app.packageName in config.lockedPackages
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Switch(
                        checked = locked,
                        onCheckedChange = { wantLock ->
                            val next = if (wantLock) config.lockedPackages + app.packageName else config.lockedPackages - app.packageName
                            onUpdateConfig(config.copy(lockedPackages = next))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OtaSystemUpdatePage(
    bn: Boolean,
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    availableOtaUpdate: OtaReleaseInfo?,
    onOtaChecked: (OtaReleaseInfo?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installState by OtaUpdateManager.installState.collectAsState()
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var releaseInfo by remember(availableOtaUpdate) { mutableStateOf(availableOtaUpdate) }
    var statusMsg by remember(availableOtaUpdate) {
        mutableStateOf(
            if (availableOtaUpdate?.isUpdateAvailable == true) {
                if (bn) "🔴 নতুন সিস্টেম আপডেট প্রস্তুত: ${availableOtaUpdate.versionName}!"
                else "🔴 New System Update Ready: ${availableOtaUpdate.versionName}!"
            } else {
                if (bn) "BharatOS ${OtaUpdateManager.currentVersionName(context)} সক্রিয় আছে।"
                else "Running BharatOS ${OtaUpdateManager.currentVersionName(context)}."
            }
        )
    }

    SubSettingsScaffold(if (bn) "সিস্টেম আপডেট" else "System Update", onBack) {
        // Auto-Update ON / OFF Control Card
        SettingsGroupCard {
            SettingsToggleRow(
                title = if (bn) "অটো সিস্টেম আপডেট (Auto-Update)" else "Auto System Update",
                subtitle = if (bn) {
                    "চালু থাকলে নতুন BharatOS আপডেট এলে ব্যাকগ্রাউন্ডে অটো ডাউনলোড ও ইনস্টল হবে; বন্ধ থাকলে শুধু সেটিংসে রেড ডট দেখাবে"
                } else {
                    "Automatically download & silently install new BharatOS updates in background (when off, only shows red dot badge)"
                },
                checked = config.autoUpdateEnabled,
                onCheckedChange = { onUpdateConfig(config.copy(autoUpdateEnabled = it)) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SettingsCard)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TirangaMiniEmblem(size = 72.dp)
            Text("Bharat OS ${OtaUpdateManager.currentVersionName(context)}", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Build ${OtaUpdateManager.currentVersionCode(context)} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • Kranti 1857",
                color = HeritageAntiqueGold,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(text = statusMsg, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, textAlign = TextAlign.Center)

            if (downloading) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = Color(0xFF34D399)
                )
                Text(
                    text = if (bn) "BharatOS সিস্টেম প্যাকেজ ডাউনলোড হচ্ছে: ${(downloadProgress * 100).toInt()}%" else "Downloading OTA package: ${(downloadProgress * 100).toInt()}%",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }

            when (val st = installState) {
                is OtaInstallState.Committing -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = Saffron, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (bn) "BharatOS ব্যাকগ্রাউন্ডে সাইলেন্ট আপডেট ইনস্টল করছে..." else "Installing BharatOS silently in background...",
                            color = Saffron,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                is OtaInstallState.NeedsUnknownSourceGrant -> {
                    Button(
                        onClick = { OtaUpdateManager.openInstallPermissionSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Saffron),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (bn) "১ বার অটো-আপডেট পারমিশন চালু করুন" else "Grant 1-Time Silent Update Permission",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                is OtaInstallState.Error -> {
                    Text(st.message, color = Color(0xFFF87171), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
                else -> {}
            }

            Button(
                onClick = {
                    if (checking || downloading) return@Button
                    checking = true
                    OtaUpdateManager.updateInstallState(OtaInstallState.Idle)
                    statusMsg = if (bn) "নতুন BharatOS সিস্টেম আপডেট খোঁজা হচ্ছে..." else "Checking for BharatOS system updates..."
                    scope.launch {
                        val res = OtaUpdateManager.checkForUpdate(context, DEFAULT_OTA_MANIFEST_URL)
                        checking = false
                        res.onSuccess { info ->
                            releaseInfo = info
                            onOtaChecked(if (info.isUpdateAvailable) info else null)
                            statusMsg = if (info.isUpdateAvailable) {
                                if (bn) "নতুন সিস্টেম আপডেট পাওয়া গেছে: ${info.versionName}!" else "New System Update Available: ${info.versionName}!"
                            } else {
                                if (bn) "✓ আপনার BharatOS সর্বশেষ সংস্করণে আপ-টু-ডেট আছে।" else "✓ Your BharatOS is up to date."
                            }
                        }.onFailure {
                            statusMsg = if (bn) "ইন্টারনেট সংযোগ চেক করে আবার চেষ্টা করুন।" else "Check internet connection and try again."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (checking) (if (bn) "চেক হচ্ছে..." else "Checking...") else (if (bn) "আপডেট চেক করুন" else "Check for System Updates"),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            releaseInfo?.takeIf { it.isUpdateAvailable }?.let { info ->
                Text(info.changelog, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, textAlign = TextAlign.Center)
                Button(
                    onClick = {
                        if (!OtaUpdateManager.canSilentInstallPackages(context)) {
                            OtaUpdateManager.updateInstallState(OtaInstallState.NeedsUnknownSourceGrant)
                            return@Button
                        }
                        downloading = true
                        downloadProgress = 0f
                        scope.launch {
                            val dl = OtaUpdateManager.downloadUpdateApk(context, info.apkUrl) { p -> downloadProgress = p }
                            downloading = false
                            dl.onSuccess { file ->
                                statusMsg = if (bn) "ডাউনলোড সম্পূর্ণ! BharatOS সাইলেন্ট সিস্টেম আপডেট প্রয়োগ করছে..." else "Download complete! Applying silent BharatOS system update..."
                                OtaUpdateManager.installSilentOta(context, file)
                            }.onFailure { err ->
                                statusMsg = "Download error: ${err.message}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndiaGreen),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = if (bn) "সিস্টেম আপডেট ইনস্টল করুন (${info.versionName})" else "Install System Update (${info.versionName})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutBharatOSPage(
    bn: Boolean,
    metrics: DeviceMetrics,
    onOpenSystemUpdate: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tapCount by remember { mutableIntStateOf(0) }
    var showTimelineEasterEgg by remember { mutableStateOf(false) }

    val bronzeCardBg = Brush.verticalGradient(listOf(Color(0xE81C1315), Color(0xEE120D10)))
    val bronzeBorder = HeritageAntiqueGold.copy(alpha = 0.42f)

    Box(modifier = Modifier.fillMaxSize()) {
        SubSettingsScaffold(if (bn) "Bharat OS 3.0 সম্পর্কে" else "About Bharat OS 3.0", onBack) {
            // ================= 1. CINEMATIC KRANTI 1857 ABOUT HERO BANNER =================
            Heritage1857AboutHeroBanner(
                bn = bn,
                metrics = metrics,
                tapCount = tapCount,
                onTapVersion30 = {
                    tapCount++
                    if (tapCount >= 7) {
                        tapCount = 0
                        showTimelineEasterEgg = true
                    } else if (tapCount >= 4) {
                        val rem = 7 - tapCount
                        Toast.makeText(
                            context,
                            if (bn) "১৮৫৭ টাইমলাইন খুলতে আরও $rem বার ট্যাপ করুন..." else "$rem more taps for 1857 Timeline...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onOpenSystemUpdate = onOpenSystemUpdate
            )

            // ================= 2. VINTAGE BRONZE LIVE SPEC GRID CARDS =================
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SpecGridCard(
                    title = if (bn) "ওএস ভার্সন" else "OS Version",
                    value = "Bharat OS 3.0.1",
                    accent = HeritageAntiqueGold,
                    modifier = Modifier.weight(1f)
                )
                SpecGridCard(
                    title = if (bn) "হার্ডওয়্যার ডিসপ্লে" else "Panel Refresh",
                    value = "${metrics.currentRefreshHz}Hz (Max ${metrics.maxSupportedRefreshHz}Hz)",
                    accent = Color(0xFF34D399),
                    modifier = Modifier.weight(1f)
                )
            }

            // Vintage Bronze Real-Time RAM & Storage Meter Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bronzeCardBg)
                    .border(1.dp, bronzeBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (bn) "⚡ রিয়েল-টাইম মেমোরি ও স্টোরেজ মিটার" else "⚡ Real-Time RAM & Storage Meter",
                        color = HeritageParchment,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "STABLE",
                        color = HeritageAntiqueGold,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                DeviceCareBar(
                    label = if (bn) "র‍্যাম (RAM)" else "RAM (Memory)",
                    valueText = String.format("%.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb),
                    fraction = if (metrics.ramTotalGb > 0f) (metrics.ramUsedGb / metrics.ramTotalGb).coerceIn(0.05f, 1f) else 0f,
                    color = HeritageAntiqueGold
                )
                DeviceCareBar(
                    label = if (bn) "ইন্টারনাল স্টোরেজ" else "Internal Storage",
                    valueText = String.format("%.1f / %.0f GB", metrics.storageUsedGb, metrics.storageTotalGb),
                    fraction = if (metrics.storageTotalGb > 0f) (metrics.storageUsedGb / metrics.storageTotalGb).coerceIn(0.05f, 1f) else 0f,
                    color = Color(0xFFE11D48)
                )
            }

            // Detailed Real Hardware & OS Specs in Vintage Bronze Frosted Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bronzeCardBg)
                    .border(1.dp, bronzeBorder, RoundedCornerShape(24.dp))
            ) {
                SpecRow(if (bn) "ডিভাইস নাম" else "Device Name", metrics.deviceModel)
                SettingsDivider()
                SpecRow(if (bn) "ওএস ভার্সন" else "OS Version", "Bharat OS ${OtaUpdateManager.currentVersionName(context)}")
                SettingsDivider()
                SpecRow(if (bn) "এডিশন" else "Edition", if (bn) "Kranti 1857 • ক্রান্তি ১৮৫৭" else "Kranti 1857 Edition")
                SettingsDivider()
                SpecRow(if (bn) "বিল্ড নম্বর" else "Build Number", "${OtaUpdateManager.currentVersionName(context)} (${OtaUpdateManager.currentVersionCode(context)})")
                SettingsDivider()
                SpecRow(if (bn) "অ্যান্ড্রয়েড কোর" else "Android Base", "Android ${metrics.androidRelease} (API ${metrics.androidSdkInt})")
                SettingsDivider()
                SpecRow(if (bn) "প্রসেসর / আর্কিটেকচার" else "Processor / ABI", "${metrics.hardwareName.uppercase()} • ${metrics.cpuAbi} (${metrics.cpuCores}c)")
                SettingsDivider()
                SpecRow(if (bn) "কার্নেল ভার্সন" else "Kernel Version", metrics.kernelVersion)
                SettingsDivider()
                SpecRow(if (bn) "ডিসপ্লে রেজোলিউশন" else "Display & Modes", "${metrics.screenResolutionText} • ${metrics.supportedRefreshRates.joinToString("/")}Hz")
                SettingsDivider()
                SpecRow(if (bn) "সিকিউরিটি প্যাচ" else "Security Patch", metrics.securityPatch)
            }

            // Runtime Mode & Modular AOSP ROM Tree Info
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bronzeCardBg)
                    .border(1.dp, bronzeBorder, RoundedCornerShape(24.dp))
            ) {
                SpecRow(
                    if (bn) "বর্তমান পরিবেশ" else "Active Runtime",
                    if (metrics.isPrivilegedSystemApp) "Privileged System App" else "Standard Android Launcher (Non-System)"
                )
                SettingsDivider()
                SpecRow(if (bn) "নিজস্ব অ্যাপ ইকোসিস্টেম" else "First-Party Apps", "24 Modular Native Micro-Apps")
                SettingsDivider()
                SpecRow(if (bn) "সমর্থিত ভাষা" else "Localization", "12 Languages (Indian + Global)")
                SettingsDivider()
                SpecRow(if (bn) "AOSP ROM সোর্স" else "AOSP ROM Tree", "aosp-rom/ (Build Blueprint Ready)")
                SettingsDivider()
                SpecRow(if (bn) "হাইব্রিড OS প্রিসেট" else "Hybrid UI Presets", "11 Presets (Kranti 1857 + Modern OS)")
            }
        }

        // 7-Tap Easter Egg: Interactive Kranti 1857 Historical Mini-Timeline!
        if (showTimelineEasterEgg) {
            SepoyMutiny1857TimelineDialog(
                bn = bn,
                onDismiss = { showTimelineEasterEgg = false }
            )
        }
    }
}

@Composable
private fun Heritage1857AboutHeroBanner(
    bn: Boolean,
    metrics: DeviceMetrics,
    tapCount: Int,
    onTapVersion30: () -> Unit,
    onOpenSystemUpdate: () -> Unit
) {
    val metallicGoldBrush = Brush.verticalGradient(
        listOf(Color(0xFFFFF8DC), Color(0xFFFFDF80), HeritageAntiqueGold, HeritageWarmBronze)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF140B0D))
            .border(1.5.dp, HeritageAntiqueGold.copy(alpha = 0.58f), RoundedCornerShape(30.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cinematic Kranti 1857 Background Artwork + Sepia-Gold Overlay + Animated Embers & Smoke
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.bg_1857_banner),
                contentDescription = "Kranti 1857 Heritage Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Warm Sepia-Gold + Royal Maroon Atmospheric Vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x661C0A0C),
                                Color(0x553B1410),
                                Color(0xE8140B0D)
                            )
                        )
                    )
            )
            // Animated Rising Golden Fire Sparks & Drifting Vintage Smoke
            GoldenEmbersCanvas(
                modifier = Modifier.fillMaxSize(),
                sparkCount = 30,
                includeSmoke = true
            )

            // Over-Image Metallic Gold Typography: "Bharat OS" + Clickable "3.0" (7-Tap Easter Egg!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Bharat OS",
                    style = TextStyle(
                        brush = metallicGoldBrush,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.6.sp,
                        shadow = Shadow(
                            color = Color(0xDDFFF3C4),
                            offset = Offset(0f, 0f),
                            blurRadius = 18f
                        )
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Stylized Royal Vintage + Modern "3.0" Badge (Tap 7 times -> Kranti 1857 Interactive Timeline!)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    HeritageRoyalMaroon.copy(alpha = 0.88f),
                                    Color(0xD93B0E16),
                                    HeritageRoyalMaroon.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .border(1.5.dp, HeritageAntiqueGold, RoundedCornerShape(18.dp))
                        .clickable { onTapVersion30() }
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "3.0",
                        style = TextStyle(
                            brush = metallicGoldBrush,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 3.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (bn) "Kranti 1857 • ক্রান্তি ১৮৫৭" else "Kranti 1857 Edition",
                    color = HeritageParchment,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (tapCount > 0) {
                        if (bn) "🏛️ Kranti 1857 ইস্টার এগ: $tapCount/7 ট্যাপ" else "🏛️ Kranti 1857 Easter Egg: $tapCount/7 taps"
                    } else {
                        if (bn) "“3.0” লেখায় ৭ বার ট্যাপ করলে Kranti 1857 টাইমলাইন খুলবে" else "Tap “3.0” 7 times for interactive Kranti 1857 timeline"
                    },
                    color = HeritageAntiqueGold.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom OTA Update Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Bharat OS 3.0.1 • Kranti 1857",
                    color = Color(0xFFFFE599),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Android ${metrics.androidRelease} • ${metrics.currentRefreshHz}Hz Panel",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onOpenSystemUpdate,
                colors = ButtonDefaults.buttonColors(containerColor = HeritageRoyalMaroon),
                shape = RoundedCornerShape(50.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = HeritageAntiqueGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (bn) "আপডেট" else "Update", color = Color(0xFFFFF3C4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun VolumeSliderBlock(label: String, value: Float, accent: Color, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text("${(value * 100).toInt()}%", color = accent, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange)
    }
}

@Composable
fun TirangaFlagHeroCard(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color(0xFFFF881A)))))
            Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFFFCFCFD)), contentAlignment = Alignment.Center) {
                AshokaChakraCanvas(modifier = Modifier.size(44.dp))
            }
            Box(Modifier.fillMaxWidth().weight(1f).background(Brush.horizontalGradient(listOf(Color(0xFF138808), Color(0xFF0E7405)))))
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.48f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("Bharat OS 3.0", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.48f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("Kranti 1857", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
fun AshokaChakraCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) * 0.88f
        val strokeW = (radius * 0.11f).coerceAtLeast(1.8f)
        drawCircle(ChakraNavy, radius, center, style = Stroke(width = strokeW))
        drawCircle(ChakraNavy, radius * 0.16f, center)
        for (i in 0 until 24) {
            val angle = (2.0 * PI * i) / 24
            drawLine(
                color = ChakraNavy,
                start = center,
                end = Offset(center.x + (radius * cos(angle)).toFloat(), center.y + (radius * sin(angle)).toFloat()),
                strokeWidth = (radius * 0.055f).coerceAtLeast(1.0f)
            )
        }
    }
}

@Composable
fun TirangaMiniEmblem(size: androidx.compose.ui.unit.Dp) {
    Column(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
    ) {
        Box(Modifier.fillMaxWidth().weight(1f).background(Saffron))
        Box(Modifier.fillMaxWidth().weight(1f).background(Color.White), contentAlignment = Alignment.Center) {
            AshokaChakraCanvas(modifier = Modifier.size(size * 0.3f))
        }
        Box(Modifier.fillMaxWidth().weight(1f).background(IndiaGreen))
    }
}

@Composable
private fun SubSettingsScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(text = title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        content()
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val cfg = LocalSettingsGlassConfig.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (cfg.liquidGlassEverywhere) Modifier.liquidGlass(cfg, RoundedCornerShape(cfg.glassCornerRadiusDp.coerceIn(18, 28).dp))
                else Modifier.clip(RoundedCornerShape(24.dp)).background(SettingsCard).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            ),
        content = content
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    showRedDot: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showRedDot) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444)),
                contentAlignment = Alignment.Center
            ) {
                Text("1", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 66.dp, end = 16.dp), thickness = 0.6.dp, color = Color.White.copy(alpha = 0.08f))
}

@Composable
private fun DeviceCareBar(label: String, valueText: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Text(valueText, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0.05f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun SpecGridCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val cfg = LocalSettingsGlassConfig.current
    Column(
        modifier = modifier
            .then(
                if (cfg.liquidGlassEverywhere) Modifier.liquidGlass(cfg, RoundedCornerShape(20.dp))
                else Modifier.clip(RoundedCornerShape(20.dp)).background(SettingsCard).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        Text(value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
    }
}
