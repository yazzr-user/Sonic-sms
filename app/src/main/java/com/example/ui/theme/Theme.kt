package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.domain.theme.SonicThemeConfig

@Immutable
data class SonicResolvedTheme(
    val config: SonicThemeConfig,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val background: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val sentBubble: Color,
    val receivedBubble: Color,
    val lowPerformanceMode: Boolean,
    val effectiveBlurDp: Float,
    val effectiveShadowAlpha: Float,
    val animationsEnabled: Boolean,
    val animDurationMillis: Int
)

val LocalSonicTheme = staticCompositionLocalOf {
    buildResolvedTheme(SonicThemeConfig(), lowPerformanceMode = false)
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun buildResolvedTheme(config: SonicThemeConfig, lowPerformanceMode: Boolean): SonicResolvedTheme {
    val isDark = config.isDark
    val primary = parseHexColor(config.primaryHex, Color(0xFF00E5FF))
    val secondary = parseHexColor(config.secondaryHex, Color(0xFF3B82F6))
    val accent = parseHexColor(config.accentHex, Color(0xFF38BDF8))
    val bg = parseHexColor(config.backgroundHex, if (isDark) Color(0xFF070B14) else Color(0xFFF1F5F9))
    val gradStart = parseHexColor(config.gradientStartHex, bg)
    val gradEnd = parseHexColor(config.gradientEndHex, bg)
    val textPrimary = parseHexColor(config.fontColorHex, if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A))
    val textMuted = textPrimary.copy(alpha = 0.68f)

    val surfaceBase = if (isDark) Color(0xFF141E33) else Color(0xFFFFFFFF)
    val glassSurface = surfaceBase.copy(alpha = config.surfaceTransparency.coerceIn(0.08f, 0.96f))
    val borderColor = when (config.borderStyle) {
        "luminous" -> (if (isDark) Color.White else primary).copy(alpha = if (isDark) 0.22f else 0.28f)
        "subtle" -> textPrimary.copy(alpha = 0.10f)
        "crisp" -> primary.copy(alpha = 0.50f)
        else -> Color.Transparent
    }

    val sentBubble = parseHexColor(config.sentBubbleColorHex, primary).copy(alpha = config.bubbleTransparency)
    val receivedBubble = parseHexColor(config.receivedBubbleColorHex, surfaceBase).copy(alpha = config.bubbleTransparency)

    val effectiveBlur = if (lowPerformanceMode) 0f else config.blurIntensity
    val effectiveShadow = if (lowPerformanceMode) 0f else config.shadowIntensity
    val animEnabled = !lowPerformanceMode && !config.disableAllAnimations && !config.reduceMotion
    val duration = if (!animEnabled) 0 else (280f / config.animationSpeed.coerceIn(0.5f, 2.5f)).toInt().coerceIn(80, 600)

    return SonicResolvedTheme(
        config = config,
        primary = primary,
        secondary = secondary,
        accent = accent,
        background = bg,
        gradientStart = gradStart,
        gradientEnd = gradEnd,
        glassSurface = glassSurface,
        glassBorder = borderColor,
        onSurface = textPrimary,
        onSurfaceMuted = textMuted,
        sentBubble = sentBubble,
        receivedBubble = receivedBubble,
        lowPerformanceMode = lowPerformanceMode,
        effectiveBlurDp = effectiveBlur,
        effectiveShadowAlpha = effectiveShadow,
        animationsEnabled = animEnabled,
        animDurationMillis = duration
    )
}

@Composable
fun SonicSmsTheme(
    themeConfig: SonicThemeConfig,
    lowPerformanceMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val resolved = buildResolvedTheme(themeConfig, lowPerformanceMode)
    val baseFont = SonicFonts.resolve(themeConfig.fontFamilyKey)
    val weight = FontWeight(themeConfig.fontWeightLevel.coerceIn(300, 800))
    val scale = themeConfig.fontScale.coerceIn(0.8f, 1.4f)

    val colorScheme = if (themeConfig.isDark) {
        darkColorScheme(
            primary = resolved.primary,
            secondary = resolved.secondary,
            tertiary = resolved.accent,
            background = resolved.background,
            surface = resolved.background,
            surfaceVariant = resolved.glassSurface,
            onPrimary = Color(0xFF04101A),
            onSecondary = Color.White,
            onBackground = resolved.onSurface,
            onSurface = resolved.onSurface,
            onSurfaceVariant = resolved.onSurfaceMuted
        )
    } else {
        lightColorScheme(
            primary = resolved.primary,
            secondary = resolved.secondary,
            tertiary = resolved.accent,
            background = resolved.background,
            surface = resolved.background,
            surfaceVariant = resolved.glassSurface,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = resolved.onSurface,
            onSurface = resolved.onSurface,
            onSurfaceVariant = resolved.onSurfaceMuted
        )
    }

    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = baseFont,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * scale).sp,
            lineHeight = (30f * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = baseFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * scale).sp,
            lineHeight = (26f * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = SonicFonts.resolve(themeConfig.conversationFontKey),
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = SonicFonts.resolve(themeConfig.messageFontKey),
            fontWeight = weight,
            fontSize = (15f * scale).sp,
            lineHeight = (21f * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = SonicFonts.resolve(themeConfig.messageFontKey),
            fontWeight = weight,
            fontSize = (13.5f * scale).sp,
            lineHeight = (19f * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = baseFont,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * scale).sp,
            lineHeight = (16f * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = SonicFonts.resolve(themeConfig.timestampFontKey),
            fontWeight = FontWeight.Normal,
            fontSize = (11f * scale).sp,
            lineHeight = (14f * scale).sp
        )
    )

    CompositionLocalProvider(LocalSonicTheme provides resolved) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
