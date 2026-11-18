package com.quransunah.app.ui.shell

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quransunah.app.R

private val MoonPathData =
    "M8.2 4.35a8.05 8.05 0 1 0 9.55 11.9 6.55 6.55 0 1 1-6.7-11.35 8.05 8.05 0 0 0-2.85-.55Z"

@Composable
fun ThemeToggle(
    night: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 26.dp,
    height: Dp = 22.dp,
) {
    val progress by animateFloatAsState(
        targetValue = if (night) 1f else 0f,
        animationSpec = tween(220),
        label = "theme-toggle",
    )
    val label = stringResource(if (night) R.string.theme_to_light else R.string.theme_to_dark)
    val ink = com.quransunah.app.ui.theme.LocalPaperColors.current.textStrong
    val moonPath = remember { PathParser().parsePathString(MoonPathData).toPath() }

    Box(
        modifier = modifier
            .size(width, height)
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = onToggle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val pad = size.minDimension * 0.03f
            if (progress < 0.96f) {
                drawMoon(moonPath, pad, 1f - progress, ink)
            }
            if (progress > 0.04f) {
                drawSun(pad, progress, ink)
            }
        }
    }
}

private fun DrawScope.drawSun(pad: Float, alpha: Float, ink: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = size.minDimension * 0.28f
    for (index in 0 until 8) {
        rotate(index * 45f, Offset(cx, cy)) {
            drawRoundRect(
                color = ink.copy(alpha = alpha),
                topLeft = Offset(cx - size.minDimension * 0.035f, pad),
                size = Size(size.minDimension * 0.07f, size.minDimension * 0.15f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.035f),
            )
        }
    }
    drawCircle(color = ink.copy(alpha = alpha), radius = radius, center = Offset(cx, cy))
    drawCircle(
        color = ink.copy(alpha = alpha),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = size.minDimension * 0.04f),
    )
}

private fun DrawScope.drawMoon(moon: Path, pad: Float, alpha: Float, ink: Color) {
    val scale = (size.minDimension - pad * 2f) / 24f
    withTransform({
        translate(left = (size.width - 24f * scale) / 2f, top = (size.height - 24f * scale) / 2f)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawPath(moon, ink.copy(alpha = alpha))
        fun sparkle(cx: Float, cy: Float, sparkleSize: Float) {
            val tip = sparkleSize / 2f
            val waist = sparkleSize * 0.12f
            val path = Path().apply {
                moveTo(cx, cy - tip)
                lineTo(cx + waist, cy - waist)
                lineTo(cx + tip, cy)
                lineTo(cx + waist, cy + waist)
                lineTo(cx, cy + tip)
                lineTo(cx - waist, cy + waist)
                lineTo(cx - tip, cy)
                lineTo(cx - waist, cy - waist)
                close()
            }
            drawPath(path, ink.copy(alpha = alpha))
        }
        sparkle(16.35f, 5.15f, 4.6f)
        sparkle(19.55f, 8.45f, 3.3f)
        sparkle(17.65f, 16.55f, 3.0f)
        sparkle(13.45f, 7.05f, 2.35f)
        sparkle(15.05f, 11.15f, 2.0f)
    }
}

/**
 * Shared top-bar conventions (Home, Mushaf, Listening). RTL reading order:
 * start = Home/navigation, then the reading toggles (day/night, tajweed), flexible space,
 * end = search, settings, ⋮ (always last). Missing icons are omitted; the order never changes.
 */
val TopBarIconSize = 22.dp
val TopBarButtonSize = 48.dp
val TopBarGroupSpacing = 4.dp
/** Guaranteed touch target for every top-bar action, whatever its visual size. */
val TopBarTouchTarget = 48.dp

/**
 * One top-bar slot: the touch/semantics node is always at least [TopBarTouchTarget] square
 * (requiredSize, so a slim bar cannot shrink it); the visible disc is [visualSize].
 */
@Composable
fun TopBarSlot(
    visualSize: Dp,
    interaction: Modifier,
    modifier: Modifier = Modifier,
    background: Color = Color.Transparent,
    border: Color = Color.Transparent,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val touch = if (visualSize > TopBarTouchTarget) visualSize else TopBarTouchTarget
    Box(
        modifier = modifier.requiredSize(touch).then(interaction),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(visualSize)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(background)
                .then(if (border != Color.Transparent) Modifier.border(1.dp, border, androidx.compose.foundation.shape.CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Clickable for a [TopBarSlot]: unbounded ripple the size of the visible disc. */
@Composable
fun topBarClick(visualSize: Dp, label: String, role: Role, onClick: () -> Unit): Modifier =
    Modifier
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = androidx.compose.material3.ripple(bounded = false, radius = visualSize / 2),
            role = role,
            onClickLabel = label,
            onClick = onClick,
        )
        .semantics { contentDescription = label }

/**
 * Always-visible day/night switch with a 48dp touch target and a spoken label
 * («التبديل إلى الوضع النهاري/الليلي»). Used in the Mushaf bar, Home, Listening and the guide.
 */
@Composable
fun ThemeToggleButton(
    night: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    background: Color = Color.Transparent,
    border: Color = Color.Transparent,
    size: Dp = TopBarButtonSize,
) {
    val label = stringResource(if (night) R.string.theme_to_light else R.string.theme_to_dark)
    TopBarSlot(size, topBarClick(size, label, Role.Switch, onToggle), modifier, background, border) {
        val paper = com.quransunah.app.ui.theme.LocalPaperColors.current
        androidx.compose.runtime.CompositionLocalProvider(
            com.quransunah.app.ui.theme.LocalPaperColors provides if (tint != null) paper.copy(textStrong = tint) else paper,
        ) {
            ThemeToggle(night = night, onToggle = onToggle, modifier = Modifier.clearAndSetSemantics { }, width = TopBarIconSize + 2.dp, height = TopBarIconSize)
        }
    }
}

/** Circular top-bar action with a spoken label; same icon size everywhere, 48dp touch target. */
@Composable
fun TopBarIconButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    background: Color = Color.Transparent,
    border: Color = Color.Transparent,
    size: Dp = TopBarButtonSize,
) {
    TopBarSlot(size, topBarClick(size, label, Role.Button, onClick), modifier, background, border) {
        androidx.compose.material3.Icon(
            androidx.compose.ui.res.painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(TopBarIconSize),
            tint = tint ?: androidx.compose.material3.MaterialTheme.colorScheme.primary,
        )
    }
}

/** Opens the Settings sheet from any screen header (Settings left the bottom nav). Null = not available. */
val LocalOpenSettings = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** Gear with a spoken «الإعدادات» label; the visual may be smaller, the touch target is always 48dp. */
@Composable
fun SettingsGearButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    background: Color = Color.Transparent,
    border: Color = Color.Transparent,
    size: androidx.compose.ui.unit.Dp = 48.dp,
) {
    TopBarIconButton(R.drawable.ic_settings, stringResource(R.string.home_settings), onClick, modifier, tint, background, border, size)
}
