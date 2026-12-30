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

val GLASS_TINT_COLORS = listOf(
    Color.Transparent,   // 0 = Auto
    Color(0xFFFFFFFF),   // 1 = Crystal Frost
    Color(0xFFFF9933),   // 2 = Tiranga Saffron
    Color(0xFF38BDF8),   // 3 = Sapphire Blue
    Color(0xFF34D399),   // 4 = India Emerald
    Color(0xFFA855F7),   // 5 = Royal Violet
    Color(0xFFFB7185)    // 6 = Rose Glow
)

/**
 * BharatOS Global Liquid Glass & Frosted Glass UI Engine (iOS 26 Liquid Glass × Frosted Matte × Aurora Prism).
 * Applied consistently across Dock, ALL 14 Home Widgets, Control Center, Notification Center,
 * App Drawer, Spotlight, Edge Panel, Lock Screen, Folders, Settings, and Built-In Native Apps!
 */
fun Modifier.liquidGlass(
    config: LauncherConfig,
    shape: Shape? = null,
    borderWidth: Dp = 1.dp,
    opacityBoost: Float = 0f
): Modifier {
    val resolvedShape = shape ?: RoundedCornerShape(config.glassCornerRadiusDp.dp)
    val effectiveBorderWidth = if (config.highContrastBorders) borderWidth.coerceAtLeast(2.dp) else borderWidth
    if (!config.liquidGlassEverywhere) {
        val solidBorderAlpha = if (config.highContrastBorders) 0.72f else 0.12f
        return this
            .clip(resolvedShape)
            .background(Color(0xE8131720))
            .border(effectiveBorderWidth, Color.White.copy(alpha = solidBorderAlpha), resolvedShape)
    }

    val alpha = (config.glassOpacity + opacityBoost).coerceIn(0.12f, 0.92f)
    val customTint = GLASS_TINT_COLORS.getOrElse(config.glassTintIndex) { Color.Transparent }
    val hasTint = config.glassTintIndex > 0

    val bgBrush = when (config.glassStyle) {
        // 0 = Liquid Glass (iOS 26 Specular Refraction)
        0 -> Brush.linearGradient(
            listOf(
                (if (hasTint) customTint else Color.White).copy(alpha = (alpha * 0.36f).coerceIn(0.10f, 0.34f)),
                Color(0xFF121927).copy(alpha = alpha),
                (if (hasTint) customTint else Color(0xFF1E293B)).copy(alpha = (alpha * 0.80f).coerceIn(0.14f, 0.84f))
            )
        )
        // 1 = Frosted Glass (Soft Milky Matte Blur)
        1 -> Brush.verticalGradient(
            listOf(
                (if (hasTint) customTint else Color(0xFFE2E8F0)).copy(alpha = (alpha * 0.44f).coerceIn(0.14f, 0.42f)),
                Color(0xFF1C2330).copy(alpha = (alpha * 1.12f).coerceIn(0.28f, 0.88f))
            )
        )
        // 2 = Tiranga Prism Glass (Saffron -> Frost -> Emerald)
        2 -> Brush.linearGradient(
            listOf(
                Color(0xFFFF9933).copy(alpha = (alpha * 0.46f).coerceIn(0.14f, 0.44f)),
                Color(0xFF121824).copy(alpha = alpha),
                Color(0xFF138808).copy(alpha = (alpha * 0.46f).coerceIn(0.14f, 0.44f))
            )
        )
        // 3 = Nothing Dark Obsidian Glass
        3 -> Brush.verticalGradient(
            listOf(
                Color(0xFF16181D).copy(alpha = (alpha + 0.32f).coerceIn(0.55f, 0.94f)),
                Color(0xFF0A0B0E).copy(alpha = (alpha + 0.38f).coerceIn(0.62f, 0.96f))
            )
        )
        // 4 = Crystal Ultra-Clear Glass
        4 -> Brush.linearGradient(
            listOf(
                (if (hasTint) customTint else Color.White).copy(alpha = (alpha * 0.30f).coerceIn(0.08f, 0.28f)),
                Color(0xFF0F172A).copy(alpha = (alpha * 0.48f).coerceIn(0.10f, 0.46f))
            )
        )
        // 5 = Aurora Iridescent Glass (Cyan -> Indigo -> Rose)
        else -> Brush.linearGradient(
            listOf(
                Color(0xFF38BDF8).copy(alpha = (alpha * 0.42f).coerceIn(0.12f, 0.38f)),
                Color(0xFF1E1B4B).copy(alpha = alpha),
                Color(0xFFEC4899).copy(alpha = (alpha * 0.38f).coerceIn(0.12f, 0.36f))
            )
        )
    }

    val borderBrush = if (config.highContrastBorders) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.92f),
                Color(0xFFFFD60A).copy(alpha = 0.75f),
                Color.White.copy(alpha = 0.85f)
            )
        )
    } else if (config.liquidSpecularHighlight) {
        when {
            hasTint -> Brush.linearGradient(
                listOf(
                    customTint.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.26f),
                    customTint.copy(alpha = 0.42f)
                )
            )
            config.glassStyle == 2 -> Brush.linearGradient(
                listOf(
                    Color(0xFFFFB266).copy(alpha = 0.75f),
                    Color.White.copy(alpha = 0.24f),
                    Color(0xFF34D399).copy(alpha = 0.68f)
                )
            )
            config.glassStyle == 3 -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0xFFD71921).copy(alpha = 0.48f)
                )
            )
            config.glassStyle == 5 -> Brush.linearGradient(
                listOf(
                    Color(0xFF7DD3FC).copy(alpha = 0.76f),
                    Color.White.copy(alpha = 0.25f),
                    Color(0xFFF472B6).copy(alpha = 0.68f)
                )
            )
            else -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.68f),
                    Color.White.copy(alpha = 0.16f),
                    Color(0xFF7DD3FC).copy(alpha = 0.40f)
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
        .clip(resolvedShape)
        .background(bgBrush)
        .border(effectiveBorderWidth, borderBrush, resolvedShape)
}

fun glassStyleLabel(style: Int, bn: Boolean): String = when (style) {
    0 -> if (bn) "লিকুইড গ্লাস (iOS 26)" else "Liquid Glass (iOS 26)"
    1 -> if (bn) "ফ্রস্টেড গ্লাস" else "Frosted Glass"
    2 -> if (bn) "তিরঙ্গা প্রিজম" else "Tiranga Prism"
    3 -> if (bn) "নাথিং ডার্ক" else "Nothing Dark"
    4 -> if (bn) "ক্রিস্টাল ক্লিয়ার" else "Crystal Clear"
    else -> if (bn) "অরোরা প্রিজম" else "Aurora Iridescent"
}

/** Shared App Icon Shape resolver used across Home, Dock, Drawer, Folders & Settings Preview! */
fun resolveAppIconShape(shapeMode: Int, nothingMono: Boolean): Shape = when {
    nothingMono || shapeMode == 2 -> androidx.compose.foundation.shape.CircleShape
    shapeMode == 1 -> RoundedCornerShape(22.dp) // One UI Cushion
    shapeMode == 3 -> RoundedCornerShape(10.dp) // Sharp Modern
    shapeMode == 4 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp) // Teardrop
    shapeMode == 5 -> RoundedCornerShape(28.dp) // Soft Pill
    else -> RoundedCornerShape(16.dp) // iOS Squircle
}
