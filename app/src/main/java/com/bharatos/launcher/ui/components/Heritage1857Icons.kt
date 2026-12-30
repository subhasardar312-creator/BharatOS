package com.bharatos.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.bharatos.launcher.ui.apps.BharatNativeApp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom 1857 Heritage Squircle Metallic Bronze & Gold Icon Emblems:
 * - Dialer: Vintage Brass Trumpet / Bugle Horn
 * - Messages: Wax-Sealed Royal Scroll Letter
 * - Settings: Brass Compass & Gear
 * - Files & Gallery: Wooden & Bronze Archive Chest
 * - Browser: Golden Globe & Feather Quill
 * - Camera: Vintage Brass Aperture Lens
 * - Store / Game Space: Crossed Historical Swords & Shield
 */
@Composable
fun Heritage1857CustomGlyph(
    kind: String, // "phone", "messages", "settings", "files", "gallery", "browser", "camera", "store"
    iconSize: Dp
) {
    val gold = Color(0xFFFFE08A)
    val bronze = Color(0xFFD4AF37)
    val crimson = Color(0xFFB91C1C)

    Canvas(modifier = Modifier.size(iconSize * 0.56f)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (w * 0.08f).coerceAtLeast(2f)

        when (kind) {
            // Vintage Brass Trumpet / Bugle Horn
            "phone" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.62f)
                    lineTo(w * 0.62f, h * 0.42f)
                    lineTo(w * 0.86f, h * 0.18f)
                    lineTo(w * 0.90f, h * 0.60f)
                    lineTo(w * 0.64f, h * 0.52f)
                    lineTo(w * 0.18f, h * 0.72f)
                    close()
                }
                drawPath(p, brush = Brush.linearGradient(listOf(gold, bronze)))
                drawArc(
                    color = gold,
                    startAngle = 10f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.30f, h * 0.52f),
                    size = Size(w * 0.34f, h * 0.28f),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            // Wax-Sealed Royal Scroll Letter
            "messages" -> {
                drawRoundRect(
                    color = Color(0xFFF3E6CE),
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawLine(bronze, Offset(w * 0.14f, h * 0.26f), Offset(cx, cy + h * 0.06f), strokeWidth = stroke)
                drawLine(bronze, Offset(w * 0.86f, h * 0.26f), Offset(cx, cy + h * 0.06f), strokeWidth = stroke)
                // Royal Crimson Wax Seal
                drawCircle(crimson, radius = w * 0.15f, center = Offset(cx, cy + h * 0.06f))
                drawCircle(gold, radius = w * 0.07f, center = Offset(cx, cy + h * 0.06f), style = Stroke(stroke * 0.7f))
            }
            // Vintage Brass Compass & Gear
            "settings" -> {
                drawCircle(bronze, radius = w * 0.42f, center = Offset(cx, cy), style = Stroke(stroke))
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val x1 = cx + (w * 0.36f * cos(a)).toFloat()
                    val y1 = cy + (w * 0.36f * sin(a)).toFloat()
                    val x2 = cx + (w * 0.48f * cos(a)).toFloat()
                    val y2 = cy + (w * 0.48f * sin(a)).toFloat()
                    drawLine(gold, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
                }
                val needle = Path().apply {
                    moveTo(cx, cy - h * 0.28f)
                    lineTo(cx + w * 0.11f, cy)
                    lineTo(cx, cy + h * 0.28f)
                    lineTo(cx - w * 0.11f, cy)
                    close()
                }
                drawPath(needle, color = crimson)
                drawCircle(gold, radius = w * 0.07f, center = Offset(cx, cy))
            }
            // Wooden & Bronze Historical Archive Chest
            "files", "gallery" -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF8C5A2B), Color(0xFF4E2A12))),
                    topLeft = Offset(w * 0.10f, h * 0.26f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.12f)
                )
                drawRoundRect(
                    color = gold,
                    topLeft = Offset(w * 0.10f, h * 0.26f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.12f),
                    style = Stroke(stroke)
                )
                drawLine(gold, Offset(w * 0.10f, h * 0.48f), Offset(w * 0.90f, h * 0.48f), strokeWidth = stroke)
                drawRoundRect(gold, topLeft = Offset(cx - w * 0.09f, h * 0.42f), size = Size(w * 0.18f, h * 0.18f), cornerRadius = CornerRadius(4f))
            }
            // Golden Globe & Feather Quill
            "browser" -> {
                drawCircle(gold, radius = w * 0.38f, center = Offset(cx - w * 0.06f, cy + h * 0.04f), style = Stroke(stroke))
                drawLine(bronze, Offset(cx - w * 0.42f, cy + h * 0.04f), Offset(cx + w * 0.30f, cy + h * 0.04f), strokeWidth = stroke * 0.75f)
                drawLine(bronze, Offset(cx - w * 0.06f, cy - h * 0.34f), Offset(cx - w * 0.06f, cy + h * 0.42f), strokeWidth = stroke * 0.75f)
                // Quill plume stroke
                drawLine(Color(0xFFF3E6CE), Offset(w * 0.44f, h * 0.76f), Offset(w * 0.90f, h * 0.14f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
            }
            // Vintage Brass Camera Aperture Lens
            "camera" -> {
                drawCircle(bronze, radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(stroke * 1.2f))
                drawCircle(Color(0xFF1F1417), radius = w * 0.34f, center = Offset(cx, cy))
                drawCircle(gold, radius = w * 0.24f, center = Offset(cx, cy), style = Stroke(stroke * 0.85f))
                drawCircle(Color(0xFF38BDF8), radius = w * 0.10f, center = Offset(cx - w * 0.06f, cy - h * 0.06f))
            }
            // Crossed Historical Swords & Shield
            else -> {
                drawLine(gold, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.84f, h * 0.16f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                drawLine(gold, Offset(w * 0.84f, h * 0.84f), Offset(w * 0.16f, h * 0.16f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                val shield = Path().apply {
                    moveTo(cx, h * 0.22f)
                    lineTo(w * 0.74f, h * 0.34f)
                    lineTo(w * 0.68f, h * 0.68f)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.32f, h * 0.68f)
                    lineTo(w * 0.26f, h * 0.34f)
                    close()
                }
                drawPath(shield, color = crimson)
                drawPath(shield, color = gold, style = Stroke(stroke * 0.9f))
            }
        }
    }
}

fun hasHeritageCustomGlyph(app: BharatNativeApp): String? = when (app) {
    BharatNativeApp.PHONE -> "phone"
    BharatNativeApp.MESSAGES -> "messages"
    BharatNativeApp.FILES -> "files"
    BharatNativeApp.GALLERY -> "gallery"
    BharatNativeApp.BROWSER -> "browser"
    BharatNativeApp.CAMERA -> "camera"
    BharatNativeApp.STORE -> "store"
    else -> null
}
