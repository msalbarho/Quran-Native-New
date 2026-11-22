package com.quransunah.app.widget.calendar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.LruCache
import kotlin.math.roundToInt

internal const val AYAH_BAND_DP = 80
private const val SIDE_DP = 12f
private const val VERSE_TEXT_DP = 18f
private const val WORD_GAP_DP = 3f
private const val LINE_GAP_DP = 2f
private const val VERSE_AREA_DP = 40f

internal data class VerseWordMetrics(val width: Float, val top: Float, val bottom: Float)
internal data class VerseLine(val indices: IntRange, val width: Float, val top: Float, val bottom: Float)

internal fun fitVerseLines(words: List<VerseWordMetrics>, maxWidth: Float, maxHeight: Float,
                           gap: Float, lineGap: Float): List<VerseLine>? {
    if (words.isEmpty() || maxWidth <= 0f || maxHeight <= 0f) return null
    val lines = ArrayList<VerseLine>(2)
    var start = 0
    var width = 0f
    var top = 0f
    var bottom = 0f
    for ((i, word) in words.withIndex()) {
        if (word.width <= 0f || word.width > maxWidth) return null
        val next = width + if (i == start) word.width else gap + word.width
        if (next > maxWidth) {
            if (lines.isNotEmpty()) return null
            lines += VerseLine(start until i, width, top, bottom)
            start = i
            width = 0f
            top = 0f
            bottom = 0f
        }
        if (i != start) width += gap
        width += word.width
        top = minOf(top, word.top)
        bottom = maxOf(bottom, word.bottom)
    }
    lines += VerseLine(start until words.size, width, top, bottom)
    val height = lines.sumOf { (it.bottom - it.top).toDouble() } + lineGap * (lines.size - 1)
    return lines.takeIf { height <= maxHeight }
}

internal object CalendarAyahArt {
    internal data class Word(val glyphs: String, val left: Float, val metrics: VerseWordMetrics)
    internal data class Measured(val words: List<Word>, val lines: List<VerseLine>)

    private data class Key(val id: Int?, val widthDp: Float, val width: Int, val height: Int, val colors: CalendarWidgetColors)
    private val images = object : LruCache<Key, Bitmap>(900_000) {
        override fun sizeOf(key: Key, value: Bitmap) = value.byteCount
    }

    private fun versePaint(ayah: WidgetAyah) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ayah.face
        textSize = VERSE_TEXT_DP
    }

    fun measure(ayah: WidgetAyah, widthDp: Float): Measured? {
        val paint = versePaint(ayah)
        val bounds = Rect()
        val words = ayah.words.map { encoded ->
            paint.getTextBounds(encoded, 0, encoded.length, bounds)
            if (bounds.isEmpty) return null
            val left = minOf(bounds.left.toFloat(), 0f)
            val right = maxOf(bounds.right.toFloat(), paint.measureText(encoded))
            Word(encoded, left, VerseWordMetrics(right - left, bounds.top.toFloat(), bounds.bottom.toFloat()))
        }
        val lines = fitVerseLines(words.map { it.metrics }, widthDp - 2 * SIDE_DP,
            VERSE_AREA_DP, WORD_GAP_DP, LINE_GAP_DP) ?: return null
        return Measured(words, lines)
    }

    fun render(ayah: WidgetAyah?, widthDp: Float, width: Int, height: Int,
               colors: CalendarWidgetColors): Bitmap {
        val key = Key(ayah?.ref?.globalAyahIndex, widthDp, width, height, colors)
        images.get(key)?.let { return it }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(width / widthDp, height.toFloat() / AYAH_BAND_DP)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.panel }
        val box = RectF(1f, 1f, widthDp - 1f, AYAH_BAND_DP - 1f)
        canvas.drawRoundRect(box, 10f, 10f, paint)
        paint.color = colors.ornament
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(box, 10f, 10f, paint)
        label(canvas, "آية اليوم", widthDp, 11f, 12f, colors.ornament)

        val measured = ayah?.let { measure(it, widthDp) }
        if (ayah != null && measured != null) {
            val ink = versePaint(ayah)
            // Tint the COLR layer as a whole for contrast in the app's selected palette.
            val tint = Paint().apply { colorFilter = PorterDuffColorFilter(colors.ink, PorterDuff.Mode.SRC_IN) }
            val layer = canvas.saveLayer(0f, 18f, widthDp, 61f, tint)
            val heightDp = measured.lines.sumOf { (it.bottom - it.top).toDouble() }.toFloat() +
                LINE_GAP_DP * (measured.lines.size - 1)
            var top = 19f + (VERSE_AREA_DP - heightDp) / 2f
            for (line in measured.lines) {
                val baseline = top - line.top
                var right = (widthDp + line.width) / 2f
                for (index in line.indices) {
                    val word = measured.words[index]
                    canvas.drawText(word.glyphs, right - word.metrics.width - word.left, baseline, ink)
                    right -= word.metrics.width + WORD_GAP_DP
                }
                top += line.bottom - line.top + LINE_GAP_DP
            }
            canvas.restoreToCount(layer)
            label(canvas, ayah.caption, widthDp, 69f, 11f, colors.ink)
        } else {
            label(canvas, "ستظهر الآية عند التحديث", widthDp, 43f, 13f, colors.ink)
        }
        images.put(key, bitmap)
        return bitmap
    }

    private fun label(canvas: Canvas, value: String, widthDp: Float, centerY: Float, size: Float, color: Int) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color }
        val width = (widthDp - 2 * SIDE_DP).roundToInt()
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false).setMaxLines(1).build()
        canvas.save()
        canvas.translate((widthDp - width) / 2f, centerY - layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }
}
