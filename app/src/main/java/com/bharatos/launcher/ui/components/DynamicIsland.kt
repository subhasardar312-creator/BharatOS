package com.bharatos.launcher.ui.components

import android.content.Intent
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
    liveActivity: LiveActivityBanner?,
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
    val musicActive = liveMedia.hasActiveSession && liveMedia.isPlaying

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
                .then(if (expanded) Modifier.fillMaxWidth() else Modifier.widthIn(min = 152.dp, max = 232.dp))
                .clip(shape)
                .background(Color(0xF508090C))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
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
                                        liveActivity != null -> Color(liveActivity.accentHex)
                                        musicActive -> Color(0xFF34D399)
                                        timerRunning -> Color(0xFFFBBF24)
                                        metrics.isCharging -> Color(0xFF34D399)
                                        else -> NothingRed
                                    }
                                )
                        )
                        Text(
                            text = when {
                                liveActivity != null -> liveActivity.title
                                musicActive && liveMedia.title.isNotBlank() -> liveMedia.title
                                timerRunning -> formatCountdown(timerSeconds)
                                metrics.isCharging -> if (metrics.chargingWatts >= 0.5f) {
                                    String.format("⚡ %.1fW Charging", metrics.chargingWatts)
                                } else {
                                    "⚡ Turbo Charging"
                                }
                                else -> "Live"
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
                            liveActivity != null -> liveActivity.badge
                            musicActive -> "♫"
                            timerRunning -> "TMR"
                            metrics.isCharging -> "${metrics.batteryPct}%"
                            else -> "LIVE"
                        },
                        color = when {
                            liveActivity != null -> Color(liveActivity.accentHex)
                            musicActive || metrics.isCharging -> Color(0xFF34D399)
                            else -> Color(0xFFFBBF24)
                        },
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Expanded Card: 1) Zomato/Swiggy/Ride/Call Live Activity, 2) Live Music, or 3) Active Timer
                if (liveActivity != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(liveActivity.accentHex).copy(alpha = 0.22f))
                                .border(1.dp, Color(liveActivity.accentHex).copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (liveActivity.badge) {
                                    "ZOMATO", "SWIGGY", "BLINKIT", "ZEPTO" -> Icons.Rounded.DeliveryDining
                                    "UBER", "OLA", "RAPIDO" -> Icons.Rounded.LocalTaxi
                                    "CALL" -> Icons.Rounded.Call
                                    "MAPS" -> Icons.Rounded.Navigation
                                    else -> Icons.Rounded.NotificationsActive
                                },
                                contentDescription = null,
                                tint = Color(liveActivity.accentHex),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${liveActivity.appName} • ${liveActivity.badge}",
                                color = Color(liveActivity.accentHex),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = liveActivity.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = liveActivity.subtitle,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(liveActivity.accentHex))
                                .clickable {
                                    val launch = context.packageManager.getLaunchIntentForPackage(liveActivity.packageName)
                                    if (launch != null) {
                                        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Open", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else if (musicActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                    .background(Brush.linearGradient(listOf(Color(0xFFFF9933), NothingRed, Color(0xFF138808)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(liveMedia.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(liveMedia.artist, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            IslandChip("1m") { onStartTimerPreset(60) }
                            IslandChip("3m") { onStartTimerPreset(180) }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (timerRunning) Color(0xFFFBBF24) else Color.White)
                                    .clickable { onToggleTimer() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(if (timerRunning) "Pause" else "Start", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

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
