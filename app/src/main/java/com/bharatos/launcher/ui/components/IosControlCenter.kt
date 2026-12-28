package com.bharatos.launcher.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.RoutineMode
import com.bharatos.launcher.system.*

private val IosModuleBg = Color(0x8C1C1F26)
private val IosModuleBorder = Color(0x26FFFFFF)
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
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var volLevel by remember(metrics.volumeFraction) { mutableFloatStateOf(metrics.volumeFraction) }
    var brightLevel by remember(brightnessFraction) { mutableFloatStateOf(brightnessFraction) }
    val playing = if (liveMedia.hasActiveSession) liveMedia.isPlaying else metrics.isMusicActive

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE60B0E14), Color(0xF0080A0F), Color(0xEB0E121A))
                )
            )
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // iOS 18 Top Bar (Status + Power/Lock + Settings + Close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("5G", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${metrics.batteryPct}%${if (metrics.isCharging) " ⚡" else ""}",
                            color = if (metrics.isCharging) IosGreen else Color.White.copy(alpha = 0.9f),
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

                // ROW 1: 2x2 Connectivity + 2x2 Live Media Player (with Real NotificationListener Metadata)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(IosModuleBg)
                            .border(1.dp, IosModuleBorder, RoundedCornerShape(30.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            IosCircleToggle(Icons.Rounded.AirplanemodeActive, false, IosOrange) {
                                DeviceSystemHelper.openAirplaneSettings(context)
                            }
                            IosCircleToggle(Icons.Rounded.CellTower, true, IosGreen) {
                                DeviceSystemHelper.openMobileDataSettings(context)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            IosCircleToggle(Icons.Rounded.Wifi, true, IosBlue) {
                                DeviceSystemHelper.openInternetPanel(context)
                            }
                            IosCircleToggle(Icons.Rounded.Bluetooth, true, IosBlue) {
                                DeviceSystemHelper.openBluetoothSettings(context)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(IosModuleBg)
                            .border(1.dp, IosModuleBorder, RoundedCornerShape(30.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            if (liveMedia.albumArt != null) {
                                Image(
                                    bitmap = liveMedia.albumArt,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFFD71921), Color(0xFF138808)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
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
                                    playing -> if (config.language == "bn") "মিউজিক চলছে" else "Now Playing"
                                    else -> if (config.language == "bn") "মিডিয়া প্লেয়ার" else "Not Playing"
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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

                // ROW 2: Left Toggles + Focus Pill | Right Authentic Vertical Brightness & Volume Sliders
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
                                active = rotationLocked,
                                activeColor = Color.White,
                                activeIconTint = Color(0xFFFF3B30),
                                modifier = Modifier.weight(1f).height(76.dp),
                                onClick = onToggleRotationLock
                            )
                            IosSquircleTile(
                                icon = Icons.Rounded.Contrast,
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
                                    text = if (config.language == "bn") "ফোকাস" else "Focus",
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

                // ROW 3: Bottom 4 iOS Quick Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IosSquircleTile(Icons.Rounded.FlashlightOn, torchOn, Color.White, IosBlue, Modifier.weight(1f).height(76.dp), onToggleTorch)
                    IosSquircleTile(Icons.Rounded.Timer, false, modifier = Modifier.weight(1f).height(76.dp)) {
                        onDismiss()
                        onStartQuickTimer()
                    }
                    IosSquircleTile(Icons.Rounded.QrCodeScanner, false, modifier = Modifier.weight(1f).height(76.dp)) {
                        DeviceSystemHelper.launchUpiApp(context)
                    }
                    IosSquircleTile(Icons.Rounded.CameraAlt, false, modifier = Modifier.weight(1f).height(76.dp)) {
                        onDismiss()
                        DeviceSystemHelper.openCamera(context)
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp),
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

@Composable
private fun IosCircleToggle(icon: ImageVector, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.14f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun IosSquircleTile(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color = Color.White,
    activeIconTint: Color = Color.Black,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(if (active) activeColor else IosModuleBg)
            .border(1.dp, IosModuleBorder, RoundedCornerShape(26.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (active) activeIconTint else Color.White, modifier = Modifier.size(27.dp))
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
