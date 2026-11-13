package com.quransunah.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val Emerald = Color(0xFF075746)
private val SecondaryEmerald = Color(0xFF176D58)
private val Ivory = Color(0xFFF7F3EA)
private val Gold = Color(0xFFE8C985)
private val Ink = Color(0xFF24332F)

private val MadinahLight = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    secondary = SecondaryEmerald,
    onSecondary = Color.White,
    background = Ivory,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = Color(0xFF64716C),
    outlineVariant = Color(0xFFE5E8E2),
    surfaceVariant = Color(0xFFEDF3EF),
    secondaryContainer = Color(0xFFDFEFE6),
    onSecondaryContainer = Emerald,
    inverseSurface = Emerald,
    inverseOnSurface = Color.White,
    tertiary = Gold,
)

private val MadinahDark = darkColorScheme(
    primary = Color(0xFF80C8AD),
    onPrimary = Color(0xFF102D23),
    secondary = SecondaryEmerald,
    onSecondary = Color.White,
    background = Color(0xFF101C19),
    onBackground = Color(0xFFE9E8DF),
    surface = Color(0xFF1D302A),
    onSurface = Color(0xFFE9E8DF),
    onSurfaceVariant = Color(0xFFA9BDB4),
    outlineVariant = Color(0xFF354B43),
    surfaceVariant = Color(0xFF253D34),
    secondaryContainer = Color(0xFF304B40),
    onSecondaryContainer = Color(0xFF80C8AD),
    inverseSurface = Emerald,
    inverseOnSurface = Color.White,
    tertiary = Color(0xFFD9B96E),
)

@Composable
internal fun ModernMadinahTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (LocalNightMode.current) MadinahDark else MadinahLight,
        content = content,
    )
}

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
