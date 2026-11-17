package com.quransunah.app.ui.shell

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.quransunah.app.R
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import kotlin.math.ceil
import kotlin.math.roundToInt

/** intri11 ornament: always exactly seven tiles across the screen width, height from its 510:536 ratio. */
internal const val OrnamentTileColumns = 7
internal const val OrnamentViewportWidth = 510f
internal const val OrnamentViewportHeight = 536f

internal data class OrnamentTileGrid(
    val columns: Int,
    val rows: Int,
    val tileWidthPx: Float,
    val tileHeightPx: Float,
)

/** Seven columns across [widthPx] (the screen width), rows follow the vector's aspect ratio. */
internal fun ornamentTileGrid(widthPx: Float, heightPx: Float): OrnamentTileGrid {
    if (widthPx <= 0f || heightPx <= 0f) {
        return OrnamentTileGrid(OrnamentTileColumns, 0, 0f, 0f)
    }
    val tileWidth = widthPx / OrnamentTileColumns
    val tileHeight = tileWidth * (OrnamentViewportHeight / OrnamentViewportWidth)
    val rows = ceil(heightPx / tileHeight).toInt().coerceAtLeast(1)
    return OrnamentTileGrid(OrnamentTileColumns, rows, tileWidth, tileHeight)
}

/** One rasterised tile per (size, colour); the pattern itself is a repeating shader (one draw call). */
private object OrnamentTileCache {
    private val entries = LinkedHashMap<String, ImageBitmap>(4, 0.75f, true)

    @Synchronized
    fun get(context: Context, width: Int, height: Int, color: Int): ImageBitmap? {
        val key = "$width:$height:$color"
        entries[key]?.let { return it }
        val drawable = ContextCompat.getDrawable(context, R.drawable.intri11)?.mutate() ?: return null
        val bitmap = runCatching {
            android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return null
        drawable.setTint(color)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(android.graphics.Canvas(bitmap))
        val image = bitmap.asImageBitmap()
        entries[key] = image
        while (entries.size > 4) entries.remove(entries.keys.first())
        return image
    }
}

/** Screen width in px: the tile grid is always relative to the whole screen, never to the card. */
@Composable
private fun ornamentScreenWidthPx(): Float {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    return with(density) { configuration.screenWidthDp.dp.toPx() }
}

/**
 * Faint, accent-tinted intri11 pattern clipped to [shape]. The grid is anchored to the screen
 * (not to this element), so neighbouring cards and sheets share one continuous pattern.
 */
@Composable
internal fun Modifier.ornamentTiles(
    shape: Shape = RectangleShape,
    alpha: Float? = null,
): Modifier {
    val context = LocalContext.current.applicationContext
    val night = LocalNightMode.current
    val accent = LocalPaperColors.current.accent
    val screenW = ornamentScreenWidthPx()
    val exactTileW = screenW / OrnamentTileColumns
    val tileW = exactTileW.roundToInt().coerceAtLeast(8)
    val tileH = (tileW * OrnamentViewportHeight / OrnamentViewportWidth).roundToInt().coerceAtLeast(8)
    val color = accent.copy(alpha = 1f).toArgb()
    val tile = remember(tileW, tileH, color) { OrnamentTileCache.get(context, tileW, tileH, color) } ?: return this
    val shader = remember(tile) { ImageShader(tile, TileMode.Repeated, TileMode.Repeated) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val matrix = remember { android.graphics.Matrix() }
    val strength = alpha ?: if (night) OrnamentAlphaNight else OrnamentAlphaDay
    val scale = exactTileW / tileW
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { coordinates ->
            val p = coordinates.positionInRoot()
            if (p != origin) origin = p
        }
        .drawBehind {
            matrix.reset()
            matrix.setScale(scale, scale)
            matrix.postTranslate(-origin.x, -origin.y)
            shader.setLocalMatrix(matrix)
            if (shape == RectangleShape) {
                drawRect(brush, alpha = strength)
            } else {
                drawOutline(shape.createOutline(size, layoutDirection, this), brush, alpha = strength)
            }
        }
}

/** Full-area tiled ornament (sheets, panels, dialogs). Decorative only: hidden from TalkBack. */
@Composable
internal fun TiledOrnamentBackground(modifier: Modifier = Modifier, alpha: Float? = null) {
    Box(modifier.clearAndSetSemantics { }.ornamentTiles(alpha = alpha))
}

/** Card/background strength (accent-tinted). Busy lists use [OrnamentAlphaList]. */
// Midway between the original faint tiles and the darker pass (Mahmoud t246u).
internal const val OrnamentAlphaDay = 0.065f
internal const val OrnamentAlphaNight = 0.085f
internal const val OrnamentAlphaList = 0.04f
