package com.quransunah.app.ui.shell

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance

/**
 * Soft elliptical glow behind display text (no box, no edge): dark behind light text, cream behind
 * dark/accent text, feathering to transparent well outside the text bounds (t259u).
 */
fun Modifier.softTextScrim(textColor: Color, paper: Color = Color(0xFFFFF8EC), lightTextOverride: Boolean? = null): Modifier = drawBehind {
    val lightText = lightTextOverride ?: (textColor.luminance() > 0.18f)
    val core = if (lightText) Color.Black.copy(alpha = 0.72f) else (if (paper.luminance() > 0.5f) paper else Color(0xFFFFF8EC)).copy(alpha = 0.86f)
    val w = size.width * 1.35f
    val h = size.height * 1.9f
    if (w <= 0f || h <= 0f) return@drawBehind
    val center = Offset(size.width / 2f, size.height / 2f)
    // Circular gradient squashed into an ellipse.
    scale(scaleX = 1f, scaleY = h / w, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to core,
                0.55f to core.copy(alpha = core.alpha * 0.55f),
                1f to Color.Transparent,
                center = center,
                radius = w / 2f,
            ),
            radius = w / 2f,
            center = center,
        )
    }
}