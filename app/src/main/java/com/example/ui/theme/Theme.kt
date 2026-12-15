package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.local.UiLightSettings

@Immutable
data class FuturisticPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassCard: Color,
    val glassCardTop: Color,
    val glassCardBottom: Color,
    val recessedWell: Color,
    val glowPrimary: Color,
    val glowBlue: Color,
    val glowSecondary: Color,
    val glowMagenta: Color,
    val accentGold: Color,
    val accentGoldDeep: Color,
    val gridLine: Color,
    val borderStroke: Color,
    val specularHighlight: Color,
    val success: Color,
    val subtleText: Color,
    val whiteTint: Color = Color(0xFFD8E4F2),
    val glowStrength: Float = 0.72f,
    val sheenAlphaScale: Float = 0.52f,
    val borderWhiteAlpha: Float = 0.58f
)

private val NightFuturisticPalette = FuturisticPalette(
    isDark = true,
    bgTop = NightBackground,
    bgBottom = NightBackgroundBottom,
    glassSurface = Color(0xEB0B2362),
    glassCard = Color(0xDB0F3082),
    glassCardTop = Color(0xE0184EC2),
    glassCardBottom = Color(0xEB07194A),
    recessedWell = NightRecessedWell,
    glowPrimary = NightPrimary,
    glowBlue = NightPrimaryDeep,
    glowSecondary = NightSecondary,
    glowMagenta = NightMagenta,
    accentGold = NightTertiary,
    accentGoldDeep = NightGoldDeep,
    gridLine = Color(0x3618FFFF),
    borderStroke = Color(0xB833F6FF),
    specularHighlight = Color(0x46DCE8F8),
    success = NightSuccess,
    subtleText = NightTextSecondary,
    whiteTint = Color(0xFFD8E4F2),
    glowStrength = 0.72f,
    sheenAlphaScale = 0.52f,
    borderWhiteAlpha = 0.58f
)

private val DayFuturisticPalette = FuturisticPalette(
    isDark = false,
    bgTop = Color(0xFFD6E3F4),
    bgBottom = Color(0xFFC2D4EE),
    glassSurface = Color(0xE8E9F0FA),
    glassCard = Color(0xEBE0EAFA),
    glassCardTop = Color(0xF0ECF2FB),
    glassCardBottom = Color(0xE6CFDEF6),
    recessedWell = Color(0xE8E2ECFA),
    glowPrimary = DayPrimary,
    glowBlue = Color(0xFF1D4ED8),
    glowSecondary = DaySecondary,
    glowMagenta = Color(0xFFA21CAF),
    accentGold = DayTertiary,
    accentGoldDeep = Color(0xFFB45309),
    gridLine = Color(0x1C0066FF),
    borderStroke = Color(0x720066FF),
    specularHighlight = Color(0x4AEFF4FA),
    success = DaySuccess,
    subtleText = DayTextSecondary,
    whiteTint = Color(0xFFE6EDF6),
    glowStrength = 0.72f,
    sheenAlphaScale = 0.48f,
    borderWhiteAlpha = 0.56f
)

val LocalFuturisticPalette = staticCompositionLocalOf { NightFuturisticPalette }
val LocalUiLightSettings = staticCompositionLocalOf { UiLightSettings() }

private fun tintWhiteTone(
    whiteBalance: Float,
    warmth: Float,
    isDark: Boolean
): Color {
    val wb = whiteBalance.coerceIn(0.25f, 1.0f)
    val w = warmth.coerceIn(0f, 1f)
    val coolNeutral = Color(0xFFD5EEFF)
    val neutral = Color(0xFFE6ECF5)
    val warmNeutral = Color(0xFFF6E6CF)

    val tempBase = if (w <= 0.5f) {
        lerp(coolNeutral, neutral, w * 2f)
    } else {
        lerp(neutral, warmNeutral, (w - 0.5f) * 2f)
    }
    val dimAnchor = if (isDark) Color(0xFF7B93B8) else Color(0xFFA9B8CE)
    val pureTarget = if (w > 0.62f) Color(0xFFFFF5E6) else Color(0xFFF7FAFF)
    return if (wb <= 0.65f) {
        lerp(dimAnchor, tempBase, (wb / 0.65f).coerceIn(0f, 1f))
    } else {
        lerp(tempBase, pureTarget, ((wb - 0.65f) / 0.35f).coerceIn(0f, 1f))
    }
}

private fun applyWarmthShift(color: Color, warmth: Float, amount: Float): Color {
    val w = warmth.coerceIn(0f, 1f)
    return when {
        w > 0.5f -> lerp(color, Color(0xFFFFD8A6), ((w - 0.5f) * 2f) * amount)
        w < 0.5f -> lerp(color, Color(0xFF8BE5FF), ((0.5f - w) * 2f) * amount)
        else -> color
    }
}

private fun buildAdaptivePalette(
    darkTheme: Boolean,
    lightSettings: UiLightSettings
): FuturisticPalette {
    val wb = lightSettings.whiteBalance.coerceIn(0.25f, 1.0f)
    val glow = lightSettings.glowIntensity.coerceIn(0.20f, 1.0f)
    val warmth = lightSettings.warmth.coerceIn(0f, 1f)
    val glareFactor = if (lightSettings.glareReduction) 0.58f else 0.92f
    val whiteTone = tintWhiteTone(wb, warmth, darkTheme)
    val sheenScale = ((0.30f + 0.58f * wb) * glareFactor).coerceIn(0.16f, 0.95f)
    val borderWhiteAlpha = ((0.36f + 0.54f * wb) * (if (lightSettings.glareReduction) 0.72f else 0.96f)).coerceIn(0.22f, 0.95f)

    return if (darkTheme) {
        val bgShift = (wb - 0.62f) * 0.16f
        val bgTop = applyWarmthShift(
            if (bgShift >= 0f) lerp(NightBackground, Color(0xFF0D235C), bgShift.coerceIn(0f, 0.35f))
            else lerp(NightBackground, Color(0xFF02081B), (-bgShift * 1.8f).coerceIn(0f, 0.65f)),
            warmth,
            0.09f
        )
        val bgBottom = applyWarmthShift(
            if (bgShift >= 0f) lerp(NightBackgroundBottom, Color(0xFF153894), bgShift.coerceIn(0f, 0.35f))
            else lerp(NightBackgroundBottom, Color(0xFF05133B), (-bgShift * 1.8f).coerceIn(0f, 0.65f)),
            warmth,
            0.09f
        )
        val cardTop = applyWarmthShift(
            lerp(Color(0xE00C266A), Color(0xE0184EC2), wb),
            warmth,
            0.07f
        )
        val cardBottom = applyWarmthShift(
            lerp(Color(0xEB040F33), Color(0xEB081B52), wb),
            warmth,
            0.06f
        )
        val tonedCyan = applyWarmthShift(lerp(Color(0xFF42C5E8), NightPrimary, (0.35f + 0.65f * glow)), warmth, 0.12f)
        NightFuturisticPalette.copy(
            bgTop = bgTop,
            bgBottom = bgBottom,
            glassSurface = applyWarmthShift(lerp(Color(0xEB061642), Color(0xEB0B2362), wb), warmth, 0.06f),
            glassCard = applyWarmthShift(lerp(Color(0xDB081E5A), Color(0xDB0F3082), wb), warmth, 0.06f),
            glassCardTop = cardTop,
            glassCardBottom = cardBottom,
            glowPrimary = tonedCyan,
            borderStroke = tonedCyan.copy(alpha = (0.55f + 0.35f * glow).coerceIn(0.4f, 0.92f)),
            specularHighlight = whiteTone.copy(alpha = (0.45f * sheenScale).coerceIn(0.08f, 0.46f)),
            subtleText = lerp(Color(0xFF9FB4D6), whiteTone, 0.65f),
            whiteTint = whiteTone,
            glowStrength = glow,
            sheenAlphaScale = sheenScale,
            borderWhiteAlpha = borderWhiteAlpha
        )
    } else {
        // Day mode: noticeably tone down harsh pure-white glare by default, modulated by White Balance & Warmth
        val paperDark = applyWarmthShift(Color(0xFFB0C2DA), warmth, 0.14f)
        val paperMid = applyWarmthShift(Color(0xFFD5E1F2), warmth, 0.16f)
        val paperBright = applyWarmthShift(Color(0xFFECF2FA), warmth, 0.12f)
        val surfaceTone = if (wb <= 0.65f) {
            lerp(paperDark, paperMid, (wb / 0.65f).coerceIn(0f, 1f))
        } else {
            lerp(paperMid, paperBright, ((wb - 0.65f) / 0.35f).coerceIn(0f, 1f))
        }
        val bgTop = lerp(Color(0xFFAABBD2), Color(0xFFE0ECFC), wb)
            .let { applyWarmthShift(it, warmth, 0.14f) }
        val bgBottom = lerp(Color(0xFF95AAC7), Color(0xFFCBE0FC), wb)
            .let { applyWarmthShift(it, warmth, 0.14f) }

        DayFuturisticPalette.copy(
            bgTop = bgTop,
            bgBottom = bgBottom,
            glassSurface = surfaceTone.copy(alpha = 0.94f),
            glassCard = lerp(surfaceTone, bgBottom, 0.25f).copy(alpha = 0.92f),
            glassCardTop = lerp(surfaceTone, whiteTone, 0.35f).copy(alpha = 0.94f),
            glassCardBottom = lerp(surfaceTone, bgBottom, 0.45f).copy(alpha = 0.92f),
            recessedWell = lerp(bgBottom, surfaceTone, 0.55f).copy(alpha = 0.90f),
            specularHighlight = whiteTone.copy(alpha = (0.46f * sheenScale).coerceIn(0.10f, 0.48f)),
            whiteTint = whiteTone,
            glowStrength = glow,
            sheenAlphaScale = sheenScale,
            borderWhiteAlpha = borderWhiteAlpha
        )
    }
}

@Composable
fun TbPurchaseOrderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lightSettings: UiLightSettings = UiLightSettings(),
    content: @Composable () -> Unit
) {
    val futuristicPalette = remember(darkTheme, lightSettings) {
        buildAdaptivePalette(darkTheme, lightSettings)
    }
    val colorScheme = remember(darkTheme, futuristicPalette) {
        if (darkTheme) {
            darkColorScheme(
                primary = futuristicPalette.glowPrimary,
                onPrimary = NightOnPrimary,
                secondary = futuristicPalette.glowSecondary,
                onSecondary = futuristicPalette.whiteTint,
                tertiary = futuristicPalette.accentGold,
                onTertiary = Color.Black,
                background = futuristicPalette.bgTop,
                onBackground = futuristicPalette.whiteTint,
                surface = futuristicPalette.glassSurface,
                onSurface = futuristicPalette.whiteTint,
                surfaceVariant = futuristicPalette.glassCard,
                onSurfaceVariant = futuristicPalette.subtleText,
                outline = futuristicPalette.borderStroke,
                error = NightError,
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = DayPrimary,
                onPrimary = futuristicPalette.whiteTint,
                secondary = DaySecondary,
                onSecondary = futuristicPalette.whiteTint,
                tertiary = DayTertiary,
                onTertiary = Color.White,
                background = futuristicPalette.bgTop,
                onBackground = DayTextPrimary,
                surface = futuristicPalette.glassSurface,
                onSurface = DayTextPrimary,
                surfaceVariant = futuristicPalette.glassCard,
                onSurfaceVariant = DayTextSecondary,
                outline = DayBorderGlow,
                error = DayError,
                onError = Color.White
            )
        }
    }

    CompositionLocalProvider(
        LocalFuturisticPalette provides futuristicPalette,
        LocalUiLightSettings provides lightSettings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
