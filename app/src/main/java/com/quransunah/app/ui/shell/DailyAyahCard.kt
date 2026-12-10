package com.quransunah.app.ui.shell

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.DailyAyah
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.LuxCard
import com.quransunah.app.ui.theme.luxCard

private val DialogShape = RoundedCornerShape(28.dp)

@Composable
internal fun DailyAyahCard(
    ayah: DailyAyah?,
    fontManager: QcfFontManager?,
    onOpenInMushaf: () -> Unit,
    modifier: Modifier = Modifier,
    openDialogRequest: Boolean = false,
    onDialogRequestHandled: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var dialogOpen by remember { mutableStateOf(false) }
    // A tap on the widget's ayah asks for the dialog; wait until today's ayah has loaded.
    LaunchedEffect(openDialogRequest, ayah != null) {
        if (openDialogRequest && ayah != null) {
            dialogOpen = true
            onDialogRequestHandled()
        }
    }
    val label = stringResource(R.string.daily_ayah)
    val surahName = ayah?.let {
        val arabic = it.surahName.ifBlank {
            stringResource(R.string.surah_fallback, EasternArabic.format(it.ref.surah))
        }
        SurahNames.displayName(ArabicRtl.currentTag(context), it.ref.surah, arabic)
    }
    val meta = if (ayah != null && surahName != null) {
        stringResource(R.string.daily_ayah_meta, surahName, EasternArabic.format(ayah.ref.ayah))
    } else {
        ""
    }
    val spoken = listOfNotNull(label, meta, ayah?.text?.takeIf { it.isNotBlank() }).joinToString(". ")
    LuxCard(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = spoken },
        onClick = if (ayah != null) ({ dialogOpen = true }) else null,
        elevation = 6.dp,
        ornament = true,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            if (ayah != null && ayah.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                QcfAyahScript(
                    ayah = ayah,
                    fontManager = fontManager,
                    color = colors.onSurface,
                    maxLines = null,
                    minSp = 18f,
                    maxSp = 18f,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    meta,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    if (dialogOpen && ayah != null) {
        DailyAyahDialog(
            ayah = ayah,
            meta = meta,
            fontManager = fontManager,
            onOpenInMushaf = {
                dialogOpen = false
                onOpenInMushaf()
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

@Composable
private fun DailyAyahDialog(
    ayah: DailyAyah,
    meta: String,
    fontManager: QcfFontManager?,
    onOpenInMushaf: () -> Unit,
    onDismiss: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val colors = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .luxCard(DialogShape, elevation = 14.dp, opaque = true)
                .clip(DialogShape)
                .ornamentTiles(DialogShape)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.daily_ayah),
                color = paper.textStrong,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                QcfAyahScript(
                    ayah = ayah,
                    fontManager = fontManager,
                    color = paper.textStrong,
                    maxLines = null,
                    minSp = 26f,
                    maxSp = 36f,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = paper.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.close), color = paper.textMuted)
                }
                Button(
                    onClick = onOpenInMushaf,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = paper.accent, contentColor = colors.onPrimary),
                ) {
                    Text(stringResource(R.string.daily_ayah_open), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QcfAyahScript(
    ayah: DailyAyah?,
    fontManager: QcfFontManager?,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    maxLines: Int? = 3,
    minSp: Float = 18f,
    maxSp: Float = 30f,
) {
    val night = LocalNightMode.current
    val inspection = LocalInspectionMode.current
    val page = ayah?.page ?: 0
    var pageFace by remember(page, night, fontManager) {
        mutableStateOf(if (inspection) null else fontManager?.peekPageTypeface(page, night))
    }
    if (!inspection && fontManager != null && page > 0) {
        LaunchedEffect(fontManager, page, night) {
            pageFace = runCatching { fontManager.loadExactPageTypeface(page, night) }.getOrNull() ?: pageFace
        }
    }
    val glyphWords = ayah?.glyphWords.orEmpty().ifEmpty {
        ayah?.glyphs?.takeIf { it.isNotBlank() }?.let { listOf(it) }.orEmpty()
    }
    val face = pageFace
    if (face == null || glyphWords.isEmpty()) {
        com.quransunah.app.ui.mushaf.UthmanicText(
            text = ayah?.text.orEmpty(),
            fontManager = fontManager,
            color = color,
            modifier = modifier,
            fontSize = minSp.sp,
            lineHeight = maxOf(30f, minSp * 1.5f).sp,
            maxLines = maxLines ?: Int.MAX_VALUE,
        )
        return
    }
    QcfAyahCanvas(
        words = glyphWords,
        typeface = face,
        color = color,
        maxLines = maxLines,
        minSp = minSp,
        maxSp = maxSp,
        modifier = modifier,
    )
}

@Composable
private fun QcfAyahCanvas(
    words: List<String>,
    typeface: Typeface,
    color: androidx.compose.ui.graphics.Color,
    maxLines: Int?,
    minSp: Float,
    maxSp: Float,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val paint = remember { TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG) }
    val inkColor = color.toArgb()
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val widthPx = constraints.maxWidth
        val heightPx = if (constraints.hasBoundedHeight) constraints.maxHeight else Int.MAX_VALUE
        val layout = remember(words, typeface, widthPx, heightPx, maxLines, minSp, maxSp, density.density) {
            if (widthPx <= 0) {
                null
            } else {
                layoutAyah(
                    words = words,
                    paint = paint,
                    typeface = typeface,
                    maxWidth = widthPx.toFloat(),
                    maxHeight = if (heightPx == Int.MAX_VALUE) Float.MAX_VALUE else heightPx.toFloat(),
                    maxLines = maxLines,
                    minSize = minSp * density.density,
                    maxSize = maxSp * density.density,
                )
            }
        }
        val canvasModifier = if (constraints.hasBoundedHeight) {
            Modifier.fillMaxSize()
        } else {
            val h = kotlin.math.ceil(layout?.totalHeight ?: 0f)
            Modifier
                .fillMaxWidth()
                .height(with(density) { h.toDp() })
        }
        Canvas(canvasModifier) {
            val drawn = layout ?: return@Canvas
            paint.typeface = typeface
            paint.textSize = drawn.textSize
            paint.textAlign = Paint.Align.CENTER
            paint.color = inkColor
            val bounds = Rect()
            var top = ((size.height - drawn.totalHeight) / 2f).coerceAtLeast(0f)
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                drawn.lines.forEach { line ->
                    paint.getTextBounds(line, 0, line.length, bounds)
                    val baseline = top - bounds.top
                    nativeCanvas.drawText(line, size.width / 2f, baseline, paint)
                    top += drawn.pitch
                }
            }
        }
    }
}

private data class AyahLayout(
    val lines: List<String>,
    val textSize: Float,
    val ink: Float,
    val leading: Float,
) {
    val pitch: Float get() = ink + leading
    val totalHeight: Float get() = if (lines.isEmpty()) 0f else lines.size * pitch - leading
}

private fun layoutAyah(
    words: List<String>,
    paint: TextPaint,
    typeface: Typeface,
    maxWidth: Float,
    maxHeight: Float,
    maxLines: Int?,
    minSize: Float,
    maxSize: Float,
): AyahLayout {
    paint.typeface = typeface
    paint.textAlign = Paint.Align.CENTER
    fun attempt(size: Float): AyahLayout {
        paint.textSize = size
        val lines = wrapGlyphWords(words, paint, maxWidth)
        val ink = lines.maxOfOrNull { inkHeight(it, paint) } ?: size * 0.7f
        return AyahLayout(lines, size, ink, size * 0.22f)
    }
    var lo = minSize
    var hi = maxSize
    var best = attempt(minSize)
    repeat(12) {
        val mid = (lo + hi) / 2f
        val layout = attempt(mid)
        val lineOk = maxLines == null || layout.lines.size <= maxLines
        val widthOk = layout.lines.all { paint.apply { textSize = mid }.measureText(it) <= maxWidth + 1f }
        val heightOk = layout.totalHeight <= maxHeight + 1f
        if (lineOk && widthOk && heightOk && layout.lines.isNotEmpty()) {
            best = layout
            lo = mid
        } else {
            hi = mid
        }
    }
    return best
}

private fun wrapGlyphWords(words: List<String>, paint: TextPaint, maxWidth: Float): List<String> {
    if (words.isEmpty()) return emptyList()
    val lines = ArrayList<String>(4)
    val current = StringBuilder()
    for (word in words) {
        val trial = if (current.isEmpty()) word else current.toString() + word
        if (current.isNotEmpty() && paint.measureText(trial) > maxWidth) {
            lines += current.toString()
            current.clear()
            current.append(word)
        } else {
            current.clear()
            current.append(trial)
        }
    }
    if (current.isNotEmpty()) lines += current.toString()
    return lines
}

private fun inkHeight(text: String, paint: TextPaint): Float {
    val bounds = Rect()
    paint.getTextBounds(text, 0, text.length, bounds)
    return bounds.height().toFloat().coerceAtLeast(paint.textSize * 0.6f)
}
