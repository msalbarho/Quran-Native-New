package com.quransunah.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.quransunah.app.R
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** User display preference: illustrated mosque background + subtle motion (Settings › Appearance). */
val LocalSceneBackground = staticCompositionLocalOf { true }

/** Day = arch, mosque and Mushaf on a stand. Dusk = mosque, crescent and reflection (night / immersive). */
enum class SceneKind { Day, Dusk }

/** How the scene is faded so the content on top stays legible. */
enum class SceneScrim { Home, Immersive, Sheet }

/** Fraction of the image height where the main dome sits (both scenes). */
private const val SceneFocusY = 0.62f

/** Both scene WebPs are 1080×1920. */
private const val SceneAspect = 1080f / 1920f

/** Size of the box a full-screen scene is drawn in, so content can align to the picture. */
data class SceneLayoutSpec(val widthPx: Float, val heightPx: Float, val anchorY: Float, val kind: SceneKind)

val LocalSceneLayout = androidx.compose.runtime.compositionLocalOf<SceneLayoutSpec?> { null }

/** Where [MosqueSceneBackground] draws the picture inside a [w]×[h] box (same maths, no animation). */
internal fun sceneImageRect(w: Float, h: Float, anchorY: Float): androidx.compose.ui.geometry.Rect {
    val dw = max(w, h * 0.5f * SceneAspect)
    val dh = dw / SceneAspect
    var top = anchorY * h - SceneFocusY * dh
    if (top > 0f) top = 0f
    val left = (w - dw) / 2f
    return androidx.compose.ui.geometry.Rect(left, top, left + dw, top + dh)
}

/** Free sky between the two main minarets and above the dome, as fractions of the picture. */
internal data class SceneTitleSlot(val centerX: Float, val centerY: Float, val maxWidth: Float, val maxHeight: Float)

/** Measured on the source art: dusk minarets x 0.237 / 0.658, tips y ≈ 0.50, dome top ≈ 0.57; day 0.193 / 0.593, tips ≈ 0.47–0.52, dome ≈ 0.59. */
internal fun sceneTitleSlot(kind: SceneKind): SceneTitleSlot = when (kind) {
    SceneKind.Dusk -> SceneTitleSlot(centerX = 0.448f, centerY = 0.535f, maxWidth = 0.34f, maxHeight = 0.062f)
    SceneKind.Day -> SceneTitleSlot(centerX = 0.393f, centerY = 0.548f, maxWidth = 0.32f, maxHeight = 0.060f)
}

/**
 * Full-bleed mosque scene. One grey WebP per scene is gradient-mapped at runtime with the active
 * palette (accent dark → paper / accent light), so all 8 themes share two small assets.
 * Falls back to the vector [IslamicSceneBackground] when the user turned the image off.
 *
 * @param anchorY where the dome lands, as a fraction of this box's height.
 * @param parallax current scroll offset in px; the image moves at 30% of it (motion pref only).
 */
@Composable
internal fun MosqueSceneBackground(
    modifier: Modifier = Modifier,
    scrim: SceneScrim = SceneScrim.Home,
    kind: SceneKind? = null,
    anchorY: Float = 0.25f,
    parallax: () -> Float = { 0f },
    fallbackMosque: Boolean = true,
    night: Boolean? = null,
) {
    if (!LocalSceneBackground.current || LocalInspectionMode.current) {
        if (scrim == SceneScrim.Immersive && (night ?: LocalNightMode.current)) {
            ImmersiveFallback(modifier)
        } else {
            IslamicSceneBackground(modifier, mosque = fallbackMosque)
        }
        return
    }
    val night = night ?: LocalNightMode.current
    val id = LocalPaperPaletteId.current
    val scene = kind ?: if (night) SceneKind.Dusk else SceneKind.Day
    val context = LocalContext.current.applicationContext
    val bitmap by produceState(SceneCache.peek(scene, id), scene, id) {
        // Always resolve for the current scene + palette (a theme change must re-tint).
        value = SceneCache.peek(scene, id) ?: withContext(Dispatchers.Default) { SceneCache.load(context, scene, id) }
    }
    val motion = rememberMotionEnabled()
    // Entrance: the picture settles from a 4% zoom while fading in, then one slow light sweep
    // crosses the scene. Both run once per screen visit (no idle frames afterwards).
    val reveal = remember(scene, id) { Animatable(if (motion) 0f else 1f) }
    val sweep = remember(scene, id) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(bitmap != null, scene, id, motion) {
        if (bitmap == null) return@LaunchedEffect
        if (!motion) {
            reveal.snapTo(1f); sweep.snapTo(1f); return@LaunchedEffect
        }
        reveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        sweep.animateTo(1f, tween(2600, easing = LinearOutSlowInEasing))
    }
    val pageBg = LocalPaperColors.current.pageBackground
    val (paper, tintColor) = luxPaper(id)
    val accentDark = PaperPalettes.swatchGradient(id).first
    val stops = sceneStops(scene, id)
    val darkScene = scene == SceneKind.Dusk
    val base = when {
        scrim == SceneScrim.Immersive && darkScene -> mix(stops.first().second, Color.Black, 0.35f)
        scrim == SceneScrim.Immersive -> paper
        night -> pageBg
        else -> paper
    }
    val imageEdge = if (darkScene) stops.first().second else paper
    Box(
        modifier
            .background(base)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val scrimBrush = when (scrim) {
                    SceneScrim.Immersive -> null
                    SceneScrim.Home -> if (night) {
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.30f),
                            0.30f to Color.Black.copy(alpha = 0.15f),
                            0.62f to pageBg.copy(alpha = 0.82f),
                            1f to pageBg,
                        )
                    } else {
                        Brush.verticalGradient(
                            0f to paper.copy(alpha = 0.15f),
                            0.14f to paper.copy(alpha = 0f),
                            0.30f to paper.copy(alpha = 0f),
                            0.42f to paper.copy(alpha = 0.75f),
                            0.60f to paper.copy(alpha = 0.92f),
                            1f to paper,
                        )
                    }
                    SceneScrim.Sheet -> {
                        val c = if (night) pageBg else paper
                        Brush.verticalGradient(
                            0f to c.copy(alpha = if (night) 0.35f else 0.05f),
                            0.22f to c.copy(alpha = if (night) 0.62f else 0.40f),
                            0.38f to c.copy(alpha = 0.93f),
                            1f to c,
                        )
                    }
                }
                // Night: dark top/bottom for white glyphs. Day: soft paper veil so dark ink stays legible.
                val immersiveTop = if (darkScene) Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.28f to Color.Transparent,
                    endY = h,
                ) else Brush.verticalGradient(
                    0f to paper.copy(alpha = 0.55f),
                    0.22f to Color.Transparent,
                    endY = h,
                )
                val immersiveBottom = if (darkScene) Brush.verticalGradient(
                    0.43f to Color.Transparent,
                    0.66f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Black.copy(alpha = 0.72f),
                    endY = h,
                ) else Brush.verticalGradient(
                    0.31f to Color.Transparent,
                    0.42f to paper.copy(alpha = 0.78f),
                    0.55f to paper.copy(alpha = 0.92f),
                    1f to paper.copy(alpha = 0.95f),
                    endY = h,
                )
                onDrawBehind {
                    val img = bitmap
                    if (img != null) {
                        val r = reveal.value
                        val scale = max(w / img.width, h * 0.5f / img.height) * (1.04f - 0.04f * r)
                        val dw = img.width * scale
                        val dh = img.height * scale
                        var top = anchorY * h - SceneFocusY * dh
                        if (top > 0f) top = 0f
                        top -= parallax() * 0.3f
                        val left = (w - dw) / 2f
                        drawImage(
                            img,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(img.width, img.height),
                            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                            dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                            filterQuality = FilterQuality.Medium,
                            alpha = (0.35f + 0.65f * r).coerceIn(0f, 1f),
                        )
                        if (!darkScene) {
                            // Soft gradient sky: multiply a tint wash over the upper part of the picture.
                            val washTop = mix(Color.White, mix(tintColor, accentDark, 0.18f), 0.35f)
                            val washH = dh * 0.45f
                            drawRect(
                                Brush.verticalGradient(listOf(washTop, Color.White), startY = top, endY = top + washH),
                                topLeft = Offset(0f, top),
                                size = androidx.compose.ui.geometry.Size(w, washH),
                                blendMode = BlendMode.Multiply,
                            )
                        }
                        val sw = sweep.value
                        if (sw > 0f && sw < 1f) {
                            val band = w * 0.55f
                            val x = -band + sw * (w + band * 2f)
                            val glow = Color.White.copy(alpha = (if (darkScene) 0.10f else 0.22f) * (1f - sw * 0.6f))
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, glow, Color.Transparent),
                                    start = Offset(x - band, top),
                                    end = Offset(x + band, top + dh * 0.45f),
                                ),
                                topLeft = Offset(0f, top.coerceAtLeast(0f)),
                                size = androidx.compose.ui.geometry.Size(w, (top + dh).coerceAtMost(h) - top.coerceAtLeast(0f)),
                            )
                        }
                        // Soft edge where the picture ends so no hard line shows on tall screens.
                        val bottom = top + dh
                        if (bottom < h) {
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(imageEdge.copy(alpha = 0f), base),
                                    startY = bottom - dh * 0.16f,
                                    endY = bottom,
                                ),
                                topLeft = Offset(0f, bottom - dh * 0.16f),
                                size = androidx.compose.ui.geometry.Size(w, dh * 0.16f + 1f),
                            )
                        }
                    }
                    if (scrimBrush != null) drawRect(scrimBrush) else {
                        drawRect(immersiveTop)
                        drawRect(immersiveBottom)
                    }
                }
            },
    )
}

/** Motion is on only when the user kept the scene/motion preference and the system animations. */
@Composable
internal fun rememberMotionEnabled(): Boolean {
    val pref = LocalSceneBackground.current
    val context = LocalContext.current
    val systemScale = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    return pref && systemScale > 0f && !LocalInspectionMode.current
}

/** Gentle staggered entrance (fade + 14dp rise) for cards; a no-op when motion is off. */
@Composable
internal fun Modifier.luxEntrance(index: Int): Modifier {
    val motion = rememberMotionEnabled()
    val progress = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (motion) {
            kotlinx.coroutines.delay(90L * index)
            progress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 14.dp.toPx()
        val sc = 0.98f + 0.02f * p
        scaleX = sc
        scaleY = sc
    }
}

@Composable
private fun ImmersiveFallback(modifier: Modifier) {
    val id = LocalPaperPaletteId.current
    val stops = sceneStops(SceneKind.Dusk, id)
    Box(
        modifier.background(
            Brush.verticalGradient(
                listOf(stops[1].second, stops.first().second, mix(stops.first().second, Color.Black, 0.35f)),
            ),
        ),
    )
}

private fun mix(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

/** Gradient-map stops (luminance → colour) per scene and palette. Mirrors the approved mockups. */
private fun sceneStops(scene: SceneKind, id: PaperPaletteId): List<Pair<Float, Color>> {
    val (ad, al) = PaperPalettes.swatchGradient(id)
    val (paper, tint) = luxPaper(id)
    return when (scene) {
        // Light themes: deeper accent-dark silhouette (≈25–40% strength in the mid-tones) and a
        // tint-coloured sky instead of near-paper, so the scene reads clearly but stays calm.
        SceneKind.Day -> {
            val sky = mix(tint, ad, 0.12f)
            listOf(
                0f to mix(ad, Color.Black, 0.05f),
                0.30f to mix(ad, tint, 0.30f),
                0.62f to mix(ad, tint, 0.62f),
                0.88f to mix(sky, paper, 0.20f),
                1f to mix(tint, paper, 0.45f),
            )
        }
        SceneKind.Dusk -> {
            val base = mix(ad, Color(0xFF808080), 0.3f)
            listOf(
                0f to mix(base, Color.Black, 0.78f),
                0.35f to mix(base, Color.Black, 0.45f),
                0.70f to mix(mix(ad, Color(0xFF8A8A8A), 0.25f), al, 0.35f),
                1f to mix(al, Color.White, 0.6f),
            )
        }
    }
}

private object SceneCache {
    private val entries = LinkedHashMap<String, ImageBitmap>(4, 0.75f, true)

    private fun key(scene: SceneKind, id: PaperPaletteId) = "${scene.name}:${id.id}"

    @Synchronized
    fun peek(scene: SceneKind, id: PaperPaletteId): ImageBitmap? = entries[key(scene, id)]

    fun load(context: Context, scene: SceneKind, id: PaperPaletteId): ImageBitmap? {
        peek(scene, id)?.let { return it }
        val res = if (scene == SceneKind.Day) R.drawable.scene_day else R.drawable.scene_dusk
        val screenW = context.resources.displayMetrics.widthPixels
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
            inSampleSize = if (screenW < 760) 2 else 1
        }
        val bmp = runCatching { BitmapFactory.decodeResource(context.resources, res, options) }.getOrNull() ?: return null
        val lut = IntArray(256)
        val stops = sceneStops(scene, id)
        // The day photo is very bright; a gamma curve pulls the mid-tones into the tinted range.
        val gamma = if (scene == SceneKind.Day) 1.9 else 1.0
        for (i in 0..255) {
            val l = Math.pow(i / 255.0, gamma).toFloat()
            var k = 0
            while (k < stops.size - 2 && l > stops[k + 1].first) k++
            val (x0, c0) = stops[k]
            val (x1, c1) = stops[k + 1]
            val t = ((l - x0) / (x1 - x0)).coerceIn(0f, 1f)
            lut[i] = mix(c0, c1, t).toArgb()
        }
        val w = bmp.width
        val h = bmp.height
        val row = IntArray(w)
        for (y in 0 until h) {
            bmp.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) row[x] = lut[(row[x] shr 16) and 0xFF]
            bmp.setPixels(row, 0, w, 0, y, w, 1)
        }
        val image = bmp.asImageBitmap()
        synchronized(this) {
            entries[key(scene, id)] = image
            while (entries.size > 2) entries.remove(entries.keys.first())
        }
        return image
    }
}
