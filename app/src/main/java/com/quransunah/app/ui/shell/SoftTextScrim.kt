package com.quransunah.app.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tight contrasting glow that hugs glyphs only. Never a filled oval, pill or rectangle (t263).
 * Dark behind light text, light behind dark text.
 */
fun glyphGlowColor(textIsLight: Boolean, alpha: Float = 0.60f): Color =
    if (textIsLight) Color.Black.copy(alpha = alpha) else Color.White.copy(alpha = alpha)

@Composable
fun glyphShadow(textIsLight: Boolean, blur: Dp = 10.dp, alpha: Float = 0.60f): Shadow {
    val blurPx = with(LocalDensity.current) { blur.toPx() }
    return Shadow(color = glyphGlowColor(textIsLight, alpha), offset = Offset.Zero, blurRadius = blurPx)
}
