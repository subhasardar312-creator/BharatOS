package com.bharatos.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bharatos.launcher.data.LauncherConfig

/**
 * BharatOS Liquid Glass & Frosted Glass UI Engine (iOS 26 Liquid Glass × Frosted Matt × Tiranga Prism).
 * Applies specular edge refraction, layered frosted depth, and custom user opacity across Dock,
 * Widgets, Control Center, Notification Center, Folders, and Native BharatOS Apps.
 */
fun Modifier.liquidGlass(
    config: LauncherConfig,
    shape: Shape = RoundedCornerShape(26.dp),
    borderWidth: Dp = 1.dp,
    opacityBoost: Float = 0f
): Modifier {
    val alpha = (config.glassOpacity + opacityBoost).coerceIn(0.12f, 0.92f)
    val bgBrush = when (config.glassStyle) {
        // 0 = Liquid Glass (iOS 26 Specular Refraction)
        0 -> Brush.linearGradient(
            listOf(
                Color(0xFFFFFFFF).copy(alpha = (alpha * 0.34f).coerceIn(0.08f, 0.32f)),
                Color(0xFF141B29).copy(alpha = alpha),
                Color(0xFF1E293B).copy(alpha = (alpha * 0.88f).coerceIn(0.12f, 0.85f))
            )
        )
        // 1 = Frosted Glass (Soft Milky Matte Blur)
        1 -> Brush.verticalGradient(
            listOf(
                Color(0xFFE2E8F0).copy(alpha = (alpha * 0.42f).coerceIn(0.14f, 0.40f)),
                Color(0xFF1E2430).copy(alpha = (alpha * 1.15f).coerceIn(0.28f, 0.88f))
            )
        )
        // 2 = Tiranga Prism Glass (Saffron -> Frost -> Emerald)
        2 -> Brush.linearGradient(
            listOf(
                Color(0xFFFF9933).copy(alpha = (alpha * 0.46f).coerceIn(0.12f, 0.42f)),
                Color(0xFF141A24).copy(alpha = alpha),
                Color(0xFF138808).copy(alpha = (alpha * 0.46f).coerceIn(0.12f, 0.42f))
            )
        )
        // 3 = Nothing Dark Glass (High-Contrast Obsidian)
        3 -> Brush.verticalGradient(
            listOf(
                Color(0xFF16181D).copy(alpha = (alpha + 0.32f).coerceIn(0.55f, 0.94f)),
                Color(0xFF0A0B0E).copy(alpha = (alpha + 0.38f).coerceIn(0.62f, 0.96f))
            )
        )
        // 4 = Crystal Ultra-Clear Glass
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (alpha * 0.28f).coerceIn(0.08f, 0.26f)),
                Color(0xFF0F172A).copy(alpha = (alpha * 0.52f).coerceIn(0.10f, 0.48f))
            )
        )
    }

    val borderBrush = if (config.liquidSpecularHighlight) {
        when (config.glassStyle) {
            2 -> Brush.linearGradient(
                listOf(
                    Color(0xFFFFB266).copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.22f),
                    Color(0xFF34D399).copy(alpha = 0.65f)
                )
            )
            3 -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0xFFD71921).copy(alpha = 0.45f)
                )
            )
            else -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.62f),
                    Color.White.copy(alpha = 0.14f),
                    Color(0xFF7DD3FC).copy(alpha = 0.36f)
                )
            )
        }
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }

    return this
        .clip(shape)
        .background(bgBrush)
        .border(borderWidth, borderBrush, shape)
}

fun glassStyleLabel(style: Int, bn: Boolean): String = when (style) {
    0 -> if (bn) "লিকুইড গ্লাস (iOS 26)" else "Liquid Glass (iOS 26)"
    1 -> if (bn) "ফ্রস্টেড গ্লাস" else "Frosted Glass"
    2 -> if (bn) "তিরঙ্গা প্রিজম" else "Tiranga Prism"
    3 -> if (bn) "নাথিং ডার্ক" else "Nothing Dark"
    else -> if (bn) "ক্রিস্টাল ক্লিয়ার" else "Crystal Clear"
}
