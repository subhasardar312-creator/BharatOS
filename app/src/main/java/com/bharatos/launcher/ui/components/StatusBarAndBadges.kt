package com.bharatos.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.DeviceMetrics

val EDGE_LIGHTING_PALETTES = listOf(
    listOf(Color(0xFFFF9933), Color.White, Color(0xFF138808), Color(0xFFFF9933)),           // 0 = Tiranga Glow
    listOf(Color(0xFF0A84FF), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF0A84FF)),    // 1 = iOS Liquid Blue
    listOf(Color(0xFFD71921), Color(0xFFFF6B6B), Color.White, Color(0xFFD71921)),          // 2 = Nothing Red
    listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFF34D399), Color(0xFF38BDF8)), // 3 = Aurora
    listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF06B6D4), Color(0xFF10B981))     // 4 = India Emerald
)

/**
 * Fully Customizable BharatOS Status Bar:
 * - Clock with optional live seconds
 * - Real-time Internet Speed Meter (KB/s or MB/s)
 * - Hideable 5G / VoLTE / Wi-Fi / Alarm icons
 * - 4 Battery Icon Styles (Horizontal, Vertical, Circle Ring, Percentage Only)
 * - Live Privacy Indicator Dot (Green Camera / Orange Mic)
 */
@Composable
fun BharatCustomStatusBar(
    config: LauncherConfig,
    timeText: String,
    secondsText: String,
    metrics: DeviceMetrics,
    isCameraActive: Boolean,
    onTapLeft: () -> Unit,
    onTapRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clockStr = if (config.statusClockSeconds) "$timeText:$secondsText" else timeText
    val statusFont = HybridDesignEngine.resolveFontFamily(config.systemFontStyle)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        // Left slot: Clock (when Left) + Live Net Speed Meter
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .clip(CircleShape)
                .clickable { onTapLeft() }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (config.statusClockPosition == 0) {
                Text(
                    text = clockStr,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (config.systemFontStyle == 0) FontFamily.Monospace else statusFont
                )
            }
            if (config.statusShowNetSpeed) {
                Text(
                    text = metrics.netSpeedText,
                    color = Color(0xFF7DD3FC),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Center slot: Clock (when Center)
        if (config.statusClockPosition == 1) {
            Text(
                text = clockStr,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = if (config.systemFontStyle == 0) FontFamily.Monospace else statusFont,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .clickable { onTapLeft() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Right slot: Privacy Indicator Dot + Hideable VoLTE/Alarm/5G/Wi-Fi + 4-Style Custom Battery + Clock (when Right)
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .clickable { onTapRight() }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Live Privacy Indicator Dot (Camera = Green, Microphone = Orange)
            if (config.privacyDotEnabled && (isCameraActive || metrics.isMicInUse)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isCameraActive) Color(0xFF16A34A) else Color(0xFFEA580C))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isCameraActive) Icons.Rounded.CameraAlt else Icons.Rounded.Mic,
                        contentDescription = "Privacy Sensor Active",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
                }
            }

            if (config.statusShowAlarm && metrics.hasNextAlarm) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
            }
            if (config.statusShowVolte) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                ) {
                    Text("VoLTE", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (config.statusShowNetwork) {
                Text("5G", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (metrics.isWifiOn) {
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }

            StatusBatteryIndicator(
                style = config.statusBatteryStyle,
                pct = metrics.batteryPct,
                isCharging = metrics.isCharging
            )

            if (config.statusClockPosition == 2) {
                Text(
                    text = clockStr,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (config.systemFontStyle == 0) FontFamily.Monospace else statusFont
                )
            }
        }
    }
}

@Composable
fun StatusBatteryIndicator(style: Int, pct: Int, isCharging: Boolean) {
    val fillCol = when {
        isCharging -> Color(0xFF34D399)
        pct <= 20 -> Color(0xFFEF4444)
        else -> Color.White
    }
    val frac = (pct / 100f).coerceIn(0.05f, 1f)

    when (style) {
        // 0 = Horizontal iOS Capsule Battery
        0 -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .width(23.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(3.5.dp))
                        .border(1.2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(3.5.dp))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(frac)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(fillCol)
                    )
                }
                Text("$pct%", color = fillCol, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
        // 1 = Vertical Compact Battery
        1 -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(15.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .border(1.1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(2.5.dp))
                        .padding(1.5.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(1.dp))
                            .background(fillCol)
                    )
                }
                Text("$pct%", color = fillCol, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
        // 2 = Circular Ring Battery (ColorOS / Nothing Style)
        2 -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(Color.White.copy(alpha = 0.22f), 0f, 360f, false, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(fillCol, -90f, 360f * frac, false, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                    }
                    if (isCharging) {
                        Icon(Icons.Rounded.Bolt, null, tint = fillCol, modifier = Modifier.size(9.dp))
                    }
                }
                Text("$pct%", color = fillCol, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
        // 3 = Minimal Percentage Only
        else -> {
            Text(
                text = if (isCharging) "⚡$pct%" else "$pct%",
                color = fillCol,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/** Animated Neon / Tiranga Edge Lighting Glow locked smoothly along display bezel edges! */
@Composable
fun EdgeLightingOverlay(
    visible: Boolean,
    paletteIndex: Int,
    modifier: Modifier = Modifier
) {
    val colors = EDGE_LIGHTING_PALETTES.getOrElse(paletteIndex) { EDGE_LIGHTING_PALETTES.first() }
    val infinite = rememberInfiniteTransition(label = "edge_light")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "edge_shift"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "edge_pulse"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(480)),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.5.dp.toPx()
            val glowPx = 8.dp.toPx()
            val corner = CornerRadius(32.dp.toPx(), 32.dp.toPx())
            val cCount = colors.size.coerceAtLeast(2)
            val rotatedColors = List(cCount) { idx ->
                val f = ((idx.toFloat() / cCount) + shift) % 1f
                val mapped = f * cCount
                val i0 = mapped.toInt() % cCount
                val i1 = (i0 + 1) % cCount
                val frac = mapped - mapped.toInt()
                androidx.compose.ui.graphics.lerp(colors[i0], colors[i1], frac)
            } + colors.first()
            val perimeterBrush = Brush.verticalGradient(rotatedColors)
            drawRoundRect(
                brush = perimeterBrush,
                topLeft = Offset(glowPx / 2f, glowPx / 2f),
                size = Size((size.width - glowPx).coerceAtLeast(1f), (size.height - glowPx).coerceAtLeast(1f)),
                cornerRadius = corner,
                alpha = 0.22f * pulse,
                style = Stroke(width = glowPx)
            )
            drawRoundRect(
                brush = perimeterBrush,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
                cornerRadius = corner,
                alpha = 0.72f * pulse,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/** App Icon Notification Badge: Unread Count Number OR Adaptive Accent Color Dot! */
@Composable
fun AppNotificationBadge(
    count: Int,
    style: Int, // 0=Number, 1=Adaptive Dot, 2=Off
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (count <= 0 || style == 2) return
    if (style == 1) {
        // Adaptive Color Dot
        Box(
            modifier = modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(accentColor)
                .border(1.5.dp, Color.White, CircleShape)
        )
    } else {
        // Unread Number Count Badge
        val text = if (count > 9) "9+" else "$count"
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
                .clip(CircleShape)
                .background(Color(0xFFEF4444))
                .border(1.5.dp, Color.White, CircleShape)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, lineHeight = 9.sp)
        }
    }
}
