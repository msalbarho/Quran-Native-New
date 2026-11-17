package com.quransunah.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Shared shapes for the redesigned surfaces. */
internal object LuxShape {
    val Card = RoundedCornerShape(24.dp)
    val CardSmall = RoundedCornerShape(18.dp)
    val Button = RoundedCornerShape(16.dp)
    val Pill = RoundedCornerShape(50)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/** Thin gold hairline used on every card (lower alpha at night). */
@Composable
internal fun luxHairline(): BorderStroke {
    val night = LocalNightMode.current
    return BorderStroke(1.dp, LuxGold.Line.copy(alpha = if (night) 0.26f else 0.40f))
}

/** Card fill: paper with a little transparency so the scene breathes through. */
@Composable
internal fun luxCardColor(): Color {
    val night = LocalNightMode.current
    val c = MaterialTheme.colorScheme
    return if (night) c.surface.copy(alpha = 0.94f) else c.surfaceContainerLowest.copy(alpha = 0.90f)
}

/** Soft, accent-tinted elevation + gold hairline + rounded corners. */
@Composable
internal fun Modifier.luxCard(shape: Shape = LuxShape.Card, elevation: Dp = 6.dp, opaque: Boolean = false): Modifier {
    val night = LocalNightMode.current
    val c = MaterialTheme.colorScheme
    val shadowColor = if (night) Color.Black.copy(alpha = 0.5f) else c.primary.copy(alpha = 0.16f)
    val hair = luxHairline()
    val fill = luxCardColor().let { if (opaque) it.copy(alpha = 1f) else it }
    return this
        .shadow(elevation, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
        .background(fill, shape)
        .border(hair, shape)
}

/** Clickable or static card in the modern style. */
@Composable
internal fun LuxCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = LuxShape.Card,
    elevation: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    val night = LocalNightMode.current
    val c = MaterialTheme.colorScheme
    val shadowColor = if (night) Color.Black.copy(alpha = 0.5f) else c.primary.copy(alpha = 0.16f)
    val m = modifier.shadow(elevation, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = m, shape = shape, color = luxCardColor(), contentColor = c.onSurface, border = luxHairline()) { content() }
    } else {
        Surface(modifier = m, shape = shape, color = luxCardColor(), contentColor = c.onSurface, border = luxHairline()) { content() }
    }
}

/** Round, bordered icon button used in headers. */
@Composable
internal fun LuxRoundIconButton(icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = RoundedCornerShape(15.dp),
        color = luxCardColor(),
        border = luxHairline(),
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(androidx.compose.ui.res.painterResource(icon), description, Modifier.size(21.dp), tint = c.primary)
        }
    }
}

/** 8-point star badge with a number (surah / juz numbers). */
@Composable
internal fun StarBadge(text: String, modifier: Modifier = Modifier, size: Dp = 40.dp, selected: Boolean = false) {
    val c = MaterialTheme.colorScheme
    val fill = if (selected) c.primary else c.secondaryContainer.copy(alpha = 0.75f)
    val stroke = if (selected) c.primary else LuxGold.Line.copy(alpha = 0.75f)
    val textColor = if (selected) c.onPrimary else c.primary
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val path = starPath(center, this.size.minDimension / 2f * 0.98f, this.size.minDimension / 2f * 0.80f)
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(width = 1.dp.toPx()))
        }
        Text(text, color = textColor, fontSize = (size.value * 0.33f).sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
    }
}

internal fun starPath(center: Offset, outer: Float, inner: Float, points: Int = 8): Path {
    val p = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / points
        val x = center.x + (r * cos(a)).toFloat()
        val y = center.y + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

// ------------------------------------------------------------------------------------------
// Full-screen Islamic scene: tinted gradient + faint girih star tile + mosque skyline.
// ------------------------------------------------------------------------------------------

private object MosqueGeometry {
    const val W = 412f
    const val H = 250f

    private fun f(v: Float) = "%.2f".format(java.util.Locale.US, v)

    private fun arch(x: Float, y: Float, w: Float, h: Float) =
        "M${f(x)},${f(y + h)} V${f(y + h * 0.42f)} C${f(x)},${f(y + h * 0.16f)} ${f(x + w / 2)},${f(y + h * 0.02f)} ${f(x + w / 2)},${f(y)} " +
            "C${f(x + w / 2)},${f(y + h * 0.02f)} ${f(x + w)},${f(y + h * 0.16f)} ${f(x + w)},${f(y + h * 0.42f)} V${f(y + h)} Z "

    private fun crescent(cx: Float, cy: Float, r: Float) =
        "M${f(cx)},${f(cy - r)} A${f(r)},${f(r)} 0 1 0 ${f(cx + r * 0.15f)},${f(cy + r * 0.99f)} " +
            "A${f(r * 0.78f)},${f(r * 0.78f)} 0 1 1 ${f(cx)},${f(cy - r)} Z "

    private fun dome(cx: Float, base: Float, w: Float, h: Float): String {
        val x0 = cx - w / 2; val x1 = cx + w / 2
        return "M${f(x0)},${f(base)} C${f(x0)},${f(base - h * 0.55f)} ${f(cx - w * 0.18f)},${f(base - h * 0.78f)} ${f(cx)},${f(base - h)} " +
            "C${f(cx + w * 0.18f)},${f(base - h * 0.78f)} ${f(x1)},${f(base - h * 0.55f)} ${f(x1)},${f(base)} Z "
    }

    private fun minaret(x: Float, w: Float, top: Float, base: Float): String {
        val c = x + w / 2
        return "M${f(x)},${f(base)} V${f(top)} H${f(x + w)} V${f(base)} Z " +
            "M${f(x - 4)},${f(top + 38)} h${f(w + 8)} v5 h-${f(w + 8)} Z M${f(x - 4)},${f(top + 82)} h${f(w + 8)} v5 h-${f(w + 8)} Z " +
            "M${f(x - 1)},${f(top)} L${f(c)},${f(top - 30)} L${f(x + w + 1)},${f(top)} Z " +
            "M${f(c - 0.8f)},${f(top - 42)} h1.6 v13 h-1.6 Z " + crescent(c, top - 46, 4.2f)
    }

    private fun parse(d: String, evenOdd: Boolean = false): Path =
        PathParser().parsePathString(d).toPath().apply { if (evenOdd) fillType = PathFillType.EvenOdd }

    val main: Path by lazy {
        parse(
            dome(206f, 128f, 108f, 82f) + "M156,122 h100 v40 h-100 Z M204.6,30 h2.8 v20 h-2.8 Z " + crescent(206f, 24f, 6f) +
                dome(112f, 162f, 62f, 44f) + dome(300f, 162f, 62f, 44f) +
                "M111,106 h2 v14 h-2 Z M299,106 h2 v14 h-2 Z " + crescent(112f, 101f, 4f) + crescent(300f, 101f, 4f) +
                minaret(40f, 16f, 78f, 250f) + minaret(356f, 16f, 78f, 250f),
        )
    }
    val hall: Path by lazy { parse("M70,160 H342 V250 H70 Z " + (0 until 7).joinToString("") { arch(84f + it * 36f, 186f, 22f, 44f) }, true) }
    val wall: Path by lazy { parse("M0,214 H412 V250 H0 Z " + listOf(0, 1, 2, 11, 12, 13).joinToString("") { arch(6f + it * 30f, 224f, 14f, 22f) }, true) }
    val far: Path by lazy { parse(dome(18f, 214f, 46f, 34f) + dome(394f, 214f, 46f, 34f)) }
}

/**
 * Calm full-screen Islamic background for every screen except the Mushaf page itself.
 * Colours come from the active theme; ornaments are low-contrast to stay eye-friendly.
 * [mosque] false keeps only gradient + star pattern (dense list screens).
 */
@Composable
internal fun IslamicSceneBackground(
    modifier: Modifier = Modifier,
    mosque: Boolean = true,
    mosqueHeightFraction: Float = 0.34f,
) {
    val id = LocalPaperPaletteId.current
    val night = LocalNightMode.current
    val paperColors = LocalPaperColors.current
    val (accentDark, _) = PaperPalettes.swatchGradient(id)
    val (paper, tint) = luxPaper(id)
    val bg0: Color
    val bg1: Color
    val bg2: Color
    val ornament: Color
    val starAlpha: Float
    val mosqueAlpha: Float
    if (night) {
        bg0 = paperColors.pageBackground
        bg1 = lerp(paperColors.pageBackground, paperColors.surface, 0.35f)
        bg2 = lerp(paperColors.pageBackground, paperColors.surface, 0.75f)
        ornament = LuxGold.Night
        starAlpha = 0.055f
        mosqueAlpha = 0.11f
    } else {
        bg0 = paper
        bg1 = lerp(paper, tint, 0.55f)
        bg2 = tint
        ornament = accentDark
        starAlpha = 0.06f
        mosqueAlpha = 0.12f
    }
    Box(
        modifier
            .background(Brush.verticalGradient(listOf(bg0, bg1, bg2)))
            .drawWithCache {
                val tile = 64.dp.toPx()
                val stars = Path()
                val lines = Path()
                val cols = (size.width / tile).toInt() + 2
                val rows = (size.height / tile).toInt() + 2
                val offsetX = (size.width - cols * tile) / 2f
                for (r in 0 until rows) for (col in 0 until cols) {
                    val o = Offset(offsetX + col * tile, r * tile)
                    val c = o + Offset(tile / 2, tile / 2)
                    stars.addPath(starPath(c, tile * 0.234f, tile * 0.128f))
                    stars.addOval(androidx.compose.ui.geometry.Rect(c, tile * 0.066f))
                    stars.addPath(starPath(o, tile * 0.11f, tile * 0.06f))
                    for (k in 0 until 8) {
                        val a = -PI / 2 + k * PI / 4
                        lines.moveTo(c.x + (tile * 0.234f * cos(a)).toFloat(), c.y + (tile * 0.234f * sin(a)).toFloat())
                        lines.lineTo(c.x + (tile * 0.484f * cos(a)).toFloat(), c.y + (tile * 0.484f * sin(a)).toFloat())
                    }
                }
                val stroke = Stroke(width = 1.dp.toPx())
                val glow = Brush.radialGradient(
                    listOf((if (night) ornament.copy(alpha = 0.07f) else tint.copy(alpha = 0.85f)), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.04f),
                    radius = size.maxDimension * 0.55f,
                )
                onDrawBehind {
                    drawRect(glow)
                    // fade the pattern out towards the bottom where the mosque lives
                    drawPath(stars, ornament.copy(alpha = starAlpha), style = stroke)
                    drawPath(lines, ornament.copy(alpha = starAlpha * 0.8f), style = stroke)
                }
            },
    ) {
        if (mosque) MosqueSkyline(ornament, mosqueAlpha, mosqueHeightFraction, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun BoxScope.MosqueSkyline(color: Color, alpha: Float, heightFraction: Float, modifier: Modifier) {
    Canvas(
        modifier
            .matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val maxH = size.height * heightFraction
        val scale = min(size.width / MosqueGeometry.W, maxH / MosqueGeometry.H)
        val w = MosqueGeometry.W * scale
        val h = MosqueGeometry.H * scale
        val left = (size.width - w) / 2f
        val top = size.height - h
        val m = Matrix().apply { scale(scale, scale) }
        fun scaled(p: Path) = Path().apply { addPath(p); transform(m) }
        val parts = listOf(scaled(MosqueGeometry.far) to 0.6f, scaled(MosqueGeometry.main) to 1f, scaled(MosqueGeometry.hall) to 1f, scaled(MosqueGeometry.wall) to 1f)
        // soft offset shadow layer, then the main silhouette
        translate(left + 9f * scale, top + 5f * scale) {
            parts.forEach { (p, a) -> drawPath(p, color.copy(alpha = alpha * 0.45f * a)) }
        }
        translate(left, top) {
            parts.forEach { (p, a) -> drawPath(p, color.copy(alpha = alpha * a)) }
        }
        // side wall continues to both screen edges on wide screens
        if (left > 0f) {
            val wallTop = top + 214f * scale
            drawRect(color.copy(alpha = alpha), Offset(0f, wallTop), Size(left, size.height - wallTop))
            drawRect(color.copy(alpha = alpha), Offset(left + w, wallTop), Size(left, size.height - wallTop))
        }
        // fade upward
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.45f to Color.Black.copy(alpha = 0.75f),
                1f to Color.Black,
                startY = top,
                endY = size.height,
            ),
            topLeft = Offset(0f, top),
            size = Size(size.width, h),
            blendMode = BlendMode.DstIn,
        )
    }
}

/** Direction-aware "forward" chevron (points to the reading direction's end). */
@Composable
internal fun LuxChevron(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, size: Dp = 18.dp) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path()
        if (rtl) {
            p.moveTo(w * 0.62f, h * 0.22f); p.lineTo(w * 0.34f, h * 0.5f); p.lineTo(w * 0.62f, h * 0.78f)
        } else {
            p.moveTo(w * 0.38f, h * 0.22f); p.lineTo(w * 0.66f, h * 0.5f); p.lineTo(w * 0.38f, h * 0.78f)
        }
        drawPath(p, color, style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** Small rounded tile holding an icon in the accent tint. */
@Composable
internal fun LuxIconTile(icon: Int, modifier: Modifier = Modifier, size: Dp = 44.dp, iconSize: Dp = 22.dp) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.size(size).background(c.secondaryContainer.copy(alpha = 0.85f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(androidx.compose.ui.res.painterResource(icon), null, Modifier.size(iconSize), tint = c.primary)
    }
}

/** Section caption with a tiny gold star, used above grouped cards. */
@Composable
internal fun LuxSectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawPath(starPath(center, size.minDimension / 2, size.minDimension / 2 * 0.55f), LuxGold.Line) }
        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
    }
}

/** Crescent glyph for day/night actions. */
@Composable
internal fun LuxMoonIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier.size(size).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val r = this.size.minDimension * 0.42f
        drawCircle(color, r, center)
        drawCircle(Color.Black, r * 0.86f, center + Offset(r * 0.55f, -r * 0.35f), blendMode = BlendMode.Clear)
    }
}

/**
 * Rich hero surface (listening player, highlights): deep accent gradient with a faint
 * gold girih pattern and a gold hairline.
 */
@Composable
internal fun Modifier.luxHero(shape: Shape = LuxShape.Card): Modifier {
    val c = MaterialTheme.colorScheme
    val night = LocalNightMode.current
    val top = c.inverseSurface
    val bottom = lerp(c.inverseSurface, Color.Black, if (night) 0.25f else 0.30f)
    val gold = if (night) LuxGold.Night else LuxGold.Soft
    return this
        .shadow(12.dp, shape, clip = false, ambientColor = top.copy(alpha = 0.4f), spotColor = top.copy(alpha = 0.4f))
        .background(Brush.linearGradient(listOf(top, bottom)), shape)
        .drawWithCache {
            val tile = 56.dp.toPx()
            val stars = Path()
            val cols = (size.width / tile).toInt() + 1
            val rows = (size.height / tile).toInt() + 1
            for (r in 0..rows) for (col in 0..cols) {
                val ctr = Offset(col * tile + tile / 2, r * tile + tile / 2)
                stars.addPath(starPath(ctr, tile * 0.26f, tile * 0.14f))
            }
            val stroke = Stroke(1.dp.toPx())
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawWithContent {
                val clip = Path().apply { addOutline(outline) }
                drawContext.canvas.save()
                drawContext.canvas.clipPath(clip)
                drawPath(stars, gold.copy(alpha = 0.10f), style = stroke)
                drawRect(Brush.radialGradient(listOf(gold.copy(alpha = 0.18f), Color.Transparent), center = Offset(size.width * 0.5f, 0f), radius = size.maxDimension * 0.6f))
                drawContext.canvas.restore()
                drawContent()
            }
        }
        .border(1.dp, gold.copy(alpha = 0.45f), shape)
}
