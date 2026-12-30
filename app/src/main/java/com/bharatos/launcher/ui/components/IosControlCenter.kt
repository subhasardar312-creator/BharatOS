package com.bharatos.launcher.ui.components

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.geometry.Offset
import com.bharatos.launcher.data.ControlShortcut
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.RoutineMode
import com.bharatos.launcher.system.*

private val IosModuleBg = Color(0x8C1C1F26)
private val IosModuleBorder = Color(0x28FFFFFF)
private val IosBlue = Color(0xFF0A84FF)
private val IosGreen = Color(0xFF30D158)
private val IosOrange = Color(0xFFFF9F0A)
private val IosIndigo = Color(0xFF5E5CE6)

@Composable
fun IosControlCenterOverlay(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    liveMedia: LiveMediaState,
    brightnessFraction: Float,
    torchOn: Boolean,
    rotationLocked: Boolean,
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
    onUpdateConfig: (LauncherConfig) -> Unit,
    onRefreshMetrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var volLevel by remember(metrics.volumeFraction) { mutableFloatStateOf(metrics.volumeFraction) }
    var brightLevel by remember(brightnessFraction) { mutableFloatStateOf(brightnessFraction) }
    var editMode by remember { mutableStateOf(false) }
    val playing = if (liveMedia.hasActiveSession) liveMedia.isPlaying else metrics.isMusicActive

    // Silky finger-tracking Swipe-Up-to-Home from ANYWHERE inside Control Center!
    val scrollState = rememberScrollState()
    var pullUpOffset by remember { mutableFloatStateOf(0f) }
    val smoothOffsetY by animateFloatAsState(
        targetValue = pullUpOffset,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "cc_swipe_up"
    )
    val ccNestedScroll = remember(scrollState, editMode) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!editMode && available.y < 0f && !scrollState.canScrollForward) {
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
                if (!editMode && pullUpOffset < -75f) {
                    pullUpOffset = 0f
                    onDismiss()
                } else {
                    pullUpOffset = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val bgBrush = when (config.ccGlassStyle) {
        1 -> Brush.verticalGradient(listOf(Color(0xB80E1219), Color(0xC80A0D13), Color(0xB811161F)))
        2 -> Brush.verticalGradient(listOf(Color(0xEB26150B), Color(0xF00B0F17), Color(0xEB0A2116)))
        else -> Brush.verticalGradient(listOf(Color(0xE80B0E14), Color(0xF2080A0F), Color(0xEB0E121A)))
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
            .clickable { if (!editMode) onDismiss() }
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // iOS 18 Top Bar: "+" Customize Button (Left) | Status | Power/Lock + Settings + Close (Right)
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
                                .background(if (editMode) Color.White else IosModuleBg)
                                .border(1.dp, IosModuleBorder, CircleShape)
                                .clickable { editMode = !editMode }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    if (editMode) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = "Customize",
                                    tint = if (editMode) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (editMode) (if (bn) "সেভ" else "Done") else (if (bn) "এডিট" else "Edit"),
                                    color = if (editMode) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "${metrics.batteryPct}%${if (metrics.isCharging) " ⚡" else ""}",
                            color = if (metrics.isCharging) IosGreen else Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IosTopCircleBtn(Icons.Rounded.PowerSettingsNew) {
                            onDismiss()
                            onOpenLockScreen()
                        }
                        IosTopCircleBtn(Icons.Rounded.Settings) {
                            onDismiss()
                            onOpenSettings()
                        }
                        IosTopCircleBtn(Icons.Rounded.Close) { onDismiss() }
                    }
                }

                // ================= iOS 18 INLINE CONTROL CENTER CUSTOMIZER =================
                AnimatedVisibility(visible = editMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xD9151923))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(26.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (bn) "কন্ট্রোল সেন্টার কাস্টমাইজ করুন" else "Customize Control Center",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Glass Theme Selector
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Frosted", "Crystal", "Tiranga").forEachIndexed { idx, label ->
                                val active = config.ccGlassStyle == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                                        .clickable { onUpdateConfig(config.copy(ccGlassStyle = idx)) }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Module Switches
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "মিডিয়া প্লেয়ার কার্ড" else "Now Playing Card", color = Color.White, fontSize = 12.sp)
                            Switch(checked = config.ccShowMedia, onCheckedChange = { onUpdateConfig(config.copy(ccShowMedia = it)) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (bn) "ব্রাইটনেস ও ভলিউম স্লাইডার" else "Brightness & Volume Sliders", color = Color.White, fontSize = 12.sp)
                            Switch(checked = config.ccShowSliders, onCheckedChange = { onUpdateConfig(config.copy(ccShowSliders = it)) })
                        }

                        Text(
                            text = if (bn) "শর্টকাট বোতাম যোগ/বাদ দিন (ট্যাপ করুন):" else "Tap shortcuts to Add / Remove:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )

                        // All 12 Shortcut Toggle Chips in 3-column grid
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

                // ================= ROW 1: 2x2 Connectivity (Direct Bluetooth!) + Optional 2x2 Media =================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .liquidGlass(config, RoundedCornerShape(30.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            IosCircleToggle(
                                icon = Icons.Rounded.AirplanemodeActive,
                                active = false,
                                activeColor = IosOrange,
                                onClick = { DeviceSystemHelper.openAirplaneSettings(context) }
                            )
                            IosCircleToggle(
                                icon = Icons.Rounded.CellTower,
                                active = true,
                                activeColor = IosGreen,
                                onClick = { DeviceSystemHelper.openInternetPanel(context) },
                                onLongClick = { DeviceSystemHelper.openMobileDataSettings(context) }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            IosCircleToggle(
                                icon = Icons.Rounded.Wifi,
                                active = metrics.isWifiOn,
                                activeColor = IosBlue,
                                onClick = {
                                    DeviceSystemHelper.toggleWifiDirect(context)
                                    onRefreshMetrics()
                                },
                                onLongClick = { DeviceSystemHelper.openInternetPanel(context) }
                            )
                            // DIRECT BLUETOOTH TOGGLE (Tap = Direct ON/OFF, Long-Press = Bluetooth Settings)
                            IosCircleToggle(
                                icon = Icons.Rounded.Bluetooth,
                                active = metrics.isBluetoothOn,
                                activeColor = IosBlue,
                                onClick = {
                                    DeviceSystemHelper.toggleBluetoothDirect(context)
                                    onRefreshMetrics()
                                },
                                onLongClick = { DeviceSystemHelper.openBluetoothSettings(context) }
                            )
                        }
                    }

                    if (config.ccShowMedia) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(166.dp)
                                .liquidGlass(config, RoundedCornerShape(30.dp))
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

                // ================= ROW 2: Rotation/Mono + Focus | Dual Vertical Brightness & Volume Sliders =================
                if (config.ccShowSliders) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).height(166.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                IosSquircleTile(
                                    icon = if (rotationLocked) Icons.Rounded.ScreenLockRotation else Icons.Rounded.ScreenRotation,
                                    label = null,
                                    active = rotationLocked,
                                    activeColor = Color.White,
                                    activeIconTint = Color(0xFFFF3B30),
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onClick = onToggleRotationLock
                                )
                                IosSquircleTile(
                                    icon = Icons.Rounded.Contrast,
                                    label = null,
                                    active = config.nothingMonochrome,
                                    activeColor = NothingRed,
                                    activeIconTint = Color.White,
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onClick = onToggleMono
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(if (config.routineMode != RoutineMode.NORMAL) Color.White else IosModuleBg)
                                    .border(1.dp, IosModuleBorder, RoundedCornerShape(26.dp))
                                    .clickable { onCycleFocusMode() }
                                    .padding(horizontal = 14.dp),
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
                                    Icon(Icons.Rounded.DarkMode, contentDescription = "Focus", tint = Color.White, modifier = Modifier.size(20.dp))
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

                        Row(
                            modifier = Modifier.weight(1f).height(166.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IosVerticalSliderPill(
                                value = brightLevel,
                                icon = Icons.Rounded.WbSunny,
                                contentDescription = "Brightness",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onValueChange = { v ->
                                    brightLevel = v
                                    onBrightnessChange(v)
                                }
                            )
                            IosVerticalSliderPill(
                                value = volLevel,
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onValueChange = { v ->
                                    volLevel = v
                                    onVolumeChange(v)
                                }
                            )
                        }
                    }
                }

                // ================= ROW 3+: DYNAMIC CUSTOMIZABLE PHONE SHORTCUT BUTTONS (4 per row) =================
                activeShortcuts.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (i in 0 until 4) {
                            val sc = rowItems.getOrNull(i)
                            if (sc == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val (icon, isActive, actBg, actTint) = shortcutVisual(sc, torchOn, metrics.isRingerMuted)
                                IosSquircleTile(
                                    icon = icon,
                                    label = if (bn) sc.labelBn else sc.labelEn,
                                    active = isActive,
                                    activeColor = actBg,
                                    activeIconTint = actTint,
                                    modifier = Modifier.weight(1f).height(76.dp),
                                    onClick = {
                                        when (sc) {
                                            ControlShortcut.TORCH -> onToggleTorch()
                                            ControlShortcut.TIMER -> { onDismiss(); onStartQuickTimer() }
                                            ControlShortcut.UPI -> { DeviceSystemHelper.launchUpiApp(context) }
                                            ControlShortcut.CAMERA -> {
                                                onDismiss()
                                                if (config.useNativeBharatApps) onOpenNativeCamera() else DeviceSystemHelper.openCamera(context)
                                            }
                                            ControlShortcut.SILENT -> {
                                                DeviceSystemHelper.toggleRingerModeDirect(context)
                                                onRefreshMetrics()
                                            }
                                            ControlShortcut.HOTSPOT -> DeviceSystemHelper.openHotspotSettings(context)
                                            ControlShortcut.BATTERY_SAVER -> DeviceSystemHelper.openBatterySaverSettings(context)
                                            ControlShortcut.CALCULATOR -> {
                                                onDismiss()
                                                if (config.useNativeBharatApps) onOpenNativeCalculator()
                                                else if (!DeviceSystemHelper.openCalculatorApp(context)) onOpenSpotlight()
                                            }
                                            ControlShortcut.LOCATION -> DeviceSystemHelper.openLocationSettings(context)
                                            ControlShortcut.CAST -> DeviceSystemHelper.openCastSettings(context)
                                            ControlShortcut.LOCK_SCREEN -> { onDismiss(); onOpenLockScreen() }
                                            ControlShortcut.HIDDEN_VAULT -> { onDismiss(); onOpenHiddenVault() }
                                        }
                                    }
                                )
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
                    .padding(top = 18.dp, bottom = 6.dp),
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
    }
}

private data class ShortcutStyle(
    val icon: ImageVector,
    val active: Boolean,
    val activeColor: Color,
    val activeTint: Color
)

private fun shortcutVisual(sc: ControlShortcut, torchOn: Boolean, ringerMuted: Boolean): ShortcutStyle {
    return when (sc) {
        ControlShortcut.TORCH -> ShortcutStyle(Icons.Rounded.FlashlightOn, torchOn, Color.White, IosBlue)
        ControlShortcut.TIMER -> ShortcutStyle(Icons.Rounded.Timer, false, Color.White, Color.Black)
        ControlShortcut.UPI -> ShortcutStyle(Icons.Rounded.QrCodeScanner, false, IosGreen, Color.White)
        ControlShortcut.CAMERA -> ShortcutStyle(Icons.Rounded.CameraAlt, false, Color.White, Color.Black)
        ControlShortcut.SILENT -> ShortcutStyle(
            if (ringerMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.Rounded.NotificationsActive,
            ringerMuted,
            Color(0xFFFF3B30),
            Color.White
        )
        ControlShortcut.HOTSPOT -> ShortcutStyle(Icons.Rounded.WifiTethering, false, IosGreen, Color.White)
        ControlShortcut.BATTERY_SAVER -> ShortcutStyle(Icons.Rounded.BatterySaver, false, IosOrange, Color.Black)
        ControlShortcut.CALCULATOR -> ShortcutStyle(Icons.Rounded.Calculate, false, Color.White, Color.Black)
        ControlShortcut.LOCATION -> ShortcutStyle(Icons.Rounded.LocationOn, false, IosBlue, Color.White)
        ControlShortcut.CAST -> ShortcutStyle(Icons.Rounded.Cast, false, IosBlue, Color.White)
        ControlShortcut.LOCK_SCREEN -> ShortcutStyle(Icons.Rounded.Fingerprint, false, Color.White, Color.Black)
        ControlShortcut.HIDDEN_VAULT -> ShortcutStyle(Icons.Rounded.VisibilityOff, false, IosIndigo, Color.White)
    }
}

@Composable
private fun IosTopCircleBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(IosModuleBg)
            .border(1.dp, IosModuleBorder, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosCircleToggle(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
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
            .clip(CircleShape)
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
    }
}

@Composable
private fun IosSquircleTile(
    icon: ImageVector,
    label: String?,
    active: Boolean,
    activeColor: Color = Color.White,
    activeIconTint: Color = Color.Black,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile_bounce"
    )

    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(24.dp))
            .background(if (active) activeColor else IosModuleBg)
            .border(1.dp, IosModuleBorder, RoundedCornerShape(24.dp))
            .clickable(interactionSource = src, indication = null) { onClick() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) activeIconTint else Color.White,
            modifier = Modifier.size(if (label != null) 23.dp else 27.dp)
        )
        if (label != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = if (active) activeIconTint else Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun IosVerticalSliderPill(
    value: Float,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val clamped = value.coerceIn(0.05f, 1f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(IosModuleBg)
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
