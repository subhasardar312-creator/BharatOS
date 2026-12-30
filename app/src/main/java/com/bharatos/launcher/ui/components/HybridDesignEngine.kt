package com.bharatos.launcher.ui.components

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.WallpaperEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Global Hybrid Design Engine:
 * - 1-Click OS Look Preset Switcher (Hybrid Mix, iOS 26, Samsung One UI, ColorOS/OriginOS,
 *   Nothing OS, Xiaomi HyperOS, Google Pixel Material You)
 * - Real Material You Dynamic Color Extraction directly from the active HD Wallpaper
 * - System Typography Resolver & Haptic Power Curve
 */
// === Bharat OS 3.0 "1857 Sepoy Mutiny Edition" Official Heritage Palette ===
val HeritageRoyalMaroon = Color(0xFF7A1120)
val HeritageCrimsonGlow = Color(0xFFA61B2E)
val HeritageAntiqueGold = Color(0xFFD4AF37)
val HeritageWarmBronze = Color(0xFFB07D3C)
val HeritageDeepCharcoal = Color(0xFF0B0A0C)
val HeritageParchment = Color(0xFFF3E6CE)

object HybridDesignEngine {

    /** Transforms BharatOS into any flagship OS look, 1857 Heritage Theme, or Hybrid Mix in 1 click! */
    fun applyPreset(current: LauncherConfig, preset: OsLookPreset): LauncherConfig {
        return when (preset) {
            OsLookPreset.HERITAGE_1857_DARK -> current.copy(
                osLookPreset = preset,
                heritageLightMode = false,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 2, // Warm Heritage Gold/Bronze Prism
                wallpaperId = "photo_1857_heritage",
                accentColorIndex = 0, // Antique Gold / Saffron
                iconShapeMode = 0, // Heritage Squircle
                iconThemeMode = 6, // 1857 Heritage Metallic Bronze & Gold Squircle!
                iconCornerRadiusDp = 16,
                iconBorderWidthDp = 1.4f,
                systemFontStyle = 2, // Regal Classic Serif
                homeClockStyle = 0,
                lockClockStyle = LockClockStyle.VINTAGE_ROMAN,
                depthEffectEnabled = true,
                ccButtonShape = 0,
                ccCardColorIdx = 2, // Heritage Warm Bronze Glass
                ccShowSmartHome = true,
                bharatHubEnabled = true
            )
            OsLookPreset.HERITAGE_1857_LIGHT -> current.copy(
                osLookPreset = preset,
                heritageLightMode = true,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 4, // Bright Crystal Parchment
                wallpaperId = "photo_1857_banner",
                accentColorIndex = 0,
                iconShapeMode = 0,
                iconThemeMode = 6, // Heritage Bronze Squircle
                iconCornerRadiusDp = 16,
                iconBorderWidthDp = 1.4f,
                systemFontStyle = 2,
                homeClockStyle = 1,
                lockClockStyle = LockClockStyle.VINTAGE_ROMAN,
                ccButtonShape = 0,
                ccCardColorIdx = 2,
                bharatHubEnabled = true
            )
            OsLookPreset.HYBRID -> current.copy(
                osLookPreset = preset,
                heritageLightMode = false,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 0,
                iconShapeMode = 0,
                iconThemeMode = 0,
                iconCornerRadiusDp = 16,
                systemFontStyle = 0,
                homeClockStyle = 0,
                lockClockStyle = LockClockStyle.IOS_BOLD,
                ccButtonShape = 0,
                ccShowSmartHome = true,
                drawerCategoryMode = false,
                dialerCallScreenStyle = 0,
                smsBubbleTheme = 0
            )
            OsLookPreset.IOS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 0, // iOS 26 Liquid Glass
                glassOpacity = 0.44f,
                iconShapeMode = 0, // Squircle
                iconThemeMode = 1, // Liquid Glass Icons
                iconCornerRadiusDp = 16,
                systemFontStyle = 0,
                homeClockStyle = 1, // iOS Bold Digital
                lockClockStyle = LockClockStyle.IOS_BOLD,
                depthEffectEnabled = true,
                dynamicIslandEnabled = true,
                drawerCategoryMode = true, // iOS App Library Categories
                ccButtonShape = 0, // Circles
                dialerCallScreenStyle = 0,
                smsBubbleTheme = 0
            )
            OsLookPreset.ONE_UI -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = true, // Samsung One-Handed Reachability!
                liquidGlassEverywhere = true,
                glassStyle = 1, // Frosted
                iconShapeMode = 1, // One UI Squircle Cushion
                iconThemeMode = 0,
                iconCornerRadiusDp = 20,
                systemFontStyle = 3,
                homeClockStyle = 1,
                homeWidgetIds = (listOf(HomeWidgetType.SMART_STACK.id, HomeWidgetType.CLOCK.id) + current.homeWidgetIds).distinct().take(4),
                ccButtonShape = 0,
                statusClockPosition = 0,
                dialerCallScreenStyle = 0,
                smsBubbleTheme = 0
            )
            OsLookPreset.COLOR_OS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 4, // Aqua Crystal Clear
                animationSpeedScale = 0.85f,
                iconShapeMode = 0,
                iconThemeMode = 0,
                iconCornerRadiusDp = 18,
                folders = current.folders.map { it.copy(enlarged = true) }, // Enlarged 2x2 Folders
                homeWidgetIds = (listOf(HomeWidgetType.CLOCK.id, HomeWidgetType.ATOMIC_CARD.id) + current.homeWidgetIds).distinct().take(4),
                ccButtonShape = 2, // Aqua Pills
                chargingStyle = ChargingStyle.LIQUID_WAVE,
                smsBubbleTheme = 1
            )
            OsLookPreset.NOTHING_OS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = true,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 3, // Nothing Dark
                iconShapeMode = 2, // Circle
                iconThemeMode = 3, // Nothing Monochrome
                systemFontStyle = 1, // Dot-Matrix Mono
                homeClockStyle = 0, // Nothing Dot-Matrix
                lockClockStyle = LockClockStyle.NOTHING_DOT,
                depthScene = DepthScene.NOTHING_DOME,
                fingerprintStyle = FingerprintStyle.NOTHING_DOT,
                chargingStyle = ChargingStyle.NOTHING_GLYPH,
                dialerCallScreenStyle = 1, // Nothing Call UI
                dialerToneStyle = 1, // Retro Tone
                smsBubbleTheme = 2
            )
            OsLookPreset.HYPER_OS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 1, // Frosted Depth
                iconShapeMode = 0,
                iconThemeMode = 0,
                iconCornerRadiusDp = 14,
                superIconKeys = (current.superIconKeys + setOf("native:camera", "native:browser")).toSet(),
                lockClockStyle = LockClockStyle.CONDENSED_POSTER, // 3D Poster Lock
                depthEffectEnabled = true,
                ccButtonShape = 1, // Rounded Square tiles
                ccShowSmartHome = true,
                dialerCallScreenStyle = 0
            )
            OsLookPreset.PIXEL_UI -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = true, // Live Wallpaper Dynamic Color!
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 1,
                iconShapeMode = 2, // Pixel Circle
                iconThemeMode = 4, // Material You Dynamic Tint!
                iconCornerRadiusDp = 28,
                systemFontStyle = 0,
                homeClockStyle = 3, // Giant Pixel Stacked Clock
                lockClockStyle = LockClockStyle.ROUNDED_BUBBLE,
                ccButtonShape = 2, // Material You Pill Tiles
                statusClockPosition = 0,
                smsBubbleTheme = 3
            )
            OsLookPreset.OXYGEN_OS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 1, // Clean Oxygen Frost
                animationSpeedScale = 0.60f, // Ultra-Fast OxygenOS Speed!
                accentColorIndex = 1, // Signature OnePlus Red
                iconShapeMode = 0,
                iconThemeMode = 0,
                iconCornerRadiusDp = 18,
                systemFontStyle = 0,
                homeClockStyle = 1,
                bharatHubEnabled = true, // Shelf & Quick Tools
                swipeLeftDownAction = 2, // Quick Shelf / Search
                ccButtonShape = 0,
                ccShowSmartHome = false
            )
            OsLookPreset.XOS_HIOS -> current.copy(
                osLookPreset = preset,
                nothingMonochrome = false,
                materialYouDynamicColor = false,
                oneHandedLayout = false,
                liquidGlassEverywhere = true,
                glassStyle = 5, // Aurora Iridescent Gaming Glass
                accentColorIndex = 3, // Neon Emerald Gaming Accent
                dynamicIslandEnabled = true, // XOS/HiOS Dynamic Bar!
                gameModeAutoEnabled = true, // Pro Gaming Assistant ON
                iconShapeMode = 0,
                iconThemeMode = 5, // Neon Glow Rim Icons
                iconCornerRadiusDp = 14,
                ccButtonShape = 1, // Sharp Gaming Squares
                ccShowSmartHome = true,
                statusShowNetSpeed = true
            )
        }
    }

    /**
     * Real Material You Dynamic Color Extraction directly from the active BharatOS Wallpaper bitmap!
     * Samples pixels on a stride grid and picks the most vibrant, legible accent hue.
     */
    suspend fun extractMaterialYouAccent(context: Context, wallpaperId: String, rev: Long): Color =
        withContext(Dispatchers.Default) {
            try {
                val bmp = WallpaperEngine.renderThumbCached(context, wallpaperId, rev)
                val w = bmp.width.coerceAtLeast(1)
                val h = bmp.height.coerceAtLeast(1)
                val stepX = (w / 24).coerceAtLeast(1)
                val stepY = (h / 24).coerceAtLeast(1)
                val hsv = FloatArray(3)
                var bestScore = -1f
                var bestHue = 30f
                var bestSat = 0.78f
                var bestVal = 0.92f
                var y = 0
                while (y < h) {
                    var x = 0
                    while (x < w) {
                        val px = bmp.getPixel(x, y)
                        AndroidColor.colorToHSV(px, hsv)
                        val sat = hsv[1]
                        val v = hsv[2]
                        // Prefer vibrant, neither too dark nor washed-out white colors
                        if (sat > 0.25f && v in 0.25f..0.95f) {
                            val score = sat * 1.4f + (1f - kotlin.math.abs(v - 0.65f))
                            if (score > bestScore) {
                                bestScore = score
                                bestHue = hsv[0]
                                bestSat = sat.coerceIn(0.55f, 0.88f)
                                bestVal = v.coerceIn(0.76f, 0.98f)
                            }
                        }
                        x += stepX
                    }
                    y += stepY
                }
                val argb = AndroidColor.HSVToColor(floatArrayOf(bestHue, bestSat, bestVal))
                Color(argb)
            } catch (_: Throwable) {
                Color(0xFFFF9933)
            }
        }

    fun resolveActiveAccent(config: LauncherConfig, materialYouColor: Color?): Color {
        if (config.materialYouDynamicColor && materialYouColor != null) return materialYouColor
        return OS_ACCENT_COLORS.getOrElse(config.accentColorIndex) { Color(0xFFFF9933) }
    }

    fun resolveFontFamily(style: Int): FontFamily = when (style) {
        1 -> FontFamily.Monospace
        2 -> FontFamily.Serif
        3 -> FontFamily.SansSerif
        4 -> FontFamily.Cursive
        else -> FontFamily.Default
    }

    fun hapticMs(strength: Int): Long = when (strength) {
        1 -> 8L
        3 -> 28L
        else -> 16L
    }
}
