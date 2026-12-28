package com.bharatos.launcher.ui.components

import android.view.KeyEvent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.Strings

@Composable
fun DynamicIslandBar(
    expanded: Boolean,
    metrics: DeviceMetrics,
    liveMedia: LiveMediaState,
    notifCount: Int,
    timerSeconds: Int,
    timerRunning: Boolean,
    torchOn: Boolean,
    nothingMono: Boolean,
    lang: String,
    onToggleExpand: () -> Unit,
    onStartTimerPreset: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleMono: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (expanded) 30.dp else 50.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .then(if (expanded) Modifier.fillMaxWidth() else Modifier.widthIn(min = 152.dp, max = 228.dp))
                .clip(shape)
                .background(Color(0xF508090C))
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .clickable { onToggleExpand() }
                .padding(horizontal = if (expanded) 16.dp else 14.dp, vertical = if (expanded) 14.dp else 7.dp)
        ) {
            if (!expanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        liveMedia.isPlaying -> Color(0xFF34D399)
                                        timerRunning -> Color(0xFFFBBF24)
                                        metrics.isCharging -> Color(0xFF34D399)
                                        else -> NothingRed
                                    }
                                )
                        )
                        Text(
                            text = when {
                                liveMedia.hasActiveSession && liveMedia.title.isNotBlank() -> liveMedia.title
                                timerRunning -> formatCountdown(timerSeconds)
                                metrics.isCharging -> "${metrics.batteryPct}% ⚡"
                                else -> "BharatOS"
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            liveMedia.isPlaying -> "♫"
                            notifCount > 0 -> "$notifCount"
                            timerRunning -> "TMR"
                            else -> "2.0"
                        },
                        color = if (liveMedia.isPlaying) Color(0xFF34D399) else Color.White.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Expanded Live Media Row (if NotificationListener active) OR Live Timer
                if (liveMedia.hasActiveSession) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                    .background(Brush.linearGradient(listOf(Color(0xFFFF9933), NothingRed, Color(0xFF138808)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveMedia.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = liveMedia.artist,
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "Prev",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp).clickable {
                                    if (!LiveMediaAndNotifBus.skipPrevious()) {
                                        DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                    }
                                }
                            )
                            Icon(
                                if (liveMedia.isPlaying) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                                contentDescription = "PlayPause",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp).clickable {
                                    if (!LiveMediaAndNotifBus.playPause()) {
                                        DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                    }
                                }
                            )
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp).clickable {
                                    if (!LiveMediaAndNotifBus.skipNext()) {
                                        DeviceSystemHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                    }
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = Strings.get(lang, "timer_label").uppercase(),
                                color = Color(0xFFFBBF24),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = formatCountdown(timerSeconds),
                                color = Color.White,
                                fontSize = 26.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IslandChip(text = "1m", onClick = { onStartTimerPreset(60) })
                            IslandChip(text = "3m", onClick = { onStartTimerPreset(180) })
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (timerRunning) Color(0xFFFBBF24) else Color.White)
                                    .clickable { onToggleTimer() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (timerRunning) "Pause" else "Start",
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Bottom Live Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IslandQuickAction(Icons.Rounded.FlashlightOn, Strings.get(lang, "torch"), torchOn, onToggleTorch)
                    IslandQuickAction(Icons.Rounded.Contrast, "Nothing", nothingMono, onToggleMono)
                    IslandQuickAction(Icons.Rounded.BatteryChargingFull, "${metrics.batteryPct}%", metrics.isCharging) {}
                    IslandQuickAction(Icons.Rounded.Settings, "OS", false, onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun IslandChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(text = text, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun IslandQuickAction(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) NothingRed else Color.White.copy(alpha = 0.12f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(14.dp))
        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

fun formatCountdown(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return String.format("%02d:%02d", s / 60, s % 60)
}
