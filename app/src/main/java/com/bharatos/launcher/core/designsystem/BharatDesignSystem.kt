package com.bharatos.launcher.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * BHARAT Design Language — Shared Color Tokens (Architecture v2.0 Part 3).
 */
@Immutable
data class BharatColorTokens(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val accent: Color,
    val isDark: Boolean
)

enum class BharatThemePreset(val id: String, val displayName: String, val isDarkDefault: Boolean) {
    BHARAT_LIGHT("bharat_light", "BHARAT Light", false),
    BHARAT_DARK("bharat_dark", "BHARAT Dark", true),
    BHARAT_AMOLED("bharat_amoled", "BHARAT AMOLED", true),
    BHARAT_GLASS("bharat_glass", "BHARAT Glass", true),
    BHARAT_MINIMAL("bharat_minimal", "BHARAT Minimal", true),
    BHARAT_DYNAMIC("bharat_dynamic", "BHARAT Dynamic", true),
    BHARAT_NOTHING("bharat_nothing", "BHARAT Nothing-inspired", true),
    BHARAT_COLORFUL("bharat_colorful", "BHARAT Colorful", true),
    BHARAT_CUSTOM("bharat_custom", "BHARAT Custom", true);

    companion object {
        fun fromId(id: String): BharatThemePreset = entries.firstOrNull { it.id == id } ?: BHARAT_GLASS
    }
}

object BharatSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
}

object BharatRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 28.dp
}

object BharatTypographyTokens {
    val displayLarge = TextStyle(fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif)
    val displayMedium = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold)
    val headingLarge = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
    val headingMedium = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
    val titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
    val titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
    val bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
    val bodySmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
    val labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
    val labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium)

    fun toMaterialTypography(): Typography = Typography(
        displayLarge = displayLarge,
        displayMedium = displayMedium,
        headlineLarge = headingLarge,
        headlineMedium = headingMedium,
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall
    )
}

object BharatThemeResolver {
    fun resolveTokens(
        preset: BharatThemePreset,
        customAccent: Color = Color(0xFFFF9933),
        highContrast: Boolean = false
    ): BharatColorTokens {
        val base = when (preset) {
            BharatThemePreset.BHARAT_LIGHT -> BharatColorTokens(
                primary = Color(0xFFD97706),
                secondary = Color(0xFF138808),
                tertiary = Color(0xFF7A1120),
                background = Color(0xFFF6F1E7),
                surface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFFECE5D6),
                outline = Color(0x33000000),
                textPrimary = Color(0xFF111827),
                textSecondary = Color(0xFF4B5563),
                success = Color(0xFF15803D),
                warning = Color(0xFFD97706),
                error = Color(0xFFDC2626),
                accent = customAccent,
                isDark = false
            )
            BharatThemePreset.BHARAT_AMOLED -> BharatColorTokens(
                primary = Color(0xFFFF9933),
                secondary = Color(0xFF34D399),
                tertiary = Color(0xFFD4AF37),
                background = Color(0xFF000000),
                surface = Color(0xFF090B0F),
                surfaceVariant = Color(0xFF141821),
                outline = Color(0x33FFFFFF),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xB3FFFFFF),
                success = Color(0xFF30D158),
                warning = Color(0xFFFF9F0A),
                error = Color(0xFFFF453A),
                accent = customAccent,
                isDark = true
            )
            BharatThemePreset.BHARAT_NOTHING -> BharatColorTokens(
                primary = Color(0xFFFFFFFF),
                secondary = Color(0xFFD71921),
                tertiary = Color(0xFF9CA3AF),
                background = Color(0xFF0B0C0E),
                surface = Color(0xFF14161A),
                surfaceVariant = Color(0xFF1E2128),
                outline = Color(0x40FFFFFF),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0x99FFFFFF),
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                error = Color(0xFFD71921),
                accent = Color(0xFFD71921),
                isDark = true
            )
            BharatThemePreset.BHARAT_COLORFUL -> BharatColorTokens(
                primary = Color(0xFFEC4899),
                secondary = Color(0xFF38BDF8),
                tertiary = Color(0xFFA855F7),
                background = Color(0xFF0D0F1C),
                surface = Color(0xCC181C30),
                surfaceVariant = Color(0xCC242B47),
                outline = Color(0x4438BDF8),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xB8E2E8F0),
                success = Color(0xFF22C55E),
                warning = Color(0xFFF59E0B),
                error = Color(0xFFF43F5E),
                accent = Color(0xFFFF9933),
                isDark = true
            )
            else -> BharatColorTokens(
                primary = Color(0xFFFF9933),
                secondary = Color(0xFF138808),
                tertiary = Color(0xFFD4AF37),
                background = Color(0xFF0A0C12),
                surface = Color(0xD4141822),
                surfaceVariant = Color(0xCC1E2534),
                outline = Color(0x2EFFFFFF),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xB0FFFFFF),
                success = Color(0xFF30D158),
                warning = Color(0xFFFF9F0A),
                error = Color(0xFFEF4444),
                accent = customAccent,
                isDark = true
            )
        }
        return if (highContrast) {
            base.copy(
                outline = if (base.isDark) Color(0xEBFFFFFF) else Color(0xFF000000),
                textSecondary = base.textPrimary.copy(alpha = 0.90f)
            )
        } else base
    }
}

val LocalBharatColors = staticCompositionLocalOf {
    BharatThemeResolver.resolveTokens(BharatThemePreset.BHARAT_GLASS)
}

@Composable
fun BharatDesignTheme(
    preset: BharatThemePreset = BharatThemePreset.BHARAT_GLASS,
    customAccent: Color = Color(0xFFFF9933),
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val resolvedPreset = if (preset == BharatThemePreset.BHARAT_DYNAMIC && !isSystemInDarkTheme()) {
        BharatThemePreset.BHARAT_LIGHT
    } else preset
    val tokens = BharatThemeResolver.resolveTokens(resolvedPreset, customAccent, highContrast)
    CompositionLocalProvider(LocalBharatColors provides tokens) {
        content()
    }
}
