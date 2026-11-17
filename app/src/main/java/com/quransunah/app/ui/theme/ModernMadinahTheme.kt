package com.quransunah.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Modern Madinah design system. Every colour is derived from the active paper palette
 * (8 themes in Settings) and the day/night switch, so the redesigned screens always match
 * the colour the user picked.
 */
internal object LuxGold {
    val Line = Color(0xFFC5A059)
    val Soft = Color(0xFFE3D0AD)
    val Text = Color(0xFF9A7A3A)
    val Night = Color(0xFFD9B96E)
}

/** Paper / tint per palette (design tokens; accents come from [PaperPalettes.swatchGradient]). */
internal fun luxPaper(id: PaperPaletteId): Pair<Color, Color> = when (id) {
    PaperPaletteId.White -> Color(0xFFFFFFFF) to Color(0xFFF1F1F2)
    PaperPaletteId.Beige -> Color(0xFFFBF9F6) to Color(0xFFF5EBD9)
    PaperPaletteId.Blue -> Color(0xFFFAFCFE) to Color(0xFFC9E2F8)
    PaperPaletteId.Green -> Color(0xFFFAFDFA) to Color(0xFFD0EBD6)
    PaperPaletteId.Purple -> Color(0xFFFCFBFE) to Color(0xFFE2D4F3)
    PaperPaletteId.Rose -> Color(0xFFFEFAFB) to Color(0xFFEDD4DE)
    PaperPaletteId.Teal -> Color(0xFFFAFDFC) to Color(0xFFD0EBE8)
    PaperPaletteId.Amber -> Color(0xFFFEFCF8) to Color(0xFFF5E8CC)
}

private fun luxScheme(id: PaperPaletteId, night: Boolean, paper: PaperColors): ColorScheme {
    val (accentDark, accentLightRaw) = PaperPalettes.swatchGradient(id)
    val accentLight = if (id == PaperPaletteId.White) Color(0xFF8E8F92) else accentLightRaw
    return if (!night) {
        val (paperBg, tint) = luxPaper(id)
        val ink = lerp(accentDark, Color.Black, 0.55f)
        lightColorScheme(
            primary = accentDark,
            onPrimary = Color.White,
            primaryContainer = tint,
            onPrimaryContainer = accentDark,
            secondary = accentLight,
            onSecondary = Color.White,
            tertiary = LuxGold.Text,
            onTertiary = Color.White,
            background = lerp(paperBg, tint, 0.30f),
            onBackground = ink,
            surface = paperBg,
            onSurface = ink,
            surfaceVariant = lerp(paperBg, tint, 0.55f),
            onSurfaceVariant = lerp(lerp(accentDark, Color.Black, 0.4f), Color.White, 0.40f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(paperBg, tint, 0.25f),
            surfaceContainer = lerp(paperBg, tint, 0.4f),
            surfaceContainerHigh = lerp(paperBg, tint, 0.6f),
            surfaceContainerHighest = tint,
            secondaryContainer = tint,
            onSecondaryContainer = accentDark,
            outline = lerp(paperBg, LuxGold.Line, 0.7f),
            outlineVariant = lerp(paperBg, LuxGold.Line, 0.34f),
            inverseSurface = accentDark,
            inverseOnSurface = Color.White,
            inversePrimary = tint,
        )
    } else {
        val bg = paper.pageBackground
        val surface = paper.surface
        val bright = lerp(accentLight, Color.White, 0.30f)
        darkColorScheme(
            primary = bright,
            onPrimary = bg,
            primaryContainer = lerp(surface, accentLight, 0.30f),
            onPrimaryContainer = lerp(accentLight, Color.White, 0.6f),
            secondary = accentLight,
            onSecondary = Color.White,
            tertiary = LuxGold.Night,
            onTertiary = bg,
            background = bg,
            onBackground = paper.textPrimary,
            surface = surface,
            onSurface = paper.textPrimary,
            surfaceVariant = lerp(surface, accentLight, 0.12f),
            onSurfaceVariant = paper.textMuted,
            surfaceContainerLowest = bg,
            surfaceContainerLow = lerp(bg, surface, 0.6f),
            surfaceContainer = surface,
            surfaceContainerHigh = lerp(surface, accentLight, 0.10f),
            surfaceContainerHighest = lerp(surface, accentLight, 0.16f),
            secondaryContainer = lerp(surface, accentLight, 0.24f),
            onSecondaryContainer = lerp(accentLight, Color.White, 0.55f),
            outline = lerp(surface, LuxGold.Night, 0.55f),
            outlineVariant = lerp(surface, LuxGold.Night, 0.24f),
            inverseSurface = lerp(surface, accentLight, 0.35f),
            inverseOnSurface = Color.White,
            inversePrimary = accentDark,
        )
    }
}

/** Modern UI type scale: IBM Plex Sans Arabic for UI, Amiri only for display titles. */
private fun luxTypography(ui: FontFamily, display: FontFamily) = Typography(
    displayLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    displayMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = ui, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontFamily = ui, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
internal fun ModernMadinahTheme(content: @Composable () -> Unit) {
    val id = LocalPaperPaletteId.current
    val night = LocalNightMode.current
    val paper = LocalPaperColors.current
    val scheme = remember(id, night, paper) { luxScheme(id, night, paper) }
    val ui = LocalAppFontFamily.current
    val display = LocalDisplayFontFamily.current
    val type = remember(ui, display) { luxTypography(ui, display) }
    MaterialTheme(colorScheme = scheme, typography = type, shapes = LuxShapes, content = content)
}

internal val LuxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

internal val LocalMadinahPicker = staticCompositionLocalOf { false }

/** Shares the Madinah palette with the existing reader pickers that use paper color roles. */
@Composable
internal fun MadinahPickerTheme(content: @Composable () -> Unit) {
    val paper = LocalPaperColors.current
    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        CompositionLocalProvider(
            LocalMadinahPicker provides true,
            LocalPaperColors provides paper.copy(
                tone500 = colors.outlineVariant,
                tone400 = colors.secondaryContainer,
                tone300 = colors.surfaceVariant,
                tone200 = colors.surfaceVariant,
                tone100 = colors.surface,
                textPrimary = colors.onSurface,
                textStrong = colors.onSurface,
                textMuted = colors.onSurfaceVariant,
                textLabel = colors.onSurfaceVariant,
                accent = colors.primary,
                accentHover = colors.primary,
                accentSoft = colors.secondaryContainer,
                pageBackground = colors.background,
                pageBody = colors.surface,
                chromeFill = colors.surfaceVariant,
                darkAccent = colors.primary,
                darkAccentInner = colors.outlineVariant,
                surface = colors.surface,
            ),
            content = content,
        )
    }
}
