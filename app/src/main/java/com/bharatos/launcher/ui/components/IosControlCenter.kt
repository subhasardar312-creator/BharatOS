package com.bharatos.launcher.ui.components

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.controlcenter.BharatTileStatus
import com.bharatos.launcher.controlcenter.ControlCenterViewModel
import com.bharatos.launcher.core.hardware.ScreenRecordState
import com.bharatos.launcher.core.hardware.ScreenRecordStatus
import com.bharatos.launcher.data.ControlShortcut
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.OsLookPreset
import com.bharatos.launcher.data.RoutineMode
import com.bharatos.launcher.system.*
import kotlinx.coroutines.delay

private val IosModuleBorder = Color(0x30FFFFFF)
private val IosBlue = Color(0xFF0A84FF)
private val IosGreen = Color(0xFF30D158)
private val IosOrange = Color(0xFFFF9F0A)
private val IosIndigo = Color(0xFF5E5CE6)
private val IosPurple = Color(0xFFBF5AF2)

private enum class CcInlinePopup { NONE, WIFI, BLUETOOTH, TORCH }

@Composable
fun IosControlCenterOverlay(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    liveMedia: LiveMediaState,
    brightnessFraction: Float,
    torchOn: Boolean,
    rotationLocked: Boolean,
    ccViewModel: ControlCenterViewModel? = null,
    screenRecordState: ScreenRecordState = ScreenRecordState(),
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleTorch: () -> Unit,
    onToggleRotationLock: () -> Unit,
    onToggleMono: () -> Unit,
    onCycleFocusMode: () -> Unit,
    onStartQuickTimer: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNativeCamera: () -> Unit = {},
    onOpenNativeCalculator: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onToggleGameMode: () -> Unit = {},
    onOpenRecorder: () -> Unit = {},
    onToggleScreenRecord: () -> Unit = {},
    onSetTorchLevel: (Int) -> Unit = {},
    onToggleAutoBrightness: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onUpdateConfig: (LauncherConfig) -> Unit,
    onRefreshMetrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var volLevel by remember(metrics.volumeFraction) { mutableFloatStateOf(metrics.volumeFraction) }
    var brightLevel by remember(brightnessFraction) { mutableFloatStateOf(brightnessFraction) }
    var editMode by remember { mutableStateOf(false) }
    var inlinePopup by remember { mutableStateOf(CcInlinePopup.NONE) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val ccTiles by (ccViewModel?.tiles ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val ccTileMap = remember(ccTiles) { ccTiles.associateBy { it.id } }
    LaunchedEffect(ccViewModel, torchOn, metrics.isWifiOn, metrics.isBluetoothOn) {
        ccViewModel?.refreshTiles()
    }

    // Live hardware states (100% real reads — no fake virtual overrides!)
    var wifiOn by remember(metrics.isWifiOn) { mutableStateOf(metrics.isWifiOn) }
    var btOn by remember(metrics.isBluetoothOn) { mutableStateOf(metrics.isBluetoothOn) }
    var mobileDataOn by remember { mutableStateOf(BharatSystemBridge.isMobileDataOn(context)) }
    var airplaneOn by remember { mutableStateOf(BharatSystemBridge.isAirplaneOn(context)) }
    var hotspotOn by remember { mutableStateOf(BharatSystemBridge.isHotspotOn(context)) }
    var locationOn by remember { mutableStateOf(BharatSystemBridge.isLocationOn(context)) }
    var powerSaverOn by remember { mutableStateOf(BharatSystemBridge.isPowerSaverOn(context)) }
    var nfcOn by remember { mutableStateOf(BharatSystemBridge.isNfcOn(context)) }
    var dndOn by remember(metrics.isRingerMuted) { mutableStateOf(BharatSystemBridge.isDndOn(context) || metrics.isRingerMuted) }
    var rotLocked by remember(rotationLocked) { mutableStateOf(!BharatSystemBridge.isAutoRotateOn(context)) }
    val screenRecActive = screenRecordState.status == ScreenRecordStatus.RECORDING

    val playing = if (liveMedia.hasActiveSession) liveMedia.isPlaying else metrics.isMusicActive

    LaunchedEffect(screenRecordState.status, screenRecordState.errorMessage, screenRecordState.lastSavedUri) {
        when (screenRecordState.status) {
            ScreenRecordStatus.RECORDING -> feedbackBanner = if (bn) "🔴 সিস্টেম স্ক্রিন রেকর্ডিং চলছে..." else "🔴 MediaProjection Recording Active"
            ScreenRecordStatus.SAVED -> feedbackBanner = if (bn) "✅ ভিডিও সেভ হয়েছে: ${screenRecordState.lastSavedUri?.lastPathSegment ?: "Movies/BharatOS"}" else "✅ Saved MP4: ${screenRecordState.lastSavedUri?.lastPathSegment ?: "Movies/BharatOS"}"
            ScreenRecordStatus.CANCELLED -> feedbackBanner = if (bn) "⚠️ স্ক্রিন রেকর্ডিং কনসেন্ট বাতিল হয়েছে" else "⚠️ Screen Capture Consent Cancelled"
            ScreenRecordStatus.ERROR -> feedbackBanner = if (bn) "❌ ত্রুটি: ${screenRecordState.errorMessage ?: "Recording failed"}" else "❌ Error: ${screenRecordState.errorMessage ?: "Recording failed"}"
            else -> Unit
        }
    }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2300L)
            feedbackBanner = null
        }
    }

    fun showFeedback(msgBn: String, msgEn: String) {
        if (config.hapticFeedbackEnabled) {
            DeviceSystemHelper.vibrateHaptic(context, HybridDesignEngine.hapticMs(config.hapticStrength))
        }
        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
        feedbackBanner = if (bn) msgBn else msgEn
    }

    // Dynamic Card Color & Button Shape from User Customizer
    val cardBg = when (config.ccCardColorIdx) {
        1 -> Color(0x9C11203B) // Ocean Navy
        2 -> Color(0x9627170C) // Tiranga Warm Glass
        3 -> Color(0x940D241C) // Emerald Glass
        4 -> Color(0x661C2029) // Crystal Translucent
        else -> Color(0x8C1C1F26) // Dark Frost
    }

    val tileShape: Shape = when (config.ccButtonShape) {
        1 -> RoundedCornerShape(14.dp) // Rounded Square
        2 -> RoundedCornerShape(50) // Pill
        else -> CircleShape // Circle (for connectivity) / 24dp squircle for grid
    }
    val gridTileShape: Shape = when (config.ccButtonShape) {
        1 -> RoundedCornerShape(14.dp)
        2 -> RoundedCornerShape(38.dp)
        else -> RoundedCornerShape(24.dp)
    }

    // Silky finger-tracking Swipe-Up-to-Home from ANYWHERE inside Control Center!
    val scrollState = rememberScrollState()
    var pullUpOffset by remember { mutableFloatStateOf(0f) }
    val smoothOffsetY by animateFloatAsState(
        targetValue = pullUpOffset,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "cc_swipe_up"
    )
    val ccNestedScroll = remember(scrollState, editMode, inlinePopup) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!editMode && inlinePopup == CcInlinePopup.NONE && available.y < 0f && !scrollState.canScrollForward) {
                    pullUpOffset = (pullUpOffset + available.y).coerceAtMost(0f)
                    if (pullUpOffset < -130f) {
                        pullUpOffset = 0f
                        onDismiss()
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!editMode && inlinePopup == CcInlinePopup.NONE && pullUpOffset < -75f) {
                    pullUpOffset = 0f
                    onDismiss()
                } else {
                    pullUpOffset = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val blurFactor = (config.ccBlurDp / 28f).coerceIn(0.25f, 1f)
    val bgBrush = when (config.ccGlassStyle) {
        1 -> Brush.verticalGradient(listOf(Color(0xFF0E1219).copy(alpha = 0.62f * blurFactor + 0.16f), Color(0xFF0A0D13).copy(alpha = 0.70f * blurFactor + 0.16f)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF26150B).copy(alpha = 0.82f), Color(0xFF0B0F17).copy(alpha = 0.88f), Color(0xFF0A2116).copy(alpha = 0.84f)))
        else -> Brush.verticalGradient(listOf(Color(0xFF0B0E14).copy(alpha = 0.74f + 0.18f * blurFactor), Color(0xFF080A0F).copy(alpha = 0.80f + 0.15f * blurFactor)))
    }

    val activeShortcuts = remember(config.ccShortcutIds) {
        config.ccShortcutIds.mapNotNull { ControlShortcut.fromId(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = smoothOffsetY
                alpha = (1f - (-smoothOffsetY / 520f)).coerceIn(0.45f, 1f)
            }
            .background(bgBrush)
            .nestedScroll(ccNestedScroll)
            .clickable {
                if (inlinePopup != CcInlinePopup.NONE) inlinePopup = CcInlinePopup.NONE
                else if (!editMode) onDismiss()
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = false) {}
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top Bar: Edit + Live Battery + Power/Lock + Settings + Close
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(if (editMode) Color.White else cardBg)
                                .border(1.dp, IosModuleBorder, CircleShape)
                                .clickable { editMode = !editMode }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    if (editMode) Icons.Rounded.Check else Icons.Rounded.Tune,
                                    contentDescription = "Customize",
                                    tint = if (editMode) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (editMode) (if (bn) "সেভ" else "Done") else (if (bn) "এডিট কন্ট্রোল" else "Edit Controls"),
                                    color = if (editMode) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "${metrics.batteryPct}%${if (metrics.isCharging) " ⚡" else ""}",
                            color = if (metrics.isCharging) IosGreen else Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IosTopCircleBtn(Icons.Rounded.PowerSettingsNew, cardBg) {
                            onDismiss()
                            onOpenLockScreen()
                        }
                        IosTopCircleBtn(Icons.Rounded.Settings, cardBg) {
                            onDismiss()
                            onOpenSettings()
                        }
                        IosTopCircleBtn(Icons.Rounded.Close, cardBg) { onDismiss() }
                    }
                }

                // Inline Direct Feedback Pill (shows instant in-place toggle outcome without leaving BharatOS!)
                AnimatedVisibility(visible = feedbackBanner != null, enter = fadeIn(), exit = fadeOut()) {
                    feedbackBanner?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xCC101828))
                                .border(1.dp, Color(0x66FF9933), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = Color(0xFFFF9933), modifier = Modifier.size(16.dp))
                            Text(msg, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // ================= FULL INLINE CONTROL CENTER CUSTOMIZER =================
                AnimatedVisibility(visible = editMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xE0131824))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (bn) "কন্ট্রোল সেন্টার স্টুডিও" else "Control Center Studio",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Button Shape Selector
                        Text(if (bn) "বাটনের আকৃতি (Shape):" else "Button Shape:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                0 to (if (bn) "গোল / iOS" else "Circle"),
                                1 to (if (bn) "চারকোনা" else "Square"),
                                2 to (if (bn) "পিল (Pill)" else "Pill")
                            ).forEach { (shapeIdx, label) ->
                                val active = config.ccButtonShape == shapeIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFFFF9933) else Color.White.copy(alpha = 0.1f))
                                        .clickable { onUpdateConfig(config.copy(ccButtonShape = shapeIdx)) }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Card Color Palette
                        Text(if (bn) "কার্ডের রঙ (Card Theme):" else "Card Color Theme:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Frost", "Navy", "Tiranga", "Emerald", "Crystal").forEachIndexed { idx, label ->
                                val active = config.ccCardColorIdx == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                        .clickable { onUpdateConfig(config.copy(ccCardColorIdx = idx)) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = if (active) Color.Black else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }

                        // Background Blur Strength Slider
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "ব্যাকগ্রাউন্ড ব্লার (${config.ccBlurDp}dp)" else "Backdrop Blur (${config.ccBlurDp}dp)", color = Color.White, fontSize = 11.sp)
                        }
                        Slider(
                            value = config.ccBlurDp.toFloat(),
                            onValueChange = { onUpdateConfig(config.copy(ccBlurDp = it.toInt().coerceIn(0, 28))) },
                            valueRange = 0f..28f,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9933), activeTrackColor = Color(0xFFFF9933))
                        )

                        // Module Switches
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "মিডিয়া প্লেয়ার কার্ড" else "Now Playing Card", color = Color.White, fontSize = 12.sp)
                            Switch(checked = config.ccShowMedia, onCheckedChange = { onUpdateConfig(config.copy(ccShowMedia = it)) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "কানেক্টেড ডিভাইস ও কাস্ট কার্ড" else "Connected Devices & Cast Card", color = Color.White, fontSize = 12.sp)
                            Switch(checked = config.ccShowSmartHome, onCheckedChange = { onUpdateConfig(config.copy(ccShowSmartHome = it)) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "ব্রাইটনেস ও ভলিউম স্লাইডার" else "Brightness & Volume Sliders", color = Color.White, fontSize = 12.sp)
                            Switch(checked = config.ccShowSliders, onCheckedChange = { onUpdateConfig(config.copy(ccShowSliders = it)) })
                        }

                        // Active Shortcuts Reorder Strip
                        Text(
                            text = if (bn) "বোতামের ক্রম বদলান (← / →):" else "Reorder Active Buttons (← / →):",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            activeShortcuts.forEachIndexed { idx, sc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}. ${if (bn) sc.labelBn else sc.labelEn}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "↑",
                                            color = if (idx > 0) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.2f),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable(enabled = idx > 0) {
                                                val list = config.ccShortcutIds.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx - 1, item)
                                                onUpdateConfig(config.copy(ccShortcutIds = list))
                                            }.padding(horizontal = 6.dp)
                                        )
                                        Text(
                                            "↓",
                                            color = if (idx < activeShortcuts.lastIndex) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.2f),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable(enabled = idx < activeShortcuts.lastIndex) {
                                                val list = config.ccShortcutIds.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx + 1, item)
                                                onUpdateConfig(config.copy(ccShortcutIds = list))
                                            }.padding(horizontal = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (bn) "সব ${ControlShortcut.entries.size}টি শর্টকাট যোগ/বাদ দিন:" else "Add / Remove from all ${ControlShortcut.entries.size} shortcuts:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                        ControlShortcut.entries.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { sc ->
                                    val enabled = sc.id in config.ccShortcutIds
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (enabled) IosBlue else Color.White.copy(alpha = 0.1f))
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ================= ROW 1: 2x2 DIRECT IN-PLACE CONNECTIVITY + MEDIA PLAYER =================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(cardBg)
                            .border(1.dp, IosModuleBorder, RoundedCornerShape(30.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            // Airplane Mode (1-Tap In-Place!)
                            IosCircleToggle(
                                icon = Icons.Rounded.AirplanemodeActive,
                                active = airplaneOn,
                                activeColor = IosOrange,
                                shape = tileShape,
                                statusBadge = ccTileMap["airplane"]?.status,
                                onClick = {
                                    val res = BharatSystemBridge.toggleAirplaneInPlace(context)
                                    airplaneOn = res.newState
                                    ccViewModel?.refreshTiles()
                                    showFeedback(res.messageBn, res.messageEn)
                                }
                            )
                            // Mobile Data (1-Tap In-Place, Long-Press = Inline Internet Panel)
                            IosCircleToggle(
                                icon = Icons.Rounded.CellTower,
                                active = mobileDataOn,
                                activeColor = IosGreen,
                                shape = tileShape,
                                statusBadge = ccTileMap["mobile_data"]?.status,
                                onClick = {
                                    val res = BharatSystemBridge.toggleMobileDataInPlace(context)
                                    mobileDataOn = res.newState
                                    ccViewModel?.refreshTiles()
                                    showFeedback(res.messageBn, res.messageEn)
                                },
                                onLongClick = { inlinePopup = CcInlinePopup.WIFI }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            // Wi-Fi (1-Tap Direct, Long-Press = Inline Wi-Fi Network Picker!)
                            IosCircleToggle(
                                icon = Icons.Rounded.Wifi,
                                active = wifiOn,
                                activeColor = IosBlue,
                                shape = tileShape,
                                statusBadge = ccTileMap["wifi"]?.status,
                                onClick = {
                                    val res = BharatSystemBridge.toggleWifiInPlace(context)
                                    wifiOn = res.newState
                                    onRefreshMetrics()
                                    ccViewModel?.refreshTiles()
                                    showFeedback(res.messageBn, res.messageEn)
                                },
                                onLongClick = { inlinePopup = CcInlinePopup.WIFI }
                            )
                            // Bluetooth (1-Tap Direct, Long-Press = Inline Paired BT Devices Picker!)
                            IosCircleToggle(
                                icon = Icons.Rounded.Bluetooth,
                                active = btOn,
                                activeColor = IosBlue,
                                shape = tileShape,
                                statusBadge = ccTileMap["bluetooth"]?.status,
                                onClick = {
                                    val res = BharatSystemBridge.toggleBluetoothInPlace(context)
                                    btOn = res.newState
                                    onRefreshMetrics()
                                    ccViewModel?.refreshTiles()
                                    showFeedback(res.messageBn, res.messageEn)
                                },
                                onLongClick = { inlinePopup = CcInlinePopup.BLUETOOTH }
                            )
                        }
                    }

                    if (config.ccShowMedia) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(166.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(cardBg)
                                .border(1.dp, IosModuleBorder, RoundedCornerShape(30.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                if (liveMedia.albumArt != null) {
                                    Image(
                                        bitmap = liveMedia.albumArt,
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFFD71921), Color(0xFF138808)))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = if (playing) IosGreen else Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = when {
                                        liveMedia.hasActiveSession && liveMedia.title.isNotBlank() -> liveMedia.title
                                        playing -> if (bn) "মিউজিক চলছে" else "Now Playing"
                                        else -> if (bn) "মিডিয়া প্লেয়ার" else "Not Playing"
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = liveMedia.artist.ifBlank { "BharatOS Audio" },
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp).clip(CircleShape).clickable {
                                        if (!LiveMediaAndNotifBus.skipPrevious()) {
                                            DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                        }
                                    }
                                )
                                Icon(
                                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp).clip(CircleShape).clickable {
                                        if (!LiveMediaAndNotifBus.playPause()) {
                                            DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                        }
                                    }
                                )
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp).clip(CircleShape).clickable {
                                        if (!LiveMediaAndNotifBus.skipNext()) {
                                            DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // ================= ROW 2: Rotation/DND + Focus | Vertical Brightness (+Auto-A) & Volume Sliders =================
                if (config.ccShowSliders) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).height(166.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IosSquircleTile(
                                    icon = if (rotLocked) Icons.Rounded.ScreenLockRotation else Icons.Rounded.ScreenRotation,
                                    label = null,
                                    active = rotLocked,
                                    activeColor = Color.White,
                                    activeIconTint = Color(0xFFFF3B30),
                                    cardBg = cardBg,
                                    shape = gridTileShape,
                                    statusBadge = ccTileMap["rotation"]?.status,
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onClick = {
                                        val res = BharatSystemBridge.toggleAutoRotateInPlace(context)
                                        if (res.appliedDirectly) {
                                            rotLocked = !res.newState
                                            onToggleRotationLock()
                                        }
                                        ccViewModel?.refreshTiles()
                                        showFeedback(res.messageBn, res.messageEn)
                                    }
                                )
                                IosSquircleTile(
                                    icon = Icons.Rounded.DoNotDisturbOn,
                                    label = null,
                                    active = dndOn,
                                    activeColor = IosIndigo,
                                    activeIconTint = Color.White,
                                    cardBg = cardBg,
                                    shape = gridTileShape,
                                    statusBadge = ccTileMap["dnd"]?.status,
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onClick = {
                                        val res = BharatSystemBridge.toggleDndInPlace(context)
                                        dndOn = res.newState
                                        onRefreshMetrics()
                                        ccViewModel?.refreshTiles()
                                        showFeedback(res.messageBn, res.messageEn)
                                    }
                                )
                            }

                            // Focus / Routine Mode Pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(gridTileShape)
                                    .background(if (config.routineMode != RoutineMode.NORMAL) Color.White else cardBg)
                                    .border(1.dp, IosModuleBorder, gridTileShape)
                                    .clickable {
                                        onCycleFocusMode()
                                        showFeedback("ফোকাস মোড বদলানো হয়েছে", "Focus Mode Switched")
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (config.routineMode != RoutineMode.NORMAL) IosIndigo else Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = "Focus", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (bn) "ফোকাস" else "Focus",
                                        color = if (config.routineMode != RoutineMode.NORMAL) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = config.routineMode.label,
                                        color = if (config.routineMode != RoutineMode.NORMAL) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.65f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Dual Sliders: Brightness (with Auto-Brightness "A" pill!) + Volume
                        Row(
                            modifier = Modifier.weight(1f).height(166.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                IosVerticalSliderPill(
                                    value = brightLevel,
                                    icon = Icons.Rounded.WbSunny,
                                    contentDescription = "Brightness",
                                    cardBg = cardBg,
                                    modifier = Modifier.fillMaxSize(),
                                    onValueChange = { v ->
                                        brightLevel = v
                                        onBrightnessChange(v)
                                    }
                                )
                                // Auto-Brightness "A" Quick Button at Top of Brightness Slider!
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 8.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (config.autoBrightnessEnabled) IosOrange else Color.Black.copy(alpha = 0.45f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable {
                                            val res = BharatSystemBridge.toggleAutoBrightnessInPlace(context)
                                            onToggleAutoBrightness()
                                            showFeedback(res.messageBn, res.messageEn)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "A",
                                        color = if (config.autoBrightnessEnabled) Color.Black else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            IosVerticalSliderPill(
                                value = volLevel,
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume",
                                cardBg = cardBg,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onValueChange = { v ->
                                    volLevel = v
                                    onVolumeChange(v)
                                }
                            )
                        }
                    }
                }

                // ================= FLASHLIGHT BRIGHTNESS SLIDER (Visible whenever Torch is ON!) =================
                AnimatedVisibility(visible = torchOn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardBg)
                            .border(1.dp, Color(0x66FFCC00), RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.FlashlightOn, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(20.dp))
                        Text(if (bn) "টর্চ আলো" else "Torch", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to (if (bn) "কম" else "Low"), 2 to (if (bn) "মাঝারি" else "Mid"), 3 to (if (bn) "বেশি" else "High")).forEach { (lvl, lbl) ->
                                val sel = config.torchBrightnessLevel == lvl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.12f))
                                        .clickable {
                                            onSetTorchLevel(lvl)
                                            showFeedback("টর্চ লেভেল: $lbl", "Torch Level: $lbl")
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // ================= ROW 3+: ALL 22 CUSTOMIZABLE UTILITY SHORTCUTS (4 per row) =================
                activeShortcuts.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (i in 0 until 4) {
                            val sc = rowItems.getOrNull(i)
                            if (sc == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val isHeritagePreset = config.osLookPreset == OsLookPreset.HERITAGE_1857_DARK ||
                                    config.osLookPreset == OsLookPreset.HERITAGE_1857_LIGHT
                                val style = shortcutVisual(
                                    sc = sc,
                                    torchOn = torchOn,
                                    ringerMuted = dndOn,
                                    hotspotOn = hotspotOn,
                                    powerSaverOn = powerSaverOn,
                                    locationOn = locationOn,
                                    screenRecOn = screenRecActive,
                                    darkModeOn = if (isHeritagePreset) !config.heritageLightMode else (config.nothingMonochrome || config.themeColorSchemeMode == 2),
                                    eyeComfortOn = config.eyeComfortEnabled,
                                    nfcOn = nfcOn,
                                    gameModeOn = config.routineMode == RoutineMode.GAMING,
                                    extraDimOn = config.extraDimEnabled,
                                    readingModeOn = config.displayColorProfile == 2,
                                    highRefreshOn = config.preferredRefreshRateHz != 0 && (config.preferredRefreshRateHz >= 90 || metrics.currentRefreshHz >= 90)
                                )
                                IosSquircleTile(
                                    icon = style.icon,
                                    label = if (bn) sc.labelBn else sc.labelEn,
                                    active = style.active,
                                    activeColor = style.activeColor,
                                    activeIconTint = style.activeTint,
                                    cardBg = cardBg,
                                    shape = gridTileShape,
                                    statusBadge = sc.toCcTileId()?.let { ccTileMap[it]?.status },
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onLongClick = when (sc) {
                                        ControlShortcut.TORCH -> ({ inlinePopup = CcInlinePopup.TORCH })
                                        ControlShortcut.HOTSPOT -> ({ DeviceSystemHelper.openHotspotSettings(context) })
                                        ControlShortcut.LOCATION -> ({ DeviceSystemHelper.openLocationSettings(context) })
                                        ControlShortcut.SCREEN_RECORDER -> ({ onDismiss(); onOpenRecorder() })
                                        else -> null
                                    },
                                    onClick = {
                                        when (sc) {
                                            ControlShortcut.TORCH -> {
                                                onToggleTorch()
                                                ccViewModel?.refreshTiles()
                                                showFeedback(if (!torchOn) "ফ্ল্যাশলাইট চালু" else "ফ্ল্যাশলাইট বন্ধ", if (!torchOn) "Flashlight ON" else "Flashlight OFF")
                                            }
                                            ControlShortcut.TIMER -> { onDismiss(); onStartQuickTimer() }
                                            ControlShortcut.UPI -> { DeviceSystemHelper.launchUpiApp(context) }
                                            ControlShortcut.CAMERA -> {
                                                onDismiss()
                                                if (config.useNativeBharatApps) onOpenNativeCamera() else DeviceSystemHelper.openCamera(context)
                                            }
                                            ControlShortcut.SILENT -> {
                                                val res = BharatSystemBridge.toggleDndInPlace(context)
                                                dndOn = res.newState
                                                onRefreshMetrics()
                                                ccViewModel?.refreshTiles()
                                                showFeedback(res.messageBn, res.messageEn)
                                            }
                                            ControlShortcut.HOTSPOT -> {
                                                val res = BharatSystemBridge.toggleHotspotInPlace(context)
                                                hotspotOn = res.newState
                                                ccViewModel?.refreshTiles()
                                                showFeedback(res.messageBn, res.messageEn)
                                            }
                                            ControlShortcut.BATTERY_SAVER -> {
                                                val res = BharatSystemBridge.togglePowerSaverInPlace(context)
                                                powerSaverOn = res.newState
                                                ccViewModel?.refreshTiles()
                                                showFeedback(res.messageBn, res.messageEn)
                                            }
                                            ControlShortcut.CALCULATOR -> {
                                                onDismiss()
                                                if (config.useNativeBharatApps) onOpenNativeCalculator()
                                                else if (!DeviceSystemHelper.openCalculatorApp(context)) onOpenSpotlight()
                                            }
                                            ControlShortcut.LOCATION -> {
                                                val res = BharatSystemBridge.toggleLocationInPlace(context)
                                                locationOn = res.newState
                                                ccViewModel?.refreshTiles()
                                                showFeedback(res.messageBn, res.messageEn)
                                            }
                                            ControlShortcut.CAST -> {
                                                showFeedback("স্ক্রিন কাস্ট ডিসপ্লে খুঁজছে...", "Scanning wireless displays...")
                                                DeviceSystemHelper.openCastSettings(context)
                                            }
                                            ControlShortcut.SCREEN_RECORDER -> {
                                                val wasRecording = screenRecActive
                                                onToggleScreenRecord()
                                                ccViewModel?.refreshTiles()
                                                showFeedback(
                                                    if (!wasRecording) "🔴 স্ক্রিন রেকর্ডিং কনসেন্ট চাওয়া হচ্ছে..." else "⏹️ স্ক্রিন রেকর্ডিং বন্ধ হচ্ছে...",
                                                    if (!wasRecording) "🔴 Requesting Screen Capture Consent..." else "⏹️ Stopping Screen Recording..."
                                                )
                                            }
                                            ControlShortcut.SCREENSHOT -> {
                                                onDismiss()
                                                onTakeScreenshot()
                                            }
                                            ControlShortcut.DARK_MODE -> {
                                                if (isHeritagePreset) {
                                                    val nextLight = !config.heritageLightMode
                                                    onUpdateConfig(
                                                        config.copy(
                                                            heritageLightMode = nextLight,
                                                            osLookPreset = if (nextLight) OsLookPreset.HERITAGE_1857_LIGHT else OsLookPreset.HERITAGE_1857_DARK
                                                        )
                                                    )
                                                    showFeedback(
                                                        if (nextLight) "📜 ১৮৫৭ হেরিটেজ লাইট মোড চালু" else "🔥 ১৮৫৭ হেরিটেজ ডার্ক মোড চালু",
                                                        if (nextLight) "📜 1857 Heritage Light Mode ON" else "🔥 1857 Heritage Dark Mode ON"
                                                    )
                                                } else {
                                                    onToggleMono()
                                                    showFeedback(
                                                        if (!config.nothingMonochrome) "মনোক্রোম / ডার্ক থিম ON" else "কালার থিম ON",
                                                        if (!config.nothingMonochrome) "Dark / Monochrome ON" else "Color Theme ON"
                                                    )
                                                }
                                            }
                                            ControlShortcut.EYE_COMFORT -> {
                                                val next = !config.eyeComfortEnabled
                                                onUpdateConfig(config.copy(eyeComfortEnabled = next))
                                                showFeedback(if (next) "আই কমফোর্ট (ব্লু-লাইট ফিল্টার) ON" else "আই কমফোর্ট OFF", if (next) "Eye Comfort ON" else "Eye Comfort OFF")
                                            }
                                            ControlShortcut.EXTRA_DIM -> {
                                                val next = !config.extraDimEnabled
                                                onUpdateConfig(config.copy(extraDimEnabled = next))
                                                showFeedback(
                                                    if (next) "🌙 এক্সট্রা ডিম (নাইট স্ক্রিন ডিমার) ON" else "☀️ এক্সট্রা ডিম OFF",
                                                    if (next) "🌙 Extra Dim Screen Filter ON" else "☀️ Extra Dim OFF"
                                                )
                                            }
                                            ControlShortcut.NFC -> {
                                                val res = BharatSystemBridge.toggleNfcInPlace(context)
                                                nfcOn = res.newState
                                                ccViewModel?.refreshTiles()
                                                showFeedback(res.messageBn, res.messageEn)
                                            }
                                            ControlShortcut.GAME_MODE -> {
                                                onToggleGameMode()
                                                showFeedback("🎮 Bharat গেম মোড টগল হয়েছে", "🎮 Bharat Game Mode Toggled")
                                            }
                                            ControlShortcut.QR_SCANNER -> {
                                                showFeedback("📷 QR কোড স্ক্যানার চালু হচ্ছে...", "📷 Opening Bharat QR Scanner...")
                                                onDismiss()
                                                onOpenNativeCamera()
                                            }
                                            ControlShortcut.BATTERY_SHARE -> {
                                                ccViewModel?.refreshTiles()
                                                showFeedback(
                                                    "ব্যাটারি শেয়ার আনঅ্যাভেইলেবল (OEM হার্ডওয়্যার ও প্রিভিলেজড HAL প্রয়োজন)",
                                                    "Wireless Battery Share unavailable on this device"
                                                )
                                            }
                                            ControlShortcut.RAM_CLEANER -> {
                                                val freedKb = BharatSystemBridge.cleanJunkCacheKb(context)
                                                onRefreshMetrics()
                                                showFeedback(
                                                    if (freedKb > 0) "🚀 ${freedKb} KB ক্যাশ ক্লিন হয়েছে!" else "🚀 ক্যাশ পরিষ্কার আছে (0 KB)",
                                                    if (freedKb > 0) "🚀 Freed ${freedKb} KB cache!" else "🚀 Cache already clean (0 KB)"
                                                )
                                            }
                                            ControlShortcut.VPN -> {
                                                onDismiss()
                                                DeviceSystemHelper.openVpnSettings(context)
                                            }
                                            ControlShortcut.PRIVATE_DNS -> {
                                                onDismiss()
                                                DeviceSystemHelper.openPrivateDnsSettings(context)
                                            }
                                            ControlShortcut.READING_MODE -> {
                                                val next = if (config.displayColorProfile == 2) 0 else 2
                                                onUpdateConfig(config.copy(displayColorProfile = next))
                                                showFeedback(
                                                    if (next == 2) "📖 রিডিং মোড চালু" else "রিডিং মোড বন্ধ",
                                                    if (next == 2) "📖 Reading Mode ON" else "Reading Mode OFF"
                                                )
                                            }
                                            ControlShortcut.REFRESH_RATE -> {
                                                val rates = (listOf(0) + metrics.supportedRefreshRates).distinct()
                                                val curIdx = rates.indexOf(config.preferredRefreshRateHz).takeIf { it >= 0 } ?: 0
                                                val nextHz = rates[(curIdx + 1) % rates.size]
                                                onUpdateConfig(config.copy(preferredRefreshRateHz = nextHz))
                                                ccViewModel?.refreshTiles()
                                                val label = if (nextHz == 0) "Adaptive" else "${nextHz}Hz"
                                                showFeedback("⚡ ডিসপ্লে: $label", "⚡ Display: $label")
                                            }
                                            ControlShortcut.ACCESSIBILITY -> {
                                                onDismiss()
                                                DeviceSystemHelper.openAccessibilitySystemSettings(context)
                                            }
                                            ControlShortcut.NEARBY_SHARE -> {
                                                onDismiss()
                                                DeviceSystemHelper.openNearbyShare(context)
                                            }
                                            ControlShortcut.AI_ASSISTANT -> {
                                                onDismiss()
                                                onOpenAiAssistant()
                                            }
                                            ControlShortcut.LOCK_SCREEN -> { onDismiss(); onOpenLockScreen() }
                                            ControlShortcut.HIDDEN_VAULT -> { onDismiss(); onOpenHiddenVault() }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // ================= REAL CONNECTED DEVICES, CAST & MEDIA ROUTING CARD =================
                if (config.ccShowSmartHome) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cardBg)
                            .border(1.dp, IosModuleBorder, RoundedCornerShape(26.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.DevicesOther, null, tint = Color(0xFFFF9933), modifier = Modifier.size(16.dp))
                                Text(
                                    if (bn) "কানেক্টেড ডিভাইস ও কাস্ট" else "Connected Devices & Cast",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("System API", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmartHomePill(Icons.AutoMirrored.Rounded.VolumeUp, if (bn) "আউটপুট" else "Audio Out", true, Color(0xFF34D399), Modifier.weight(1f)) {
                                onDismiss(); DeviceSystemHelper.openVolumePanel(context)
                            }
                            SmartHomePill(Icons.Rounded.Cast, if (bn) "কাস্ট" else "Cast", false, Color(0xFF38BDF8), Modifier.weight(1f)) {
                                onDismiss(); DeviceSystemHelper.openCastSettings(context)
                            }
                            SmartHomePill(Icons.Rounded.Share, if (bn) "শেয়ার" else "Nearby", false, Color(0xFFFFD60A), Modifier.weight(1f)) {
                                onDismiss(); DeviceSystemHelper.openNearbyShare(context)
                            }
                            SmartHomePill(Icons.Rounded.Home, "IoT App", false, IosPurple, Modifier.weight(1f)) {
                                val iotPkgs = listOf("com.google.android.apps.chromecast.app", "com.samsung.android.oneconnect", "com.xiaomi.smarthome")
                                val launch = iotPkgs.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
                                if (launch != null) {
                                    onDismiss()
                                    context.startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                } else {
                                    showFeedback("কোনো স্মার্ট হোম অ্যাপ ইনস্টল নেই (Unavailable)", "No Smart Home provider installed (Unavailable)")
                                }
                            }
                        }
                    }
                }
            }

            // Swipe-Up or Tap Home Handle to Close Control Center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -24f) onDismiss()
                        }
                    }
                    .padding(top = 16.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.72f))
                        .clickable { onDismiss() }
                )
            }
        }

        // ================= LONG-PRESS INLINE LIQUID GLASS POPUP MODALS =================
        AnimatedVisibility(
            visible = inlinePopup != CcInlinePopup.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable { inlinePopup = CcInlinePopup.NONE }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xF0121724))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
                        .clickable(enabled = false) {}
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (inlinePopup) {
                        CcInlinePopup.WIFI -> {
                            val networks = remember { BharatSystemBridge.listNearbyWifiNetworks(context) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Wifi, null, tint = IosBlue)
                                    Text(if (bn) "Wi-Fi নেটওয়ার্কসমূহ" else "Wi-Fi Networks", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.clickable { inlinePopup = CcInlinePopup.NONE })
                            }
                            if (networks.isEmpty()) {
                                val hasLoc = BharatSystemBridge.hasFineLocationPermission(context)
                                Text(
                                    text = if (!hasLoc) {
                                        if (bn) "আশেপাশের Wi-Fi স্ক্যান করতে Location পারমিশন প্রয়োজন। নিচে সিস্টেম Wi-Fi শিট খুলুন।"
                                        else "Location permission is required by Android to scan nearby Wi-Fi SSIDs. Use the System Internet Sheet below."
                                    } else {
                                        if (bn) "কোনো Wi-Fi নেটওয়ার্ক পাওয়া যায়নি (বা Wi-Fi বন্ধ আছে)।"
                                        else "No Wi-Fi networks detected (Wi-Fi may be off)."
                                    },
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp
                                )
                            } else {
                                networks.forEach { net ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (net.isConnected) Color(0x330A84FF) else Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                inlinePopup = CcInlinePopup.NONE
                                                DeviceSystemHelper.openInternetPanel(context)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Wifi, null, tint = if (net.isConnected) IosBlue else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                            Column {
                                                Text(net.ssid, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text(
                                                    if (net.isConnected) (if (bn) "কানেক্টেড" else "Connected") else if (net.isSecured) "WPA/WPA2/WPA3" else "Open",
                                                    color = if (net.isConnected) IosGreen else Color.White.copy(alpha = 0.55f),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        Text("▮".repeat(net.signalLevel), color = IosBlue, fontSize = 12.sp)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(IosBlue)
                                    .clickable {
                                        inlinePopup = CcInlinePopup.NONE
                                        DeviceSystemHelper.openInternetPanel(context)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (bn) "সিস্টেম ইন্টারনেট শিট খুলুন" else "Open System Internet Sheet", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        CcInlinePopup.BLUETOOTH -> {
                            val devices = remember { BharatSystemBridge.listPairedBluetoothDevices(context) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Bluetooth, null, tint = IosBlue)
                                    Text(if (bn) "পেয়ার করা ব্লুটুথ ডিভাইস" else "Paired Bluetooth Devices", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.clickable { inlinePopup = CcInlinePopup.NONE })
                            }
                            if (devices.isEmpty()) {
                                Text(
                                    if (bn) "কোনো পেয়ার করা ব্লুটুথ ডিভাইস পাওয়া যায়নি (বা পারমিশন দিন)।" else "No paired Bluetooth devices found yet.",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp
                                )
                            } else {
                                devices.take(6).forEach { dev ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.09f))
                                            .clickable {
                                                inlinePopup = CcInlinePopup.NONE
                                                DeviceSystemHelper.openBluetoothSettings(context)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Headphones, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                            Column {
                                                Text(dev.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text(dev.address, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                        Text(if (bn) "পেয়ার্ড" else "Paired", color = IosGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(IosBlue)
                                    .clickable {
                                        inlinePopup = CcInlinePopup.NONE
                                        DeviceSystemHelper.openBluetoothSettings(context)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (bn) "নতুন ডিভাইস পেয়ার করুন" else "Pair New Bluetooth Device", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        CcInlinePopup.TORCH -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (bn) "🔦 ফ্ল্যাশলাইট ব্রাইটনেস কন্ট্রোল" else "🔦 Flashlight Intensity", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.clickable { inlinePopup = CcInlinePopup.NONE })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to (if (bn) "কম আলো" else "Low"), 2 to (if (bn) "মাঝারি" else "Medium"), 3 to (if (bn) "সর্বোচ্চ" else "Max High")).forEach { (lvl, lbl) ->
                                    val sel = config.torchBrightnessLevel == lvl
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (sel) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.12f))
                                            .clickable {
                                                onSetTorchLevel(lvl)
                                                showFeedback("🔦 টর্চ: $lbl", "🔦 Torch: $lbl")
                                                inlinePopup = CcInlinePopup.NONE
                                            }
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        CcInlinePopup.NONE -> {}
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartHomePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (active) activeColor.copy(alpha = 0.65f) else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = if (active) activeColor else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private data class ShortcutStyle(
    val icon: ImageVector,
    val active: Boolean,
    val activeColor: Color,
    val activeTint: Color
)

private fun shortcutVisual(
    sc: ControlShortcut,
    torchOn: Boolean,
    ringerMuted: Boolean,
    hotspotOn: Boolean,
    powerSaverOn: Boolean,
    locationOn: Boolean,
    screenRecOn: Boolean,
    darkModeOn: Boolean,
    eyeComfortOn: Boolean,
    nfcOn: Boolean,
    gameModeOn: Boolean,
    extraDimOn: Boolean,
    readingModeOn: Boolean,
    highRefreshOn: Boolean
): ShortcutStyle {
    return when (sc) {
        ControlShortcut.TORCH -> ShortcutStyle(Icons.Rounded.FlashlightOn, torchOn, Color.White, IosBlue)
        ControlShortcut.TIMER -> ShortcutStyle(Icons.Rounded.Timer, false, Color.White, Color.Black)
        ControlShortcut.UPI -> ShortcutStyle(Icons.Rounded.CurrencyRupee, false, IosGreen, Color.White)
        ControlShortcut.CAMERA -> ShortcutStyle(Icons.Rounded.CameraAlt, false, Color.White, Color.Black)
        ControlShortcut.SILENT -> ShortcutStyle(
            if (ringerMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.Rounded.NotificationsActive,
            ringerMuted,
            Color(0xFFFF3B30),
            Color.White
        )
        ControlShortcut.HOTSPOT -> ShortcutStyle(Icons.Rounded.WifiTethering, hotspotOn, IosGreen, Color.White)
        ControlShortcut.BATTERY_SAVER -> ShortcutStyle(Icons.Rounded.BatterySaver, powerSaverOn, IosOrange, Color.Black)
        ControlShortcut.CALCULATOR -> ShortcutStyle(Icons.Rounded.Calculate, false, Color.White, Color.Black)
        ControlShortcut.LOCATION -> ShortcutStyle(Icons.Rounded.LocationOn, locationOn, IosBlue, Color.White)
        ControlShortcut.CAST -> ShortcutStyle(Icons.Rounded.Cast, false, IosBlue, Color.White)
        ControlShortcut.SCREEN_RECORDER -> ShortcutStyle(Icons.Rounded.RadioButtonChecked, screenRecOn, Color(0xFFEF4444), Color.White)
        ControlShortcut.SCREENSHOT -> ShortcutStyle(Icons.Rounded.Screenshot, false, Color.White, Color.Black)
        ControlShortcut.DARK_MODE -> ShortcutStyle(Icons.Rounded.DarkMode, darkModeOn, Color(0xFFD4AF37), Color.Black)
        ControlShortcut.EYE_COMFORT -> ShortcutStyle(Icons.Rounded.RemoveRedEye, eyeComfortOn, IosOrange, Color.Black)
        ControlShortcut.EXTRA_DIM -> ShortcutStyle(Icons.Rounded.BrightnessLow, extraDimOn, Color(0xFF8B5CF6), Color.White)
        ControlShortcut.NFC -> ShortcutStyle(Icons.Rounded.Nfc, nfcOn, IosBlue, Color.White)
        ControlShortcut.GAME_MODE -> ShortcutStyle(Icons.Rounded.SportsEsports, gameModeOn, Color(0xFF22C55E), Color.Black)
        ControlShortcut.QR_SCANNER -> ShortcutStyle(Icons.Rounded.QrCodeScanner, false, Color(0xFFD4AF37), Color.Black)
        ControlShortcut.BATTERY_SHARE -> ShortcutStyle(Icons.Rounded.BatteryChargingFull, false, Color(0xFF64748B), Color.White)
        ControlShortcut.RAM_CLEANER -> ShortcutStyle(Icons.Rounded.CleaningServices, false, Color(0xFF38BDF8), Color.Black)
        ControlShortcut.LOCK_SCREEN -> ShortcutStyle(Icons.Rounded.Fingerprint, false, Color.White, Color.Black)
        ControlShortcut.HIDDEN_VAULT -> ShortcutStyle(Icons.Rounded.VisibilityOff, false, IosIndigo, Color.White)
        ControlShortcut.VPN -> ShortcutStyle(Icons.Rounded.VpnKey, false, Color(0xFF8B5CF6), Color.White)
        ControlShortcut.PRIVATE_DNS -> ShortcutStyle(Icons.Rounded.Dns, false, Color(0xFF06B6D4), Color.Black)
        ControlShortcut.READING_MODE -> ShortcutStyle(Icons.AutoMirrored.Rounded.MenuBook, readingModeOn, IosOrange, Color.Black)
        ControlShortcut.REFRESH_RATE -> ShortcutStyle(Icons.Rounded.Speed, highRefreshOn, Color(0xFF34D399), Color.Black)
        ControlShortcut.ACCESSIBILITY -> ShortcutStyle(Icons.Rounded.AccessibilityNew, false, Color(0xFF10B981), Color.Black)
        ControlShortcut.NEARBY_SHARE -> ShortcutStyle(Icons.Rounded.Share, false, Color(0xFFFFD60A), Color.Black)
        ControlShortcut.AI_ASSISTANT -> ShortcutStyle(Icons.Rounded.AutoAwesome, false, Color(0xFF06B6D4), Color.Black)
    }
}

@Composable
private fun IosTopCircleBtn(icon: ImageVector, cardBg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(cardBg)
            .border(1.dp, IosModuleBorder, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun CcStatusBadgePill(status: BharatTileStatus?, modifier: Modifier = Modifier) {
    val labelAndColor = when (status) {
        BharatTileStatus.LOADING -> "..." to Color(0xFF0A84FF)
        BharatTileStatus.PERMISSION_REQUIRED -> "Perm" to Color(0xFFFF9F0A)
        BharatTileStatus.UNAVAILABLE -> "N/A" to Color(0xFF8E8E93)
        BharatTileStatus.ERROR -> "Err" to Color(0xFFFF453A)
        else -> null
    } ?: return
    val (txt, col) = labelAndColor
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(col.copy(alpha = 0.92f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = txt,
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun ControlShortcut.toCcTileId(): String? = when (this) {
    ControlShortcut.TORCH -> "flashlight"
    ControlShortcut.SILENT -> "dnd"
    ControlShortcut.HOTSPOT -> "hotspot"
    ControlShortcut.BATTERY_SAVER -> "battery_saver"
    ControlShortcut.LOCATION -> "location"
    ControlShortcut.SCREEN_RECORDER -> "screen_record"
    ControlShortcut.NFC -> "nfc"
    ControlShortcut.REFRESH_RATE -> "refresh_rate"
    ControlShortcut.BATTERY_SHARE -> "battery_share"
    else -> null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosCircleToggle(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    shape: Shape = CircleShape,
    statusBadge: BharatTileStatus? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "circle_bounce"
    )

    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.14f))
            .combinedClickable(
                interactionSource = src,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        CcStatusBadgePill(
            status = statusBadge,
            modifier = Modifier.align(Alignment.TopEnd).padding(3.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosSquircleTile(
    icon: ImageVector,
    label: String?,
    active: Boolean,
    activeColor: Color = Color.White,
    activeIconTint: Color = Color.Black,
    cardBg: Color,
    shape: Shape = RoundedCornerShape(24.dp),
    statusBadge: BharatTileStatus? = null,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile_bounce"
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (active) activeColor else cardBg)
            .border(1.dp, IosModuleBorder, shape)
            .combinedClickable(
                interactionSource = src,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) activeIconTint else Color.White,
                modifier = Modifier.size(if (label != null) 22.dp else 26.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    color = if (active) activeIconTint else Color.White.copy(alpha = 0.88f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        CcStatusBadgePill(
            status = statusBadge,
            modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)
        )
    }
}

@Composable
private fun IosVerticalSliderPill(
    value: Float,
    icon: ImageVector,
    contentDescription: String,
    cardBg: Color,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val clamped = value.coerceIn(0.05f, 1f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(cardBg)
            .border(1.dp, IosModuleBorder, RoundedCornerShape(26.dp))
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (1f - (offset.y / heightPx)).coerceIn(0.05f, 1f)
                    onValueChange(frac)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val frac = (1f - (change.position.y / heightPx)).coerceIn(0.05f, 1f)
                    onValueChange(frac)
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(clamped)
                .background(Color.White.copy(alpha = 0.92f))
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (clamped > 0.24f) Color(0xFF1C1F26) else Color.White,
            modifier = Modifier.padding(bottom = 16.dp).size(24.dp)
        )
    }
}
