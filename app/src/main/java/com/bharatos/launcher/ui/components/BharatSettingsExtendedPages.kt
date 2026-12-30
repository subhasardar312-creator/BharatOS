package com.bharatos.launcher.ui.components

import android.content.Context
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.Strings
import kotlinx.coroutines.launch

private val ExtGold = Color(0xFFD4AF37)
private val ExtSaffron = Color(0xFFFF9933)
private val ExtGreen = Color(0xFF34D399)

@Composable
internal fun ExtSettingsScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        content()
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ExtCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xD4141822))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun ExtActionRow(title: String, subtitle: String, badge: String = "›", onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Text(badge, color = ExtSaffron, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ExtSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun BharatAudioEqualizerCard(bn: Boolean) {
    val context = LocalContext.current
    var eqEnabled by remember { mutableStateOf(BharatAudioEffectsEngine.isEnabled(context)) }
    var presetIdx by remember { mutableIntStateOf(BharatAudioEffectsEngine.getSelectedPresetIndex(context)) }
    var bass by remember { mutableIntStateOf(BharatAudioEffectsEngine.getBassStrength(context)) }
    val presetNames = remember(BharatAudioEffectsEngine.isAttached) { BharatAudioEffectsEngine.getPresetNames() }
    val bands = remember(BharatAudioEffectsEngine.isAttached, presetIdx) { BharatAudioEffectsEngine.getBands() }

    ExtCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (bn) "হার্ডওয়্যার ইকুয়ালাইজার ও বাস বুস্ট" else "Hardware Equalizer & Bass Boost", color = ExtGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(BharatAudioEffectsEngine.statusMessage, color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp)
            }
            Switch(checked = eqEnabled, onCheckedChange = {
                eqEnabled = it
                BharatAudioEffectsEngine.setEnabled(context, it)
            })
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(presetNames.indices.toList()) { i ->
                val sel = i == presetIdx
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) ExtSaffron else Color.White.copy(alpha = 0.1f))
                        .clickable {
                            presetIdx = i
                            BharatAudioEffectsEngine.selectPreset(context, i)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(presetNames[i], color = if (sel) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (bn) "বাস বুস্ট (Bass Boost)" else "Bass Boost Strength", color = Color.White, fontSize = 12.sp)
            Text("${bass / 10}%", color = ExtGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        Slider(
            value = bass.toFloat(),
            onValueChange = {
                bass = it.toInt()
                BharatAudioEffectsEngine.setBassStrength(context, bass)
            },
            valueRange = 0f..1000f
        )
        if (bands.isNotEmpty()) {
            bands.forEach { b ->
                var lv by remember(b.index, presetIdx) { mutableFloatStateOf(b.levelMb.toFloat()) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${b.centerFreqHz}Hz", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(52.dp))
                    Slider(
                        value = lv,
                        onValueChange = {
                            lv = it
                            BharatAudioEffectsEngine.setBandLevel(b.index, it.toInt().toShort())
                        },
                        valueRange = b.minMb.toFloat()..b.maxMb.toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Text(
                if (bn) "টিপস: লাইভ ব্যান্ড স্লাইডার সক্রিয় করতে Bharat Music-এ একটি গান চালান।"
                else "Tip: Play a song inside Bharat Music to attach live hardware frequency sliders.",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
internal fun ConnectedDevicesSettingsPage(bn: Boolean, metrics: DeviceMetrics, onBack: () -> Unit) {
    val context = LocalContext.current
    val paired = remember { BharatSystemBridge.listPairedBluetoothDevices(context) }
    ExtSettingsScaffold(if (bn) "কানেক্টেড ডিভাইস" else "Connected Devices", onBack) {
        ExtCard {
            Text("Hardware Status", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Bluetooth: ${if (metrics.isBluetoothOn) "ON" else "OFF"} • Paired: ${paired.size}", color = Color.White, fontSize = 12.sp)
            Text("NFC Hardware: ${if (metrics.hasNfcHardware) (if (BharatSystemBridge.isNfcOn(context)) "Available (ON)" else "Available (OFF)") else "Unavailable on this device"}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            ExtActionRow(if (bn) "ব্লুটুথ পেয়ারিং ও ডিভাইস" else "Bluetooth Settings", if (bn) "হেডফোন, ঘড়ি ও স্পিকার" else "Pair earbuds, watches & speakers") { DeviceSystemHelper.openBluetoothSettings(context) }
            ExtActionRow(if (bn) "স্ক্রিন কাস্ট ও মিররিং" else "Screen Cast / Mirroring", "Wireless Display & TV") { DeviceSystemHelper.openCastSettings(context) }
            ExtActionRow(if (bn) "নিয়ারবাই শেয়ার / Quick Share" else "Nearby Device Sharing", "Share files quickly") { DeviceSystemHelper.openNearbyShare(context) }
            ExtActionRow("NFC", if (metrics.hasNfcHardware) "Open NFC Panel" else "Hardware Unavailable") {
                if (metrics.hasNfcHardware) DeviceSystemHelper.openNfcSettings(context)
                else Toast.makeText(context, "NFC hardware unavailable", Toast.LENGTH_SHORT).show()
            }
            ExtActionRow(if (bn) "অডিও আউটপুট সুইচার" else "Audio Output Selector", "Route media to speaker/Bluetooth") { DeviceSystemHelper.openVolumePanel(context) }
        }
    }
}

@Composable
internal fun PrivacyDashboardSettingsPage(bn: Boolean, config: LauncherConfig, metrics: DeviceMetrics, onUpdateConfig: (LauncherConfig) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bridge = remember { BharatSystemBridge.readStatus(context) }
    ExtSettingsScaffold(if (bn) "প্রাইভেসি ড্যাশবোর্ড" else "Privacy Dashboard", onBack) {
        ExtCard {
            ExtSwitchRow(if (bn) "প্রাইভেসি ইন্ডিকেটর ডট" else "Camera/Mic Privacy Dot", if (bn) "মাইক/ক্যামেরা ব্যবহারে সবুজ/কমলা ডট" else "Show live green/orange indicator dot", config.privacyDotEnabled) { onUpdateConfig(config.copy(privacyDotEnabled = it)) }
            ExtSwitchRow(if (bn) "লক স্ক্রিনে মেসেজ লুকান" else "Hide Lock Notification Content", "Mask sensitive previews while locked", config.hideLockNotificationContent) { onUpdateConfig(config.copy(hideLockNotificationContent = it)) }
            Text("Live Mic In Use: ${if (metrics.isMicInUse) "Yes (Active)" else "No"}", color = if (metrics.isMicInUse) ExtSaffron else ExtGreen, fontSize = 12.sp)
            Text("Notification Access: ${if (bridge.notifListenerActive) "Granted ✓" else "Not Granted"}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            Text("Accessibility Service: ${if (bridge.accessibilityActive) "Active ✓" else "Disabled"}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            ExtActionRow(if (bn) "সিস্টেম প্রাইভেসি ও পারমিশন" else "Android Permission Manager", "Camera, Mic, Location & History") { DeviceSystemHelper.openPrivacySettings(context) }
        }
    }
}

@Composable
internal fun StorageSettingsPage(bn: Boolean, metrics: DeviceMetrics, onRefreshMetrics: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var freedMsg by remember { mutableStateOf<String?>(null) }
    ExtSettingsScaffold(if (bn) "স্টোরেজ" else "Storage", onBack) {
        ExtCard {
            Text(String.format("%.1f GB used of %.1f GB", metrics.storageUsedGb, metrics.storageTotalGb), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val frac = if (metrics.storageTotalGb > 0f) (metrics.storageUsedGb / metrics.storageTotalGb).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = ExtSaffron)
            Text(String.format("Free Space: %.1f GB", (metrics.storageTotalGb - metrics.storageUsedGb).coerceAtLeast(0f)), color = ExtGreen, fontSize = 12.sp)
            Button(onClick = {
                val freed = BharatSystemBridge.cleanJunkCacheKb(context)
                onRefreshMetrics()
                freedMsg = if (freed > 0) "✓ Freed $freed KB temp cache" else "Cache already clean (0 KB removed)"
            }, colors = ButtonDefaults.buttonColors(containerColor = ExtSaffron), modifier = Modifier.fillMaxWidth()) {
                Text(freedMsg ?: (if (bn) "অ্যাপ ক্যাশ ক্লিন করুন" else "Clean App Temp Cache"), color = Color.Black, fontWeight = FontWeight.Bold)
            }
            ExtActionRow(if (bn) "সিস্টেম স্টোরেজ বিশ্লেষণ" else "Open System Storage Manager", "Files, Media & App Sizes") { DeviceSystemHelper.openStorageSettings(context) }
        }
    }
}

@Composable
internal fun MemorySettingsPage(bn: Boolean, metrics: DeviceMetrics, onRefreshMetrics: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    ExtSettingsScaffold(if (bn) "মেমোরি (RAM)" else "Memory (RAM)", onBack) {
        ExtCard {
            Text(String.format("%.2f GB used of %.2f GB", metrics.ramUsedGb, metrics.ramTotalGb), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val frac = if (metrics.ramTotalGb > 0f) (metrics.ramUsedGb / metrics.ramTotalGb).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Color(0xFF0A84FF))
            Text("CPU Cores: ${metrics.cpuCores} • ABI: ${metrics.cpuAbi}", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
            Button(onClick = {
                val kb = BharatSystemBridge.cleanJunkCacheKb(context)
                onRefreshMetrics()
                Toast.makeText(context, "GC & Cache trim done (${kb} KB freed)", Toast.LENGTH_SHORT).show()
            }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)), modifier = Modifier.fillMaxWidth()) {
                Text(if (bn) "মেমোরি ট্রিম করুন" else "Trim Memory & Cache", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun PerformanceSettingsPage(bn: Boolean, config: LauncherConfig, metrics: DeviceMetrics, onUpdateConfig: (LauncherConfig) -> Unit, onBack: () -> Unit) {
    ExtSettingsScaffold(if (bn) "পারফরম্যান্স ও থার্মাল" else "Performance & Thermal", onBack) {
        ExtCard {
            Text("Thermal Status: ${metrics.thermalStatusLabel}", color = ExtGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("Display Panel: ${metrics.currentRefreshHz}Hz live / ${metrics.maxSupportedRefreshHz}Hz max", color = Color.White, fontSize = 12.sp)
            Text("Supported Modes: ${metrics.supportedRefreshRates.joinToString(", ") { "${it}Hz" }}", color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
            Text("Note: CPU governor & ZRAM tuning require privileged AOSP kernel access (Unavailable in standard launcher mode).", color = Color(0xFFFCA5A5), fontSize = 10.sp)
            ExtSwitchRow(if (bn) "রিডিউসড মোশন (কম অ্যানিমেশন)" else "Reduced Motion Mode", "Minimizes spring bounce to save GPU & battery", config.reducedMotionEnabled) { onUpdateConfig(config.copy(reducedMotionEnabled = it)) }
            ExtSwitchRow(if (bn) "লাইভ FPS ওভারলে দেখান" else "Show Live Choreographer FPS", "Floating developer frame-rate readout", config.showLiveFpsOverlay) { onUpdateConfig(config.copy(showLiveFpsOverlay = it)) }
        }
    }
}

@Composable
internal fun GamingSettingsPage(bn: Boolean, config: LauncherConfig, allApps: List<InstalledApp>, onUpdateConfig: (LauncherConfig) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var ping by remember { mutableIntStateOf(-2) }
    var appFilter by remember { mutableStateOf("") }
    val bypassOk = remember { BharatSystemBridge.isBypassChargingSupported() }
    val filteredGames = remember(allApps, appFilter) {
        val q = appFilter.trim()
        if (q.isEmpty()) allApps else allApps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }
    LaunchedEffect(Unit) { ping = BharatAudioEffectsEngine.measureNetworkLatencyMs() }

    ExtSettingsScaffold(if (bn) "Bharat গেমিং সেন্টার" else "Bharat Gaming Center", onBack) {
        ExtCard {
            ExtSwitchRow(if (bn) "অটো গেম স্পেস চালু" else "Auto-Launch Game Space HUD", if (bn) "নির্বাচিত গেমে FPS/Ping/Temp ওভারলে খুলবে" else "Opens FPS/Ping/Temp overlay on detected games", config.gameModeAutoEnabled) { onUpdateConfig(config.copy(gameModeAutoEnabled = it)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (bn) "নেটওয়ার্ক ল্যাটেন্সি (Ping):" else "Network Latency Ping:", color = Color.White, fontSize = 12.sp)
                Text(when (ping) { -2 -> "Testing..."; -1 -> "Offline"; else -> "${ping} ms" }, color = ExtGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            Text(
                if (bn) "হার্ডওয়্যার বাইপাস চার্জিং: ${if (bypassOk) "সমর্থিত" else "Unavailable (কার্নেল sysfs/HAL প্রয়োজন)"}"
                else "Hardware Bypass Charging: ${if (bypassOk) "Supported" else "Unavailable (requires kernel sysfs/HAL)"}",
                color = if (bypassOk) ExtGreen else Color(0xFFFCA5A5),
                fontSize = 11.sp
            )
            Button(onClick = { ping = -2; scope.launch { ping = BharatAudioEffectsEngine.measureNetworkLatencyMs() } }, colors = ButtonDefaults.buttonColors(containerColor = ExtSaffron)) {
                Text(if (bn) "পুনরায় Ping পরীক্ষা করুন" else "Re-test Latency Ping", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
        ExtCard {
            Text(if (bn) "গেম লাইব্রেরি (${config.gameModePackages.size}টি নির্বাচিত • মোট ${allApps.size}টি অ্যাপ)" else "Game Library (${config.gameModePackages.size} selected of ${allApps.size})", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                placeholder = { Text(if (bn) "গেম বা অ্যাপ খুঁজুন..." else "Search apps to add as games...", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            filteredGames.forEach { app ->
                val isGame = app.packageName in config.gameModePackages
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(checked = isGame, onCheckedChange = { on ->
                        val next = if (on) config.gameModePackages + app.packageName else config.gameModePackages - app.packageName
                        onUpdateConfig(config.copy(gameModePackages = next))
                    })
                }
            }
        }
    }
}

@Composable
internal fun AccessibilitySettingsPage(bn: Boolean, config: LauncherConfig, onUpdateConfig: (LauncherConfig) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    ExtSettingsScaffold(if (bn) "অ্যাক্সেসিবিলিটি" else "Accessibility", onBack) {
        ExtCard {
            ExtSwitchRow(if (bn) "রিডিউসড মোশন" else "Reduced Motion", if (bn) "ব্যাটারি সাশ্রয়ে হালকা অ্যানিমেশন" else "Smoother low-motion UI transitions", config.reducedMotionEnabled) { onUpdateConfig(config.copy(reducedMotionEnabled = it)) }
            ExtSwitchRow(if (bn) "হাই-কনট্রাস্ট কার্ড বর্ডার" else "High-Contrast Card Borders", if (bn) "গ্লাস কার্ডে উজ্জ্বল ২dp বর্ডার" else "Sharper 2dp high-contrast glass edges", config.highContrastBorders) { onUpdateConfig(config.copy(highContrastBorders = it)) }
            ExtSwitchRow(if (bn) "এক হাতে ব্যবহারের মোড" else "One-Handed Launcher Layout", if (bn) "উপরের আইকন আঙুলের কাছে আনে" else "Brings top controls into thumb reach", config.oneHandedLayout) { onUpdateConfig(config.copy(oneHandedLayout = it)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (bn) "ফন্ট সাইজ স্কেল" else "Large Text Scale", color = Color.White, fontSize = 12.sp)
                Text("${(config.fontSizeScale * 100).toInt()}%", color = ExtSaffron, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            Slider(value = config.fontSizeScale, onValueChange = { onUpdateConfig(config.copy(fontSizeScale = it)) }, valueRange = 0.85f..1.25f)
        }
        ExtCard {
            val accAudit = remember { com.bharatos.launcher.system.accessibility.BharatAccessibilityEngine.inspectSystemAccessibility(context) }
            Text(
                text = "Screen Reader: ${if (accAudit.screenReaderEnabled) "ON" else "OFF"} • Touch Explore: ${if (accAudit.touchExplorationActive) "ON" else "OFF"} • Switch Access: ${if (accAudit.switchAccessDetected) "ON" else "OFF"}",
                color = Color(0xFF38BDF8),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { lvl ->
                    OutlinedButton(
                        onClick = { com.bharatos.launcher.system.accessibility.BharatAccessibilityEngine.triggerCalibratedHaptic(context, lvl) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("H$lvl", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            ExtActionRow(if (bn) "সিস্টেম অ্যাক্সেসিবিলিটি (TalkBack / Zoom)" else "System Accessibility Services", if (bn) "স্ক্রিন রিডার ও সুইচ অ্যাক্সেস" else "Screen Reader, Magnification & Switch Access") { DeviceSystemHelper.openAccessibilitySystemSettings(context) }
            ExtActionRow(if (bn) "ক্যাপশন ও সাবটাইটেল" else "Captions Settings", if (bn) "সিস্টেম লাইভ ক্যাপশন" else "System live captions preferences") { DeviceSystemHelper.openCaptionSettings(context) }
            ExtActionRow("BharatOS Lock Service", if (bn) "ডাবল-ট্যাপ হার্ডওয়্যার স্ক্রিন লক" else "Double-tap hardware screen lock") { BharatLockAccessibilityService.openAccessibilitySettings(context) }
        }
    }
}

@Composable
internal fun LocationSettingsPage(bn: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val enabled = remember { BharatSystemBridge.isLocationOn(context) }
    val hasFine = remember { BharatSystemBridge.hasFineLocationPermission(context) }
    ExtSettingsScaffold(if (bn) "লোকেশন ও GPS" else "Location & GPS", onBack) {
        ExtCard {
            Text(
                if (bn) "সিস্টেম লোকেশন: ${if (enabled) "চালু (ON)" else "বন্ধ (OFF)"}" else "System Location: ${if (enabled) "ON" else "OFF"}",
                color = if (enabled) ExtGreen else ExtSaffron,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (bn) "ফাইন লোকেশন পারমিশন (Wi-Fi স্ক্যান): ${if (hasFine) "অনুমোদিত ✓" else "অনুমোদিত নয়"}" else "Fine Location Permission (Wi-Fi Scan): ${if (hasFine) "Granted ✓" else "Not Granted"}",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp
            )
            ExtActionRow(if (bn) "লোকেশন সেটিংস খুলুন" else "Open Location Settings", if (bn) "GPS একুরেসি ও পারমিশন" else "GPS accuracy & app permissions") { DeviceSystemHelper.openLocationSettings(context) }
        }
    }
}

@Composable
internal fun LanguageSettingsPage(bn: Boolean, config: LauncherConfig, onUpdateConfig: (LauncherConfig) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    ExtSettingsScaffold(if (bn) "ভাষা ও অঞ্চল (১২টি ভাষা)" else "Language & Region (12)", onBack) {
        ExtCard {
            Text(if (bn) "Bharat OS ভাষা নির্বাচন করুন:" else "Select Bharat OS UI Language:", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Strings.SUPPORTED_LANGUAGES.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { opt ->
                        val active = config.language == opt.code
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) ExtSaffron else Color.White.copy(alpha = 0.08f))
                                .clickable { onUpdateConfig(config.copy(language = opt.code)) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(opt.nativeLabel, color = if (active) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${opt.englishLabel} (${opt.code})", color = if (active) Color.Black.copy(0.7f) else Color.White.copy(0.55f), fontSize = 10.sp)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            ExtSwitchRow(if (bn) "২৪-ঘণ্টার ঘড়ি ফরম্যাট" else "24-Hour Clock Format", "Toggle 24h vs 12h AM/PM", config.use24HourClock) { onUpdateConfig(config.copy(use24HourClock = it)) }
            val numPreview = remember(config.language) {
                com.bharatos.launcher.system.i18n.BharatI18nEngine.formatRegionalNumber(1234567L, config.language) +
                    " • " +
                    com.bharatos.launcher.system.i18n.BharatI18nEngine.formatRegionalCurrency(1857.5, config.language)
            }
            Text("Regional Format: $numPreview", color = ExtGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            ExtActionRow(if (bn) "কীবোর্ড (IME) পরিবর্তন করুন" else "Switch Input Keyboard (IME)", if (bn) "ইনস্টলড কীবোর্ড বেছে নিন" else "Select system software or hardware keyboard") {
                com.bharatos.launcher.system.i18n.BharatI18nEngine.openKeyboardPicker(context)
            }
            ExtActionRow(if (bn) "অ্যান্ড্রয়েড সিস্টেম ভাষা" else "Android System Locale Settings", "Change phone-wide OS locale") { DeviceSystemHelper.openLocaleSettings(context) }
        }
    }
}

@Composable
internal fun BackupRestoreSettingsPage(
    bn: Boolean,
    config: LauncherConfig,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestReset: () -> Unit,
    onBack: () -> Unit
) {
    ExtSettingsScaffold(if (bn) "ব্যাকআপ, রিস্টোর ও রিসেট" else "Backup, Restore & Reset", onBack) {
        ExtCard {
            Text(
                text = if (bn) "বর্তমান কনফিগারেশন: ${config.pinnedPackages.size}টি পিন্ড অ্যাপ • ${config.folders.size}টি ফোল্ডার • ${config.homeWidgetIds.size}টি উইজেট (${config.osLookPreset.nameBn})"
                else "Current Snapshot: ${config.pinnedPackages.size} pinned apps • ${config.folders.size} folders • ${config.homeWidgetIds.size} widgets (${config.osLookPreset.nameEn})",
                color = ExtGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            ExtActionRow(if (bn) "ব্যাকআপ এক্সপোর্ট (.bharatos)" else "Export Full Backup (.bharatos)", if (bn) "হোম লেআউট, উইজেট, ফোল্ডার ও সেটিংস সেভ করুন" else "Save home layout, widgets, folders & preferences") { onExport() }
            ExtActionRow(if (bn) "ব্যাকআপ রিস্টোর (.bharatos)" else "Restore from .bharatos Backup", if (bn) "১ ট্যাপে সেভ করা লেআউট ফিরিয়ে আনুন" else "Restore saved layout in 1 tap") { onImport() }
            ExtActionRow(if (bn) "ডিফল্ট সেটিংস রিসেট" else "Reset BharatOS Preferences", if (bn) "Kranti 1857 ডিফল্ট সেটিংসে ফিরে যান" else "Restores Kranti 1857 defaults safely", badge = "!") { onRequestReset() }
        }
    }
}

@Composable
internal fun DeveloperSettingsPage(
    bn: Boolean,
    config: LauncherConfig,
    metrics: DeviceMetrics,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onPreviewBootAnim: () -> Unit,
    onPreviewSetupWizard: () -> Unit,
    onPreviewPostUpdate: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val inv = remember { com.bharatos.launcher.core.hardware.BharatHardwareManager.collectInventory(context) }
    val devConn = remember { com.bharatos.launcher.system.connectivity.BharatDeviceConnectivityEngine.inspectConnectivity(context) }
    ExtSettingsScaffold(if (bn) "ডেভেলপার ও ডায়াগনস্টিক্স" else "Developer & Diagnostics", onBack) {
        ExtCard {
            Text("Runtime, Boot & Compatibility Diagnostics", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Privilege: ${if (metrics.isPrivilegedSystemApp) "System / Privileged" else "Standard User Launcher"}", color = Color.White, fontSize = 12.sp)
            Text("Android: ${metrics.androidRelease} (API ${metrics.androidSdkInt}) • Patch: ${metrics.securityPatch}", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
            Text("A/B Slot: ${inv.bootStatus.activeSlot} • AVB: ${inv.bootStatus.verifiedBootState} • Crypto: ${inv.bootStatus.cryptoEncryptionState}", color = Color(0xFF38BDF8), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("Desktop/Tablet Ready: ${devConn.desktopModeSupported} • ExtDisplays: ${devConn.externalDisplayCount} • Users: ${devConn.userProfilesCount}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            Text("Display Modes: ${metrics.supportedRefreshRates.joinToString("/")}Hz • Active: ${metrics.currentRefreshHz}Hz", color = ExtGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            ExtSwitchRow(if (bn) "লাইভ FPS মিটার ওভারলে" else "Live Choreographer FPS Overlay", "Display real frame rate on Home", config.showLiveFpsOverlay) { onUpdateConfig(config.copy(showLiveFpsOverlay = it)) }
            ExtSwitchRow(if (bn) "রিস্টার্ট বুট অ্যানিমেশন চালু" else "Play Boot Animation on Launch", "Shows Kranti 1857 golden boot splash", config.showBootAnimationOnStart) { onUpdateConfig(config.copy(showBootAnimationOnStart = it)) }
            ExtActionRow("Preview Boot Sequence", "Play glowing gold Bharat OS 3.2 splash") { onPreviewBootAnim() }
            ExtActionRow("Preview Setup Wizard", "Replay Kranti 1857 Setup Wizard") { onPreviewSetupWizard() }
            ExtActionRow("Preview Post-Update Celebration", "Replay update celebration animation") { onPreviewPostUpdate() }
            ExtActionRow("Multi-User & Guest Mode Settings", "Manage secondary users or guest access") {
                com.bharatos.launcher.system.connectivity.BharatDeviceConnectivityEngine.openMultiUserSettings(context)
            }
            ExtActionRow("Android Developer Options", "USB debugging, HWUI, animations") { DeviceSystemHelper.openDeveloperSettings(context) }
        }
        ExtCard {
            val cph = com.bharatos.launcher.core.governance.BharatOsGovernanceEngine.TARGET_CPH2739
            Text("Target Device Matrix: ${cph.marketingName} (${cph.model})", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("✓ SoC: ${cph.verifiedSoc}", color = ExtGreen, fontSize = 11.sp)
            Text("✓ Display: ${cph.verifiedDisplay}", color = ExtGreen, fontSize = 11.sp)
            Text("✓ RAM/ROM: ${cph.verifiedRamStorage} • Battery: ${cph.verifiedBattery}", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
            Text("⚠️ Bootloader: ${cph.bootloaderUnlockStatus}", color = Color(0xFFFCA5A5), fontSize = 11.sp)
            Text("⚠️ Kernel/DT: ${cph.kernelSourceStatus} | ${cph.deviceTreeAndVendorBlobs}", color = Color(0xFFFCA5A5), fontSize = 11.sp)
        }
        ExtCard {
            val catalog = remember { com.bharatos.launcher.core.governance.BharatOsGovernanceEngine.unifiedModuleStatusCatalog() }
            val sbom = remember { com.bharatos.launcher.core.governance.BharatOsGovernanceEngine.SBOM_ENTRIES }
            val privacy = remember { com.bharatos.launcher.core.governance.BharatOsGovernanceEngine.dpdpPrivacySummary() }
            Text("Modules 1–130 Governance & SBOM Audit (${sbom.size} deps)", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(privacy.frameworkName, color = Color(0xFF38BDF8), fontSize = 10.sp)
            catalog.forEach { mod ->
                Text(
                    text = "M${mod.idRange.first}–${mod.idRange.last}: ${mod.title} [${mod.status.label}]",
                    color = if (mod.status == com.bharatos.launcher.core.governance.ModuleDevStatus.BLOCKED) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.82f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        ExtCard {
            val probe = remember { com.bharatos.launcher.core.multidevice.BharatMultiDeviceEngine.inspectRunningAndroidDevice(context) }
            val conflicts = remember { com.bharatos.launcher.core.multidevice.BharatMultiDeviceEngine.CONFLICT_RESOLUTION_LEDGER }
            val devices = remember { com.bharatos.launcher.core.multidevice.BharatMultiDeviceEngine.DEVICE_DATABASE }
            Text("Universal Multi-Device Platform & Conflict Audit", color = ExtGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "Live Host Probe: ${probe.manufacturer} ${probe.model} (${probe.deviceCodename}) • ${probe.detectedPlatform.displayName} • ABI ${probe.primaryAbi} • Android ${probe.androidRelease} (API ${probe.sdkInt})",
                color = Color(0xFF38BDF8),
                fontSize = 10.sp
            )
            Text(
                "Hardware Caps: Camera=${probe.hasCamera} Tel=${probe.hasTelephony} BT=${probe.hasBluetooth} GPS=${probe.hasGps} Bio=${probe.hasFingerprint} NFC=${probe.hasNfc}",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            conflicts.forEach { c ->
                Text("• Resolved [${c.topic}]: ${c.resolvedUniversalRule}", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
            }
            devices.take(3).forEach { d ->
                val gatesTotal = com.bharatos.launcher.core.multidevice.CertificationGateId.entries.size
                Text(
                    "Model ${d.modelCode} (${d.manufacturer}): App=${d.appLayerStatus.label} | ROM=${d.romPortStatus.label} (${d.certifiedGates.size}/$gatesTotal gates)",
                    color = if (d.certifiedGates.isEmpty()) Color(0xFFFCA5A5) else ExtGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
internal fun PasswordsAccountsSettingsPage(
    bn: Boolean,
    onOpenPasswordVault: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val keyStoreOk = remember { BharatEncryptedVault.isEncryptionAvailable() }
    ExtSettingsScaffold(if (bn) "পাসওয়ার্ড ও অ্যাকাউন্টস" else "Passwords & Accounts", onBack) {
        ExtCard {
            Text(
                text = if (bn) "Bharat পাসওয়ার্ড ভল্ট (AndroidKeyStore AES-256)" else "Bharat Password Vault (AES-256-GCM)",
                color = ExtGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (keyStoreOk) "Hardware KeyStore: Active ✓" else "Hardware KeyStore: Unavailable",
                color = if (keyStoreOk) ExtGreen else ExtSaffron,
                fontSize = 12.sp
            )
            ExtActionRow(
                title = if (bn) "Bharat পাসওয়ার্ড ম্যানেজার খুলুন" else "Open Bharat Password Manager",
                subtitle = if (bn) "বায়োমেট্রিক/পিন লকড এনক্রিপ্টেড ভল্ট" else "Biometric/PIN protected encrypted vault"
            ) { onOpenPasswordVault() }
            ExtActionRow(
                title = if (bn) "সিস্টেম অ্যাকাউন্ট ও অটো-সিঙ্ক" else "System Accounts & Auto-Sync",
                subtitle = if (bn) "গুগল ও অন্যান্য অ্যাকাউন্ট ম্যানেজ করুন" else "Manage Google and app sync accounts"
            ) {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_SYNC_SETTINGS)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.onFailure {
                    DeviceSystemHelper.openSystemSettings(context)
                }
            }
        }
    }
}
