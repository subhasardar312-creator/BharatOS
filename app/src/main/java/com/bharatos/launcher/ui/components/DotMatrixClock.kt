package com.bharatos.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.RoutineMode
import com.bharatos.launcher.system.DeviceMetrics

private val DOT_PATTERNS: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    '3' to listOf("01110", "10001", "00001", "00110", "00001", "10001", "01110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("01110", "10000", "11110", "10001", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("00", "00", "10", "00", "10", "00", "00")
)

val NothingRed = Color(0xFFD71921)
val GlassSurface = Color(0xA614171C)
val GlassBorder = Color(0x28FFFFFF)

@Composable
fun NothingDotClockWidget(
    timeText: String,
    dateText: String,
    weatherCity: String,
    weatherTempC: Int,
    weatherLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(GlassSurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = weatherCity.uppercase(),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NothingRed)
            )
        }

        DotMatrixCanvas(
            text = timeText,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$weatherLabel • $dateText",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${weatherTempC}°C",
                color = Color(0xFF38BDF8),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DotMatrixCanvas(text: String, modifier: Modifier = Modifier, dotColor: Color = Color.White) {
    Canvas(modifier = modifier) {
        val colsTotal = text.sumOf { (DOT_PATTERNS[it]?.firstOrNull()?.length ?: 0) + 1 }
        if (colsTotal <= 0) return@Canvas
        val stepX = (size.width / colsTotal.toFloat()).coerceAtMost(size.height / 7.5f)
        val radius = stepX * 0.36f
        val contentWidth = colsTotal * stepX
        var cursorX = ((size.width - contentWidth) / 2f).coerceAtLeast(0f)
        val topOffset = ((size.height - 7 * stepX) / 2f).coerceAtLeast(0f)

        for (ch in text) {
            val grid = DOT_PATTERNS[ch] ?: continue
            val isColon = ch == ':'
            for (r in grid.indices) {
                val rowStr = grid[r]
                for (c in rowStr.indices) {
                    val on = rowStr[c] == '1'
                    drawCircle(
                        color = when {
                            on && isColon -> NothingRed
                            on -> dotColor
                            else -> dotColor.copy(alpha = 0.10f)
                        },
                        radius = radius,
                        center = Offset(
                            x = cursorX + c * stepX + stepX / 2f,
                            y = topOffset + r * stepX + stepX / 2f
                        )
                    )
                }
            }
            cursorX += (grid[0].length + 1) * stepX
        }
    }
}

@Composable
fun SmartStackWidget(
    pageIndex: Int,
    metrics: DeviceMetrics,
    routineMode: RoutineMode,
    quickNote: String,
    lang: String,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(GlassSurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
            .clickable { onCycle() }
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            when (pageIndex % 3) {
                0 -> {
                    Text(
                        text = "SYSTEM • A17",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp
                    )
                    Column {
                        Text(
                            text = "${metrics.batteryPct}%",
                            color = Color.White,
                            fontSize = 26.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format("RAM %.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp
                        )
                    }
                    // Progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((metrics.batteryPct / 100f).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (metrics.isCharging) Color(0xFF34D399) else NothingRed)
                        )
                    }
                }
                1 -> {
                    Text(
                        text = "ESSENTIAL NOTE",
                        color = Color(0xFFFBBF24),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = quickNote.ifBlank { if (lang == "bn") "এজ প্যানেলে নোট লিখুন" else "Write note in Edge Panel" },
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = if (lang == "bn") "ট্যাপ করে বদলান" else "Tap to cycle",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 10.sp
                    )
                }
                else -> {
                    Text(
                        text = "ONE UI MODE",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp
                    )
                    Column {
                        Text(
                            text = routineMode.label,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format("%.1f°C • %s", metrics.batteryTempC, if (metrics.isCharging) "Charging" else "Optimal"),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "Smart Stack 3/3",
                        color = Color(0xFF34D399),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Right-edge iOS Smart Stack indicator dots
        Column(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(if (pageIndex % 3 == i) 12.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (pageIndex % 3 == i) Color.White else Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}
