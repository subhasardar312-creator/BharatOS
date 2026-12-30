package com.bharatos.launcher.ui.components

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.system.DeviceSystemHelper
import kotlinx.coroutines.delay

/**
 * Custom iOS × ColorOS Glassmorphic Volume Panel:
 * - Compact vertical Liquid Glass pill on Right or Left edge
 * - 1-Tap Alert Slider (Ring / Vibrate / Silent)
 * - 3-Dot Expand -> Full Mixer (Media, Ringtone, Alarm, Call) + Per-App Volume Profiles!
 */
@Composable
fun GlassVolumePanelOverlay(
    visible: Boolean,
    config: LauncherConfig,
    allApps: List<InstalledApp>,
    volumeTriggerTick: Int,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var expanded by remember { mutableStateOf(false) }

    var mediaVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_MUSIC)) }
    var ringVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_RING)) }
    var alarmVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_ALARM)) }
    var callVol by remember { mutableFloatStateOf(DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_VOICE_CALL)) }
    var ringerMode by remember { mutableIntStateOf(DeviceSystemHelper.getRingerMode(context)) }

    // Sync hardware volume whenever Volume button triggers panel
    LaunchedEffect(visible, volumeTriggerTick) {
        if (visible) {
            mediaVol = DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_MUSIC)
            ringVol = DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_RING)
            alarmVol = DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_ALARM)
            callVol = DeviceSystemHelper.getStreamVolumeFraction(context, AudioManager.STREAM_VOICE_CALL)
            ringerMode = DeviceSystemHelper.getRingerMode(context)
        } else {
            expanded = false
        }
    }

    // Auto-dismiss compact pill after 3.2s of inactivity
    LaunchedEffect(visible, volumeTriggerTick, expanded, mediaVol) {
        if (visible && !expanded) {
            delay(3200L)
            onDismiss()
        }
    }

    val panelAlign = if (config.volumePanelSide == 1) Alignment.CenterStart else Alignment.CenterEnd

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.88f),
        exit = fadeOut() + scaleOut(targetScale = 0.88f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (expanded) Modifier.background(Color.Black.copy(alpha = 0.42f)).clickable { onDismiss() } else Modifier)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 20.dp)
        ) {
            if (!expanded) {
                // Compact iOS + ColorOS Floating Glass Pill
                Column(
                    modifier = Modifier
                        .align(panelAlign)
                        .width(60.dp)
                        .liquidGlass(config, RoundedCornerShape(30.dp), opacityBoost = 0.16f)
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1-Tap Alert Slider Button (Ring -> Vibrate -> Silent)
                    val (rIcon, rTint) = when (ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff to Color(0xFFEF4444)
                        AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration to Color(0xFFFF9933)
                        else -> Icons.Rounded.NotificationsActive to Color(0xFF34D399)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(rTint.copy(alpha = 0.22f))
                            .clickable {
                                val next = when (ringerMode) {
                                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                                    AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                                    else -> AudioManager.RINGER_MODE_NORMAL
                                }
                                DeviceSystemHelper.setRingerModeDirect(context, next)
                                ringerMode = DeviceSystemHelper.getRingerMode(context)
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(rIcon, contentDescription = "Alert Slider", tint = rTint, modifier = Modifier.size(20.dp))
                    }

                    // Draggable Vertical Glass Media Slider
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(168.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    val next = (mediaVol - dragAmount / 320f).coerceIn(0f, 1f)
                                    mediaVol = next
                                    DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_MUSIC, next)
                                }
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(mediaVol.coerceIn(0.06f, 1f))
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFF9933), Color(0xFFFFFFFF))))
                        )
                        Icon(
                            imageVector = if (mediaVol <= 0.02f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (mediaVol > 0.25f) Color.Black else Color.White,
                            modifier = Modifier.padding(bottom = 10.dp).size(18.dp)
                        )
                    }

                    Text("${(mediaVol * 100).toInt()}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    // 3-Dot Expand Button -> Full Multi-Stream & Per-App Volume Mixer!
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                expanded = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Expand Mixer", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            } else {
                // Expanded Multi-Stream & Per-App Volume Studio
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .liquidGlass(config, RoundedCornerShape(30.dp), opacityBoost = 0.24f)
                        .clickable(enabled = false) {}
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (bn) "🔊 সাউন্ড ও পার-অ্যাপ ভলিউম মিক্সার" else "🔊 Glass Sound & Per-App Mixer",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White)
                        }
                    }

                    // 3-Way Alert Slider Bar (Ring / Vibrate / Silent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(AudioManager.RINGER_MODE_NORMAL, if (bn) "রিং" else "Ring", Icons.Rounded.NotificationsActive),
                            Triple(AudioManager.RINGER_MODE_VIBRATE, if (bn) "ভাইব্রেট" else "Vibrate", Icons.Rounded.Vibration),
                            Triple(AudioManager.RINGER_MODE_SILENT, if (bn) "সাইলেন্ট" else "Silent", Icons.AutoMirrored.Rounded.VolumeOff)
                        ).forEach { (mode, lbl, ic) ->
                            val act = ringerMode == mode
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (act) Color(0xFFFF9933) else Color.White.copy(alpha = 0.12f))
                                    .clickable {
                                        DeviceSystemHelper.setRingerModeDirect(context, mode)
                                        ringerMode = DeviceSystemHelper.getRingerMode(context)
                                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                    }
                                    .padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(ic, null, tint = if (act) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(lbl, color = if (act) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    VolumeStreamRow(Icons.Rounded.MusicNote, if (bn) "মিডিয়া" else "Media", mediaVol, Color(0xFF0A84FF)) {
                        mediaVol = it
                        DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_MUSIC, it)
                    }
                    VolumeStreamRow(Icons.Rounded.RingVolume, if (bn) "রিংটোন" else "Ringtone", ringVol, Color(0xFF34D399)) {
                        ringVol = it
                        DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_RING, it)
                    }
                    VolumeStreamRow(Icons.Rounded.Alarm, if (bn) "অ্যালার্ম" else "Alarm", alarmVol, Color(0xFFFF9933)) {
                        alarmVol = it
                        DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_ALARM, it)
                    }
                    VolumeStreamRow(Icons.Rounded.Call, if (bn) "কল ভলিউম" else "Voice Call", callVol, Color(0xFFA855F7)) {
                        callVol = it
                        DeviceSystemHelper.setStreamVolumeFraction(context, AudioManager.STREAM_VOICE_CALL, it)
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    // Per-App Custom Volume Profiles (auto-applied on launch!)
                    Text(
                        text = if (bn) "প্রতিটি অ্যাপের আলাদা ভলিউম (Per-App Volume)" else "Per-App Volume Profiles (Auto-Applied on Launch)",
                        color = Color(0xFFFFB266),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val topMediaApps = remember(allApps) {
                        allApps.filter {
                            val p = it.packageName.lowercase()
                            p.contains("youtube") || p.contains("spotify") || p.contains("instagram") ||
                                p.contains("whatsapp") || p.contains("music") || p.contains("video") || p.contains("chrome")
                        }.ifEmpty { allApps.take(5) }.take(5)
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 175.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(topMediaApps, key = { it.packageName }) { app ->
                            val saved = config.perAppVolumes[app.packageName] ?: mediaVol
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(86.dp))
                                Slider(
                                    value = saved,
                                    onValueChange = { v ->
                                        val nextMap = config.perAppVolumes.toMutableMap()
                                        nextMap[app.packageName] = v
                                        onUpdateConfig(config.copy(perAppVolumes = nextMap))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(saved * 100).toInt()}%", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeStreamRow(
    icon: ImageVector,
    label: String,
    value: Float,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text("${(value * 100).toInt()}%", color = accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
            Slider(value = value, onValueChange = onChange)
        }
    }
}
