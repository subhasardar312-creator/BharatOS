package com.bharatos.launcher.ui.components

import android.media.AudioManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.DeviceSystemHelper
import kotlin.math.roundToInt

enum class MiniWindowMode(val titleBn: String, val titleEn: String, val icon: ImageVector) {
    CALCULATOR("মিনি ক্যালকুলেটর", "Mini Calc", Icons.Rounded.Calculate),
    NOTES("মিনি নোটস", "Mini Notes", Icons.Rounded.EditNote),
    DUAL_WHATSAPP("ডুয়াল WhatsApp", "Dual WhatsApp", Icons.Rounded.Chat),
    DUAL_INSTAGRAM("ডুয়াল Instagram", "Dual Instagram", Icons.Rounded.PhotoCamera),
    TIMER("মিনি টাইমার", "Mini Timer", Icons.Rounded.Timer)
}

/**
 * iOS Card-Style Recent Apps Multitasking Switcher:
 * - Horizontal scrollable glass app cards
 * - Pull DOWN on any card to Lock/Unlock it in RAM (survives Clear All!)
 * - 1-Tap Clear All (RAM Cleaner) + Dual App Cloner + Floating Mini-Window launch!
 */
@Composable
fun RecentsCardStackOverlay(
    recentPackages: List<String>,
    allApps: List<InstalledApp>,
    config: LauncherConfig,
    metrics: DeviceMetrics,
    onLaunchApp: (InstalledApp) -> Unit,
    onToggleLockRecent: (String) -> Unit,
    onClearUnlockedRecents: () -> Unit,
    onOpenMiniWindow: (MiniWindowMode) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val recentApps = remember(recentPackages, allApps) {
        val mapped = recentPackages.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }
        if (mapped.isNotEmpty()) mapped else allApps.take(6)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8060912))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header + Live RAM Meter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .liquidGlass(config, RoundedCornerShape(24.dp))
                    .clickable(enabled = false) {}
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (bn) "রিসেন্ট অ্যাপস (${recentApps.size})" else "Recent Apps (${recentApps.size})",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (bn) "কার্ড নিচে টানলে লক হবে • RAM ${String.format("%.1f/%.0f GB", metrics.ramUsedGb, metrics.ramTotalGb)}"
                        else "Pull card down to Lock • RAM ${String.format("%.1f/%.0f GB", metrics.ramUsedGb, metrics.ramTotalGb)}",
                        color = Color(0xFF34D399),
                        fontSize = 10.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
            }

            // Horizontal iOS-Style App Cards
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(recentApps, key = { it.packageName }) { app ->
                    val isLocked = app.packageName in config.lockedRecentPkgs
                    var dragY by remember { mutableFloatStateOf(0f) }

                    Column(
                        modifier = Modifier
                            .width(228.dp)
                            .height(355.dp)
                            .graphicsLayer { translationY = dragY }
                            .liquidGlass(config, RoundedCornerShape(30.dp), opacityBoost = 0.16f)
                            .pointerInput(app.packageName, isLocked) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragY > 65f) {
                                            onToggleLockRecent(app.packageName)
                                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                            DeviceSystemHelper.vibrateHaptic(context, 18L)
                                        }
                                        dragY = 0f
                                    },
                                    onDragCancel = { dragY = 0f },
                                    onVerticalDrag = { _, amt ->
                                        dragY = (dragY + amt).coerceIn(-40f, 110f)
                                    }
                                )
                            }
                            .clickable {
                                onDismiss()
                                onLaunchApp(app)
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Image(app.icon, null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
                                Text(app.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                onClick = {
                                    onToggleLockRecent(app.packageName)
                                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Lock in RAM",
                                    tint = if (isLocked) Color(0xFFFF9933) else Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Card Preview Center
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 14.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.25f)))),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(app.icon, null, modifier = Modifier.size(68.dp).clip(RoundedCornerShape(18.dp)))
                            Spacer(Modifier.height(10.dp))
                            if (isLocked) {
                                Text(
                                    text = if (bn) "🔒 RAM-এ লক করা আছে" else "🔒 Locked in RAM",
                                    color = Color(0xFFFFB266),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = if (bn) "↓ নিচে টেনে লক করুন" else "↓ Pull down to Lock",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        // Quick Card Actions: Mini Window / Dual Clone
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        onDismiss()
                                        val p = app.packageName.lowercase()
                                        val mode = when {
                                            p.contains("whatsapp") -> MiniWindowMode.DUAL_WHATSAPP
                                            p.contains("instagram") -> MiniWindowMode.DUAL_INSTAGRAM
                                            p.contains("note") -> MiniWindowMode.NOTES
                                            else -> MiniWindowMode.CALCULATOR
                                        }
                                        onOpenMiniWindow(mode)
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (bn) "মিনি উইন্ডো" else "Mini Window", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFF9933).copy(alpha = 0.25f))
                                    .clickable {
                                        onDismiss()
                                        onLaunchApp(app)
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (bn) "খুলুন" else "Open", color = Color(0xFFFFB266), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar: Dual App Clones + 1-Tap Clear All RAM Cleaner!
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .liquidGlass(config, CircleShape)
                            .clickable { onDismiss(); onOpenMiniWindow(MiniWindowMode.DUAL_WHATSAPP) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(if (bn) "💬 ডুয়াল WhatsApp" else "💬 Dual WhatsApp", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .liquidGlass(config, CircleShape)
                            .clickable { onDismiss(); onOpenMiniWindow(MiniWindowMode.DUAL_INSTAGRAM) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(if (bn) "📷 ডুয়াল Instagram" else "📷 Dual Instagram", color = Color(0xFFF472B6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        onClearUnlockedRecents()
                        System.gc()
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        DeviceSystemHelper.vibrateHaptic(context, 22L)
                        Toast.makeText(
                            context,
                            if (bn) "✓ RAM ক্লিন হয়েছে (লক করা অ্যাপ নিরাপদ আছে)" else "✓ RAM Cleaned (Locked apps preserved)",
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = CircleShape,
                    modifier = Modifier.height(46.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (bn) "Clear All (RAM ক্লিনার)" else "Clear All (RAM Boost)", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Draggable Liquid Glass Floating Mini-Window (Picture-in-Picture style):
 * Drag anywhere across screen, collapse into a floating bubble, or use Mini Calc, Mini Notes,
 * Mini Timer, or Sandboxed Dual WhatsApp / Dual Instagram right over BharatOS!
 */
@Composable
fun FloatingMiniWindowOverlay(
    mode: MiniWindowMode?,
    config: LauncherConfig,
    onUpdateNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (mode == null) return
    val bn = config.language == "bn"
    var offsetX by remember { mutableFloatStateOf(36f) }
    var offsetY by remember { mutableFloatStateOf(220f) }
    var minimized by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (minimized) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .size(56.dp)
                    .liquidGlass(config, CircleShape, borderWidth = 1.5.dp, opacityBoost = 0.25f)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .clickable { minimized = false },
                contentAlignment = Alignment.Center
            ) {
                Icon(mode.icon, null, tint = Color(0xFFFF9933), modifier = Modifier.size(26.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .width(292.dp)
                    .height(if (mode == MiniWindowMode.DUAL_WHATSAPP || mode == MiniWindowMode.DUAL_INSTAGRAM) 420.dp else 330.dp)
                    .liquidGlass(config, RoundedCornerShape(26.dp), borderWidth = 1.5.dp, opacityBoost = 0.34f)
                    .padding(12.dp)
            ) {
                // Draggable Top Window Handle Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                                offsetY += dragAmount.y
                            }
                        }
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(mode.icon, null, tint = Color(0xFFFF9933), modifier = Modifier.size(16.dp))
                        Text(if (bn) mode.titleBn else mode.titleEn, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable { minimized = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Minimize, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Box(
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFEF4444).copy(alpha = 0.8f)).clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                when (mode) {
                    MiniWindowMode.CALCULATOR -> MiniCalculatorBody()
                    MiniWindowMode.NOTES -> {
                        var draft by remember(config.quickNote) { mutableStateOf(config.quickNote) }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it; onUpdateNote(it) },
                            placeholder = { Text(if (bn) "এখানে লিখুন..." else "Type quick note...", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    MiniWindowMode.TIMER -> {
                        var sec by remember { mutableIntStateOf(60) }
                        var running by remember { mutableStateOf(false) }
                        LaunchedEffect(running) {
                            while (running && sec > 0) {
                                kotlinx.coroutines.delay(1000L)
                                sec--
                                if (sec == 0) running = false
                            }
                        }
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                            Text(String.format("%02d:%02d", sec / 60, sec % 60), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(60 to "1m", 180 to "3m", 300 to "5m").forEach { (s, l) ->
                                    Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable { sec = s }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text(l, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)), shape = CircleShape) {
                                Text(if (running) "Pause" else "Start", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    MiniWindowMode.DUAL_WHATSAPP, MiniWindowMode.DUAL_INSTAGRAM -> {
                        val url = if (mode == MiniWindowMode.DUAL_WHATSAPP) "https://web.whatsapp.com" else "https://www.instagram.com"
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = WebViewClient()
                                    loadUrl(url)
                                }
                            },
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCalculatorBody() {
    var expr by remember { mutableStateOf("") }
    var res by remember { mutableStateOf("0") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalAlignment = Alignment.End) {
            Text(expr.ifBlank { "0" }, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 1)
            Text(res, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        val rows = listOf(
            listOf("7", "8", "9", "/"),
            listOf("4", "5", "6", "*"),
            listOf("1", "2", "3", "-"),
            listOf("C", "0", "=", "+")
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.forEach { k ->
                        val isOp = k in listOf("/", "*", "-", "+", "=")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (k == "=") Color(0xFFFF9933) else if (isOp) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f))
                                .clickable {
                                    when (k) {
                                        "C" -> { expr = ""; res = "0" }
                                        "=" -> { DeviceSystemHelper.evaluateSimpleMath(expr)?.let { res = it; expr = it } }
                                        else -> {
                                            expr += k
                                            DeviceSystemHelper.evaluateSimpleMath(expr)?.let { res = it }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(k, color = if (k == "=") Color.Black else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Upgraded Translucent Liquid Glass Smart Sidebar (Right Edge Swipe):
 * Quick tools: Full/Partial Screenshot, Screen Recorder, Floating Mini Calc, Live OCR,
 * File Pocket, Clipboard, Alert Slider, Torch (Low/Mid/High), Game Mode, Recents + 5 Favorite Apps!
 */
@Composable
fun SmartSidebarOverlay(
    apps: List<InstalledApp>,
    config: LauncherConfig,
    torchOn: Boolean,
    gameModeActive: Boolean,
    onToggleTorch: () -> Unit,
    onCycleTorchLevel: () -> Unit,
    onTakeScreenshot: () -> Unit,
    onTakePartialScreenshot: () -> Unit,
    onOpenMiniWindow: (MiniWindowMode) -> Unit,
    onOpenFilePocket: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenLiveOcr: () -> Unit,
    onOpenRecents: () -> Unit,
    onToggleGameMode: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var ringerMode by remember { mutableIntStateOf(DeviceSystemHelper.getRingerMode(context)) }
    val favApps = remember(apps, config.sidebarFavoritePkgs) {
        val chosen = config.sidebarFavoritePkgs.mapNotNull { p -> apps.firstOrNull { it.packageName == p } }
        (chosen + apps).distinctBy { it.packageName }.take(5)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(196.dp)
                .fillMaxHeight(0.84f)
                .liquidGlass(config, RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp), opacityBoost = 0.24f)
                .clickable(enabled = false) {}
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (bn) "স্মার্ট সাইডবার" else "Smart Sidebar", color = Color(0xFFFFB266), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(18.dp).clickable { onDismiss() })
                }
            }
            item {
                SidebarToolRow(Icons.Rounded.Screenshot, if (bn) "স্ক্রিনশট" else "Screenshot", false) { onDismiss(); onTakeScreenshot() }
            }
            item {
                SidebarToolRow(Icons.Rounded.Crop, if (bn) "পার্শিয়াল ক্রপ" else "Partial Crop", false) { onDismiss(); onTakePartialScreenshot() }
            }
            item {
                SidebarToolRow(Icons.Rounded.Calculate, if (bn) "ফ্লোটিং ক্যালক" else "Mini Calc", false) { onDismiss(); onOpenMiniWindow(MiniWindowMode.CALCULATOR) }
            }
            item {
                SidebarToolRow(Icons.Rounded.DocumentScanner, if (bn) "লাইভ OCR টেক্সট" else "Live OCR Text", false) { onDismiss(); onOpenLiveOcr() }
            }
            item {
                SidebarToolRow(Icons.Rounded.FolderCopy, if (bn) "ফাইল পকেট" else "File Pocket", false) { onDismiss(); onOpenFilePocket() }
            }
            item {
                SidebarToolRow(Icons.Rounded.ContentPaste, if (bn) "ক্লিপবোর্ড" else "Clipboard", false) { onDismiss(); onOpenClipboard() }
            }
            item {
                SidebarToolRow(Icons.Rounded.ViewCarousel, if (bn) "রিসেন্ট ও ডুয়াল" else "Recents & Dual", false) { onDismiss(); onOpenRecents() }
            }
            item {
                SidebarToolRow(Icons.Rounded.SportsEsports, if (bn) "গেম মোড" else "Game Mode", gameModeActive) { onToggleGameMode() }
            }
            item {
                val lvlText = when (config.torchBrightnessLevel) { 1 -> "Low"; 3 -> "High"; else -> "Mid" }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f)) {
                        SidebarToolRow(Icons.Rounded.FlashlightOn, if (bn) "টর্চ" else "Torch", torchOn) { onToggleTorch() }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFF9933).copy(alpha = 0.25f))
                            .clickable { onCycleTorchLevel() }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lvlText, color = Color(0xFFFFB266), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                val alertLabel = when (ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> if (bn) "সাইলেন্ট" else "Silent"
                    AudioManager.RINGER_MODE_VIBRATE -> if (bn) "ভাইব্রেট" else "Vibrate"
                    else -> if (bn) "রিং" else "Ring"
                }
                SidebarToolRow(
                    if (ringerMode == AudioManager.RINGER_MODE_SILENT) Icons.AutoMirrored.Rounded.VolumeOff else Icons.Rounded.NotificationsActive,
                    alertLabel,
                    ringerMode != AudioManager.RINGER_MODE_NORMAL
                ) {
                    val next = when (ringerMode) {
                        AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                        AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                        else -> AudioManager.RINGER_MODE_NORMAL
                    }
                    DeviceSystemHelper.setRingerModeDirect(context, next)
                    ringerMode = DeviceSystemHelper.getRingerMode(context)
                    BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                }
            }
            item {
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 4.dp))
                Text(if (bn) "পছন্দের ৫টি অ্যাপ" else "5 Favorite Apps", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            items(favApps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss(); onLaunchApp(app) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(app.icon, null, modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)))
                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SidebarToolRow(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Color(0xFFFF9933) else Color.White.copy(alpha = 0.10f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
