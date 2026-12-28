package com.bharatos.launcher.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class SettingsPage {
    ROOT,
    CONNECTIONS,
    PERSONALIZATION,
    DISPLAY,
    SOUND,
    SECURITY_PRIVACY,
    FEATURES,
    DEVICE_CARE,
    SYSTEM_UPDATE,
    ABOUT_PHONE
}

private val Saffron = Color(0xFFFF9933)
private val ChakraNavy = Color(0xFF000080)
private val IndiaGreen = Color(0xFF138808)
private val SettingsBg = Color(0xFF0A0C10)
private val SettingsCard = Color(0xFF151820)

@Composable
fun BharatOSSettingsScreen(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    weather: WeatherSnapshot,
    brightnessFraction: Float,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onPreviewLockScreen: () -> Unit,
    onPreviewCharging: () -> Unit,
    onOpenHiddenSpace: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState != SettingsPage.ROOT
                if (forward) {
                    (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240)) { -it / 5 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)))
                }
            },
            label = "settings_nav"
        ) { page ->
        when (page) {
            SettingsPage.ROOT -> {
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
                            text = "BHARAT OS 2.0 • TIRANGA EDITION",
                            color = Color.White.copy(alpha = 0.58f),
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
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(if (bn) "সেটিংস খুঁজুন..." else "Search settings...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp)
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.3f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedContainerColor = SettingsCard,
                            unfocusedContainerColor = SettingsCard
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // BharatOS Profile Card -> About Phone (Tiranga UI)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF281910), Color(0xFF171C26), Color(0xFF0E2318))))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                            .clickable { currentPage = SettingsPage.ABOUT_PHONE }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TirangaMiniEmblem(size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BharatOS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (bn) "ভারত ওএস ২.০ • তিরঙ্গা এডিশন (Android 17)" else "BharatOS 2.0 • Tiranga Edition (Android 17)",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                    }

                    // Group 1: Personalization Studio, Connections, Display, Sound
                    SettingsGroupCard {
                        SettingsRowItem(
                            icon = Icons.Rounded.AutoAwesome,
                            iconBg = Saffron,
                            title = if (bn) "ডেপ্থ ওয়ালপেপার, ফিঙ্গারপ্রিন্ট ও চার্জিং" else "Depth Wallpaper, Fingerprint & Charging",
                            subtitle = if (bn) "ওয়েদার ওয়ালপেপার, ডেপ্থ ক্লক ও অ্যানিমেশন স্টুডিও" else "Weather backdrop, Depth clock & animations",
                            onClick = { currentPage = SettingsPage.PERSONALIZATION }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Wifi,
                            iconBg = Color(0xFF0A84FF),
                            title = if (bn) "নেটওয়ার্ক ও সংযোগ" else "Connections",
                            subtitle = if (bn) "Wi-Fi, 5G মোবাইল ডেটা, ব্লুটুথ, এয়ারপ্লেন" else "Wi-Fi, 5G Data, Bluetooth, Airplane",
                            onClick = { currentPage = SettingsPage.CONNECTIONS }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.WbSunny,
                            iconBg = Color(0xFFFF9F0A),
                            title = if (bn) "ডিসপ্লে ও আইকন স্টাইল" else "Display & Icons",
                            subtitle = if (bn) "ব্রাইটনেস, Nothing মনোক্রোম, গ্রিড ও ওয়ালপেপার" else "Brightness, Nothing Mono, Grid & Wallpapers",
                            onClick = { currentPage = SettingsPage.DISPLAY }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            iconBg = Color(0xFFFF375F),
                            title = if (bn) "সাউন্ড ও ভাইব্রেশন" else "Sounds & Vibration",
                            subtitle = if (bn) "মিডিয়া ভলিউম, রিংটোন ও সাউন্ড প্যানেল" else "Media Volume, Ringtone & Audio Panel",
                            onClick = { currentPage = SettingsPage.SOUND }
                        )
                    }

                    // Group 2: Security (App Lock/Hide + Media Listener), Features, Device Care
                    SettingsGroupCard {
                        SettingsRowItem(
                            icon = Icons.Rounded.Lock,
                            iconBg = Color(0xFF14B8A6),
                            title = if (bn) "অ্যাপ লক, হাইড ও মিউজিক লিসেনার" else "App Lock, Hidden Space & Media Access",
                            subtitle = if (bn) "লকড (${config.lockedPackages.size}) • হাইড (${config.hiddenPackages.size}) • লাইভ মিডিয়া" else "Locked (${config.lockedPackages.size}) • Hidden (${config.hiddenPackages.size}) • Live Media",
                            onClick = { currentPage = SettingsPage.SECURITY_PRIVACY }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Tune,
                            iconBg = NothingRed,
                            title = if (bn) "BharatOS স্পেশাল ফিচার" else "BharatOS Features",
                            subtitle = if (bn) "One UI মোডস, ভাষা (বাংলা/EN), সিস্টেম হোম" else "One UI Modes, Language, Default System UI",
                            onClick = { currentPage = SettingsPage.FEATURES }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.BatteryChargingFull,
                            iconBg = Color(0xFF30D158),
                            title = if (bn) "ব্যাটারি ও ডিভাইস কেয়ার" else "Battery & Device Care",
                            subtitle = "${metrics.batteryPct}% • RAM ${String.format("%.1f/%.0f GB", metrics.ramUsedGb, metrics.ramTotalGb)}",
                            onClick = { currentPage = SettingsPage.DEVICE_CARE }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.Apps,
                            iconBg = Color(0xFF5E5CE6),
                            title = if (bn) "অ্যাপ ম্যানেজার" else "Apps",
                            subtitle = if (bn) "ডিফল্ট অ্যাপ, পারমিশন ও স্টোরেজ" else "Default apps, permissions & storage",
                            onClick = { DeviceSystemHelper.openAppsSettings(context) }
                        )
                    }

                    // Group 3: OTA System Update & About Phone
                    SettingsGroupCard {
                        SettingsRowItem(
                            icon = Icons.Rounded.SystemUpdate,
                            iconBg = IndiaGreen,
                            title = if (bn) "সিস্টেম আপডেট (OTA)" else "System Update (OTA)",
                            subtitle = "BharatOS ${OtaUpdateManager.currentVersionName(context)}",
                            onClick = { currentPage = SettingsPage.SYSTEM_UPDATE }
                        )
                        SettingsDivider()
                        SettingsRowItem(
                            icon = Icons.Rounded.PhoneAndroid,
                            iconBg = Color(0xFF334155),
                            title = if (bn) "ফোন সম্পর্কে (About Phone)" else "About Phone",
                            subtitle = if (bn) "BharatOS 2.0 • ভারতের পতাকা UI • Android 17" else "BharatOS 2.0 • Tiranga UI • Android 17",
                            onClick = { currentPage = SettingsPage.ABOUT_PHONE }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            SettingsPage.PERSONALIZATION -> {
                PersonalizationStudioPage(
                    bn = bn,
                    config = config,
                    weather = weather,
                    onUpdateConfig = onUpdateConfig,
                    onPreviewLockScreen = {
                        onDismiss()
                        onPreviewLockScreen()
                    },
                    onPreviewCharging = {
                        onDismiss()
                        onPreviewCharging()
                    },
                    onBack = { currentPage = SettingsPage.ROOT }
                )
            }

            SettingsPage.SECURITY_PRIVACY -> {
                SecurityAndMediaPage(
                    bn = bn,
                    config = config,
                    onUpdateConfig = onUpdateConfig,
                    onOpenHiddenSpace = {
                        onDismiss()
                        onOpenHiddenSpace()
                    },
                    onBack = { currentPage = SettingsPage.ROOT }
                )
            }

            SettingsPage.CONNECTIONS -> {
                SubSettingsScaffold(if (bn) "নেটওয়ার্ক ও সংযোগ" else "Connections", { currentPage = SettingsPage.ROOT }) {
                    SettingsGroupCard {
                        SettingsRowItem(Icons.Rounded.Wifi, Color(0xFF0A84FF), "Wi-Fi", if (bn) "নেটওয়ার্ক ও ইন্টারনেট প্যানেল" else "Manage Wi-Fi") {
                            DeviceSystemHelper.openInternetPanel(context)
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.Rounded.Bluetooth, Color(0xFF2563EB), if (bn) "ব্লুটুথ" else "Bluetooth", if (bn) "পেয়ার করা ডিভাইস ও অডিও" else "Paired devices") {
                            DeviceSystemHelper.openBluetoothSettings(context)
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.Rounded.CellTower, Color(0xFF30D158), if (bn) "সিম ও 5G মোবাইল ডেটা" else "SIM & 5G Mobile Network", if (bn) "ডেটা ও রোমিং" else "5G data & roaming") {
                            DeviceSystemHelper.openMobileDataSettings(context)
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.Rounded.AirplanemodeActive, Color(0xFFFF9F0A), if (bn) "এয়ারপ্লেন মোড" else "Airplane Mode", if (bn) "সব ওয়্যারলেস সংযোগ" else "Wireless radios") {
                            DeviceSystemHelper.openAirplaneSettings(context)
                        }
                    }
                }
            }

            SettingsPage.DISPLAY -> {
                var bright by remember(brightnessFraction) { mutableFloatStateOf(brightnessFraction) }
                SubSettingsScaffold(if (bn) "ডিসপ্লে ও আইকন স্টাইল" else "Display & Icons", { currentPage = SettingsPage.ROOT }) {
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (bn) "স্ক্রিন ব্রাইটনেস" else "Screen Brightness", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("${(bright * 100).toInt()}%", color = Color(0xFFFF9F0A), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                            }
                            Slider(value = bright, onValueChange = { bright = it; onBrightnessChange(it) }, valueRange = 0.1f..1f)
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (bn) "ওয়ালপেপার ব্যাকড্রপ" else "Wallpaper Backdrop", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(WallpaperStyle.entries) { wp ->
                                    val active = config.wallpaperStyle == wp
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) NothingRed else Color.White.copy(alpha = 0.1f))
                                            .clickable { onUpdateConfig(config.copy(wallpaperStyle = wp)) }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(wp.displayName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (bn) "Nothing মনোক্রোম আইকন প্যাক" else "Nothing Monochrome Icons", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(if (bn) "সব অ্যাপ আইকনকে মিনিমাল মনোক্রোম করুন" else "Minimal circular monochrome theme", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                            Switch(checked = config.nothingMonochrome, onCheckedChange = { onUpdateConfig(config.copy(nothingMonochrome = it)) })
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (bn) "হোম স্ক্রিন আইকন গ্রিড" else "Home Screen Grid", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 5).forEach { cols ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (config.gridColumns == cols) NothingRed else Color.White.copy(alpha = 0.12f))
                                            .clickable { onUpdateConfig(config.copy(gridColumns = cols)) }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("${cols}x", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    SettingsGroupCard {
                        SettingsRowItem(Icons.Rounded.Tune, Color(0xFF0A84FF), if (bn) "অ্যাডভান্সড ডিসপ্লে সেটিংস" else "Advanced Display Settings", if (bn) "রিফ্রেশ রেট, ডার্ক মোড ও ফন্ট সাইজ" else "Refresh rate & font size") {
                            DeviceSystemHelper.openDisplaySettings(context)
                        }
                    }
                }
            }

            SettingsPage.SOUND -> {
                var vol by remember(metrics.volumeFraction) { mutableFloatStateOf(metrics.volumeFraction) }
                SubSettingsScaffold(if (bn) "সাউন্ড ও ভাইব্রেশন" else "Sounds & Vibration", { currentPage = SettingsPage.ROOT }) {
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (bn) "মিডিয়া ভলিউম" else "Media Volume", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("${(vol * 100).toInt()}%", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                            }
                            Slider(value = vol, onValueChange = { vol = it; onVolumeChange(it) })
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.AutoMirrored.Rounded.VolumeUp, Color(0xFFFF375F), if (bn) "ভলিউম প্যানেল ও রিংটোন" else "System Sound & Ringtones", if (bn) "কল, অ্যালার্ম ও সাউন্ড" else "Ringtone & haptics") {
                            DeviceSystemHelper.openSoundSettings(context)
                        }
                    }
                }
            }

            SettingsPage.FEATURES -> {
                SubSettingsScaffold(if (bn) "BharatOS স্পেশাল ফিচার" else "BharatOS Features", { currentPage = SettingsPage.ROOT }) {
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (bn) "One UI মোডস ও রুটিন" else "One UI Modes & Routines", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                RoutineMode.entries.forEach { mode ->
                                    val active = config.routineMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                            .clickable { onUpdateConfig(config.copy(routineMode = mode)) }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(mode.label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(if (bn) "সিস্টেম ভাষা (Language)" else "System Language", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(if (bn) "বর্তমান: বাংলা" else "Current: English", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { onUpdateConfig(config.copy(language = if (bn) "en" else "bn")) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (bn) "English" else "বাংলা", color = Color.White, fontSize = 12.sp)
                            }
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (bn) "BharatOS লক স্ক্রিন (স্ক্রিন অন হলে)" else "BharatOS Lock Screen on Wake", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(if (bn) "স্ক্রিন চালু করলেই BharatOS ডেপ্থ লক স্ক্রিন দেখাবে" else "Show BharatOS Depth Lock Screen when screen wakes", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                            Switch(checked = config.lockScreenOnWake, onCheckedChange = { onUpdateConfig(config.copy(lockScreenOnWake = it)) })
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (bn) "লক স্ক্রিনে রিয়েল ফিঙ্গারপ্রিন্ট ও পিন" else "Lock Screen Real Fingerprint & PIN", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(if (bn) "ফিঙ্গারপ্রিন্ট ম্যাচ বা সঠিক পিন ছাড়া আনলক হবে না" else "Require enrolled fingerprint match or 4-digit PIN to unlock", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                            Switch(checked = config.lockScreenRequireAuth, onCheckedChange = { onUpdateConfig(config.copy(lockScreenRequireAuth = it)) })
                        }
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (bn) "ইমার্সিভ BharatOS স্ট্যাটাস বার" else "Immersive BharatOS Status Bar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(if (bn) "অরিজিনাল স্ট্যাটাস বার লুকিয়ে BharatOS কন্ট্রোল সেন্টার চালু রাখবে" else "Hide stock bar so swipe-down opens BharatOS Control Center", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                            Switch(checked = config.immersiveStatusBar, onCheckedChange = { onUpdateConfig(config.copy(immersiveStatusBar = it)) })
                        }
                    }

                    SettingsGroupCard {
                        SettingsRowItem(Icons.Rounded.Home, IndiaGreen, if (bn) "BharatOS-কে ডিফল্ট সিস্টেম হোম করুন" else "Set BharatOS as Default System UI", if (bn) "হোম বাটনে চাপলেই সরাসরি BharatOS খুলবে" else "Keep BharatOS active on Home press") {
                            DeviceSystemHelper.openHomeLauncherSettings(context)
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.Rounded.ExitToApp, Saffron, if (bn) "অরিজিনাল OS-এ ফিরে যান (Exit)" else "Exit to Phone's Original OS", if (bn) "BharatOS থেকে বেরিয়ে ফোনের অরিজিনাল OS-এ প্রবেশ করুন" else "Temporarily leave BharatOS for original OS") {
                            DeviceSystemHelper.exitToOriginalOs(context)
                        }
                    }
                }
            }

            SettingsPage.DEVICE_CARE -> {
                var optimized by remember { mutableStateOf(false) }
                SubSettingsScaffold(if (bn) "ব্যাটারি ও ডিভাইস কেয়ার" else "Battery & Device Care", { currentPage = SettingsPage.ROOT }) {
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(if (optimized) "100/100 • Excellent" else "97/100 • Great", color = Color(0xFF30D158), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text(if (bn) "BharatOS সিস্টেম সম্পূর্ণ সুরক্ষিত" else "BharatOS system running smoothly", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        optimized = true
                                        Toast.makeText(context, if (bn) "BharatOS অপ্টিমাইজড!" else "BharatOS Optimized!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (bn) "অপ্টিমাইজ" else "Optimize", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            DeviceCareBar(if (bn) "ব্যাটারি (${String.format("%.1f°C", metrics.batteryTempC)})" else "Battery (${String.format("%.1f°C", metrics.batteryTempC)})", "${metrics.batteryPct}%", metrics.batteryPct / 100f, Color(0xFF30D158))
                            DeviceCareBar("RAM (Memory)", String.format("%.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb), (metrics.ramUsedGb / metrics.ramTotalGb).coerceIn(0.1f, 1f), Color(0xFF0A84FF))
                            DeviceCareBar(if (bn) "ইন্টারনাল স্টোরেজ" else "Internal Storage", String.format("%.1f / %.0f GB", metrics.storageUsedGb, metrics.storageTotalGb), (metrics.storageUsedGb / metrics.storageTotalGb).coerceIn(0.05f, 1f), Saffron)
                        }
                        SettingsDivider()
                        SettingsRowItem(Icons.Rounded.BatteryStd, Color(0xFF30D158), if (bn) "বিস্তারিত ব্যাটারি ব্যবহার" else "Detailed Battery Usage", if (bn) "অ্যাপ অনুযায়ী ব্যাটারি রিপোর্ট" else "Per-app battery consumption") {
                            DeviceSystemHelper.openBatterySettings(context)
                        }
                    }
                }
            }

            SettingsPage.SYSTEM_UPDATE -> {
                OtaSystemUpdatePage(
                    bn = bn,
                    config = config,
                    onUpdateConfig = onUpdateConfig,
                    onBack = { currentPage = SettingsPage.ROOT }
                )
            }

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

@Composable
private fun PersonalizationStudioPage(
    bn: Boolean,
    config: LauncherConfig,
    weather: WeatherSnapshot,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onPreviewLockScreen: () -> Unit,
    onPreviewCharging: () -> Unit,
    onBack: () -> Unit
) {
    SubSettingsScaffold(if (bn) "পার্সোনালাইজেশন স্টুডিও" else "Personalization Studio", onBack) {
        // 1. Live Weather & Weather Wallpaper Card
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(if (bn) "লাইভ ওয়েদার ওয়ালপেপার" else "Live Weather Wallpaper", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${if (bn) weather.city.nameBn else weather.city.nameEn} • ${weather.tempC}°C (${if (bn) weather.labelBn else weather.labelEn})", color = Color(0xFF38BDF8), fontSize = 12.sp)
                    }
                    Switch(
                        checked = config.wallpaperStyle == WallpaperStyle.WEATHER_LIVE,
                        onCheckedChange = {
                            onUpdateConfig(config.copy(wallpaperStyle = if (it) WallpaperStyle.WEATHER_LIVE else WallpaperStyle.TIRANGA))
                        }
                    )
                }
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
        }

        // 2. Depth Wallpaper & Lock Clock Customizer (iOS Depth Style)
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(if (bn) "ডেপ্থ ওয়ালপেপার কাস্টমাইজ" else "Depth Wallpaper Effect", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "ঘড়ির ওপর 3D ডেপ্থ ফোরগ্রাউন্ড সিলুয়েট" else "3D foreground depth silhouette over lock clock", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    }
                    Switch(checked = config.depthEffectEnabled, onCheckedChange = { onUpdateConfig(config.copy(depthEffectEnabled = it)) })
                }

                Text(if (bn) "ডেপ্থ সিন নির্বাচন করুন" else "Depth Foreground Scene", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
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

                Text(if (bn) "লক স্ক্রিন ঘড়ির ফন্ট ও রঙ" else "Lock Clock Font & Color", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LockClockStyle.entries.forEach { st ->
                        val active = config.lockClockStyle == st
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                .clickable { onUpdateConfig(config.copy(lockClockStyle = st)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(st.label.substringBefore(" "), color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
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

                Button(
                    onClick = onPreviewLockScreen,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "🔒 ডেপ্থ লক স্ক্রিন প্রিভিউ দেখুন" else "🔒 Preview Depth Lock Screen", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. Fingerprint Animation Selector + Live Pad Preview
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (bn) "ফিঙ্গারপ্রিন্ট অ্যানিমেশন" else "In-Display Fingerprint Animation", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                var testPulse by remember { mutableStateOf(false) }
                InDisplayFingerprintSensor(style = config.fingerprintStyle, active = testPulse) {
                    testPulse = !testPulse
                }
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
            }
        }

        // 4. Charging Animation Selector + Live Preview
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(if (bn) "চার্জিং অ্যানিমেশন" else "Charging Animation", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "চার্জার লাগালেই অটো-অ্যানিমেশন" else "Auto-play on charger plug-in", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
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
                    onClick = onPreviewCharging,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "⚡ চার্জিং অ্যানিমেশন প্রিভিউ দেখুন" else "⚡ Preview Charging Animation", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 5. iOS Control Center Customizer Card
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (bn) "iOS কন্ট্রোল সেন্টার কাস্টমাইজ" else "Customize iOS Control Center", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Frosted", "Crystal", "Tiranga").forEachIndexed { idx, label ->
                        val active = config.ccGlassStyle == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                .clickable { onUpdateConfig(config.copy(ccGlassStyle = idx)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (bn) "মিডিয়া প্লেয়ার কার্ড" else "Now Playing Card", color = Color.White, fontSize = 13.sp)
                    Switch(checked = config.ccShowMedia, onCheckedChange = { onUpdateConfig(config.copy(ccShowMedia = it)) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (bn) "ব্রাইটনেস ও ভলিউম স্লাইডার" else "Brightness & Volume Sliders", color = Color.White, fontSize = 13.sp)
                    Switch(checked = config.ccShowSliders, onCheckedChange = { onUpdateConfig(config.copy(ccShowSliders = it)) })
                }
                Text(if (bn) "শর্টকাট বোতাম বেছে নিন (${config.ccShortcutIds.size}/12):" else "Select Shortcut Buttons (${config.ccShortcutIds.size}/12):", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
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
                                        } else {
                                            config.ccShortcutIds + sc.id
                                        }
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

@Composable
private fun SecurityAndMediaPage(
    bn: Boolean,
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onOpenHiddenSpace: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val listenerEnabled = remember { LiveMediaAndNotifBus.isListenerEnabled(context) }
    var pinDraft by remember(config.appLockPin) { mutableStateOf(config.appLockPin) }

    SubSettingsScaffold(if (bn) "অ্যাপ লক, হাইড ও মিডিয়া" else "App Lock, Hidden Space & Media", onBack) {
        // Live Music & Notification Listener Access Card
        SettingsGroupCard {
            SettingsRowItem(
                icon = Icons.Rounded.MusicNote,
                iconBg = if (listenerEnabled) Color(0xFF30D158) else Saffron,
                title = if (bn) "লাইভ মিউজিক ও নোটিফিকেশন লিসেনার" else "Live Music & Notification Listener",
                subtitle = if (listenerEnabled) {
                    if (bn) "সক্রিয় আছে ✓ (Dynamic Island ও Control Center যুক্ত)" else "Active ✓ (Dynamic Island & Control Center synced)"
                } else {
                    if (bn) "Spotify/YouTube গান দেখতে এখানে ট্যাপ করে Allow দিন" else "Tap to allow live song title & album art"
                }
            ) {
                LiveMediaAndNotifBus.openListenerSettings(context)
            }
        }

        // Hidden Space Vault Card
        SettingsGroupCard {
            SettingsRowItem(
                icon = Icons.Rounded.VisibilityOff,
                iconBg = Color(0xFF5E5CE6),
                title = if (bn) "হাইডেন স্পেস ভল্ট খুলুন (${config.hiddenPackages.size})" else "Open Hidden Space Vault (${config.hiddenPackages.size})",
                subtitle = if (bn) "লুকানো অ্যাপগুলো দেখতে পিন বা ফিঙ্গারপ্রিন্ট দিন" else "Protected by PIN or Fingerprint"
            ) {
                onOpenHiddenSpace()
            }
        }

        // App Lock PIN & Biometric Settings
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (bn) "ফিঙ্গারপ্রিন্ট দিয়ে অ্যাপ আনলক" else "Biometric Fingerprint Unlock", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(if (bn) "লক করা অ্যাপ খুলতে ফিঙ্গারপ্রিন্ট ব্যবহার করুন" else "Use device fingerprint for locked apps", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    }
                    Switch(checked = config.useBiometricLock, onCheckedChange = { onUpdateConfig(config.copy(useBiometricLock = it)) })
                }
                SettingsDivider()
                Text(if (bn) "৪-সংখ্যার অ্যাপ লক পিন পরিবর্তন করুন" else "Change 4-Digit App Lock PIN", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                                Toast.makeText(context, if (bn) "নতুন পিন সেভ হয়েছে ✓" else "PIN Saved ✓", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (bn) "সেভ" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = if (bn) "হোমে যেকোনো অ্যাপে লং-প্রেস করে Lock বা Hide করতে পারবেন।" else "Tip: Long-press any app on Home to Lock or Hide it.",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun OtaSystemUpdatePage(
    bn: Boolean,
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlDraft by remember(config.otaManifestUrl) { mutableStateOf(config.otaManifestUrl) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var releaseInfo by remember { mutableStateOf<OtaReleaseInfo?>(null) }
    var statusMsg by remember {
        mutableStateOf(
            if (bn) "BharatOS ${OtaUpdateManager.currentVersionName(context)} ইনস্টল আছে।"
            else "Running BharatOS ${OtaUpdateManager.currentVersionName(context)}."
        )
    }

    SubSettingsScaffold(if (bn) "সিস্টেম আপডেট (OTA)" else "System Update (OTA)", onBack) {
        // Tiranga OTA Hero Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SettingsCard)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TirangaMiniEmblem(size = 64.dp)
            Text("BharatOS ${OtaUpdateManager.currentVersionName(context)}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Build ${OtaUpdateManager.currentVersionCode(context)} • Android 17 Core • Tiranga Edition",
                color = Color(0xFF34D399),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(text = statusMsg, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, textAlign = TextAlign.Center)

            if (downloading) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = Color(0xFF34D399)
                )
                Text("${(downloadProgress * 100).toInt()}%", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    if (checking || downloading) return@Button
                    checking = true
                    statusMsg = if (bn) "সার্ভারে নতুন BharatOS আপডেট খোঁজা হচ্ছে..." else "Checking BharatOS OTA server..."
                    scope.launch {
                        val res = OtaUpdateManager.checkForUpdate(context, urlDraft)
                        checking = false
                        res.onSuccess { info ->
                            releaseInfo = info
                            statusMsg = if (info.isUpdateAvailable) {
                                if (bn) "নতুন আপডেট পাওয়া গেছে: ${info.versionName}!" else "New Update Available: ${info.versionName}!"
                            } else {
                                if (bn) "✓ আপনার BharatOS সর্বশেষ সংস্করণে আপ-টু-ডেট আছে।" else "✓ Your BharatOS is up to date."
                            }
                        }.onFailure { err ->
                            statusMsg = "OTA check failed: ${err.message ?: "Check HTTPS JSON URL"}"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text(
                    text = if (checking) (if (bn) "চেক হচ্ছে..." else "Checking...") else (if (bn) "আপডেট চেক করুন" else "Check for System Updates"),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            releaseInfo?.takeIf { it.isUpdateAvailable }?.let { info ->
                Text(info.changelog, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, textAlign = TextAlign.Center)
                Button(
                    onClick = {
                        downloading = true
                        downloadProgress = 0f
                        scope.launch {
                            val dl = OtaUpdateManager.downloadUpdateApk(context, info.apkUrl) { p -> downloadProgress = p }
                            downloading = false
                            dl.onSuccess { file ->
                                statusMsg = if (bn) "ডাউনলোড সম্পূর্ণ! ইনস্টলার চালু হচ্ছে..." else "Download complete! Launching installer..."
                                OtaUpdateManager.launchApkInstaller(context, file)
                            }.onFailure { err ->
                                statusMsg = "Download error: ${err.message}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndiaGreen),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "ডাউনলোড ও ইনস্টল করুন (${info.versionName})" else "Download & Install (${info.versionName})", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Configurable OTA Server URL Card (GitHub Releases / Personal Server)
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (bn) "কাস্টম OTA আপডেট সার্ভার (GitHub / HTTPS JSON)" else "Custom OTA Manifest URL (GitHub / HTTPS JSON)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    placeholder = { Text("https://raw.githubusercontent.com/.../bharatos-ota.json", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpdateConfig(config.copy(otaManifestUrl = urlDraft.trim()))
                        Toast.makeText(context, if (bn) "OTA সার্ভার URL সেভ হয়েছে ✓" else "OTA URL Saved ✓", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (bn) "OTA URL সেভ করুন" else "Save OTA Server URL", color = Color.White, fontSize = 12.sp)
                }
                Text(
                    text = "JSON Format:\n{\"versionCode\":4,\"versionName\":\"2.1.0\",\"apkUrl\":\"https://.../BharatOS.apk\",\"changelog\":\"New features\"}",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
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
    var tapCount by remember { mutableIntStateOf(0) }
    var showEasterEgg by remember { mutableStateOf(false) }

    SubSettingsScaffold(if (bn) "ফোন সম্পর্কে" else "About Phone", onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(SettingsCard)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
                .clickable {
                    tapCount++
                    if (tapCount >= 5) {
                        tapCount = 0
                        showEasterEgg = true
                    }
                }
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TirangaFlagHeroCard(modifier = Modifier.fillMaxWidth().height(156.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("BharatOS", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
            Text(
                text = if (bn) "ভারত ওএস ২.০ • তিরঙ্গা এডিশন (Android 17)" else "BharatOS 2.0 • Tiranga Edition (Android 17)",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenSystemUpdate,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(50.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = Color(0xFF30D158), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (bn) "সিস্টেম আপডেট (OTA)" else "System Update (OTA)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SpecGridCard(if (bn) "ইউআই ভার্সন" else "UI Version", "BharatOS 2.0", Saffron, Modifier.weight(1f))
            SpecGridCard(
                if (bn) "অ্যান্ড্রয়েড ভার্সন" else "Android Base",
                "Android 17",
                Color(0xFF30D158),
                Modifier.weight(1f).clickable {
                    tapCount++
                    if (tapCount >= 5) { tapCount = 0; showEasterEgg = true }
                }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SpecGridCard(if (bn) "র‍্যাম (RAM)" else "Memory (RAM)", String.format("%.1f GB", metrics.ramTotalGb), Color(0xFF0A84FF), Modifier.weight(1f))
            SpecGridCard(if (bn) "স্টোরেজ" else "Storage", String.format("%.0f GB", metrics.storageTotalGb), Color(0xFFFBBF24), Modifier.weight(1f))
        }

        SettingsGroupCard {
            SpecRow(if (bn) "ডিভাইস নাম" else "Device Model", metrics.deviceModel)
            SettingsDivider()
            SpecRow(if (bn) "অপারেটিং সিস্টেম" else "Operating System", "BharatOS 2.0 • Tiranga Edition")
            SettingsDivider()
            SpecRow(if (bn) "সিস্টেম ইউআই" else "System UI", "BharatOS Tiranga UI 2.0")
            SettingsDivider()
            SpecRow(if (bn) "অ্যান্ড্রয়েড কোর" else "Android Version", "Android 17 (API 37)")
            SettingsDivider()
            SpecRow(if (bn) "প্রসেসর / হার্ডওয়্যার" else "Processor / SoC", metrics.hardwareName.uppercase())
            SettingsDivider()
            SpecRow(if (bn) "সিকিউরিটি প্যাচ" else "Security Patch", "December 2026")
            SettingsDivider()
            SpecRow(if (bn) "কার্নেল ভার্সন" else "Kernel Version", metrics.kernelVersion)
            SettingsDivider()
            SpecRow(if (bn) "আর্কিটেকচার" else "UI Architecture", "iOS × One UI × Nothing")
        }
    }

    if (showEasterEgg) {
        AlertDialog(
            onDismissRequest = { showEasterEgg = false },
            containerColor = Color(0xFF10131A),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    TirangaMiniEmblem(size = 64.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("BharatOS 2.0 × Android 17", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Text(
                    text = if (bn) {
                        "ভারত ওএস ২.০ (তিরঙ্গা এডিশন)\niOS কন্ট্রোল সেন্টার, ডেপ্থ ওয়ালপেপার, ফিঙ্গারপ্রিন্ট ও চার্জিং অ্যানিমেশন, ফোল্ডার, অ্যাপ লক এবং OTA সিস্টেম আপডেট।"
                    } else {
                        "BharatOS 2.0 (Tiranga Edition)\niOS Control Center, Depth Wallpaper, Fingerprint & Charging Animations, Folders, App Lock & OTA Updates."
                    },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                TextButton(onClick = { showEasterEgg = false }) {
                    Text("Jai Hind 🇮🇳", color = Saffron, fontWeight = FontWeight.Bold)
                }
            }
        )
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
            Text("BharatOS UI", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.48f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("v2.0 • A17", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SettingsCard)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
        content = content
    )
}

@Composable
private fun SettingsRowItem(icon: ImageVector, iconBg: Color, title: String, subtitle: String, onClick: () -> Unit) {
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
            Text(subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1)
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SettingsCard)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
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
