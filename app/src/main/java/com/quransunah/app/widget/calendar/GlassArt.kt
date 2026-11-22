package com.quransunah.app.widget.calendar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.quransunah.app.R
import com.quransunah.app.ui.theme.PaperPaletteId
import com.quransunah.app.ui.theme.PaperPalettes
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Bitmap size for a widget of [width] x [height] dp, capped so RemoteViews stay small. */
data class WidgetSize(val width: Int, val height: Int) {
    companion object {
        fun fromDp(width: Float, height: Float, pixelBudget: Float = 260_000f): WidgetSize {
            val safeWidth = width.coerceIn(60f, 800f)
            val safeHeight = height.coerceIn(40f, 600f)
            val ratio = min(2.5f, sqrt(pixelBudget / (safeWidth * safeHeight)))
            return WidgetSize((safeWidth * ratio).roundToInt().coerceAtLeast(1), (safeHeight * ratio).roundToInt().coerceAtLeast(1))
        }
    }
}

/** Glass colours: a translucent tint of the current app palette, white ink with a soft shadow. */
internal data class GlassColors(val tint: Int, val ink: Int, val soft: Int, val border: Int, val shadow: Int) {
    companion object {
        fun resolve(id: PaperPaletteId, night: Boolean): GlassColors {
            val (deep, bright) = PaperPalettes.swatchGradient(id)
            val base = ColorUtils.blendARGB(deep.toArgb(), bright.toArgb(), if (night) .15f else .35f)
            return GlassColors(
                tint = base or 0xFF000000.toInt(),
                ink = 0xFFFFFFFF.toInt(),
                soft = 0xE0FFFFFF.toInt(),
                border = 0x80FFFFFF.toInt(),
                shadow = 0x8C000000.toInt(),
            )
        }
    }
}

internal object GlassLayout {
    // Fractions shared with the XML layouts (weights), so tap areas and the clock slot line up.
    const val DAY_GREETING_END = .21f
    const val DAY_CLOCK_END = .48f
    const val CLOCK_DAY_END = .30f
    const val CLOCK_TIME_END = .64f
}

internal object GlassArt {
    /** Same pattern and digits as the widget's TextClock (the phone's locale). */
    fun timeText(time: ZonedDateTime, twentyFour: Boolean): String {
        val locale = Locale.getDefault()
        return DateTimeFormatter.ofPattern(if (twentyFour) "HH:mm" else "h:mm", locale)
            .withDecimalStyle(java.time.format.DecimalStyle.of(locale)).format(time)
    }

    fun hijriLine(day: CalendarSnapshot) =
        "${day.hijri.day} ${WidgetText.hijriNames[day.hijri.month - 1]} ${day.hijri.year}".arabicDigits()

    fun gregorianLine(day: CalendarSnapshot, levantine: Boolean): String {
        val names = if (levantine) WidgetText.levantine else WidgetText.international
        return "${day.date.dayOfMonth} ${names[day.date.monthValue - 1]} ${day.date.year}".arabicDigits()
    }

    /** Screen-reader text; month names follow the widget's Levantine / يناير choice like the drawn glyphs. */
    fun description(day: CalendarSnapshot, levantine: Boolean): String =
        listOf(day.greeting.label, WidgetText.weekdays[day.weekdayIndex], hijriLine(day), gregorianLine(day, levantine)).joinToString("، ")

    /** Unified design: greeting, day, clock slot, dates, hairline and the daily ayah. */
    fun day(context: Context, size: WidgetSize, dp: Float, alpha: Float, colors: GlassColors,
            day: CalendarSnapshot, levantine: Boolean, ayah: WidgetDailyAyah?, ayahLabel: String): Bitmap {
        val (bitmap, art) = canvas(context, size, dp, colors)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        art.glass(alpha)
        art.calligraphy(day.greeting.glyph, RectF(w * .30f, h * .045f, w * .70f, h * (GlassLayout.DAY_GREETING_END - .02f)))
        art.calligraphy(AndroidGlyphMap.weekdays[(day.weekdayIndex + 1) % 7],
            RectF(w * .55f, h * (GlassLayout.DAY_GREETING_END + .015f), w * .93f, h * (GlassLayout.DAY_CLOCK_END - .01f)))
        art.hijriDate(day, RectF(w * .04f, h * .485f, w * .52f, h * .575f))
        art.gregorianDate(day, levantine, RectF(w * .04f, h * .575f, w * .52f, h * .665f))
        art.hairline(w * .06f, w * .94f, h * .685f)
        art.ayahBlock(ayah, ayahLabel, RectF(w * .05f, h * .70f, w * .95f, h * .965f))
        return bitmap
    }

    /** Compact clock/date design (design 2). The time itself goes in the clock slot. */
    fun clock(context: Context, size: WidgetSize, dp: Float, alpha: Float, colors: GlassColors,
              day: CalendarSnapshot, levantine: Boolean): Bitmap {
        val (bitmap, art) = canvas(context, size, dp, colors)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        art.glass(alpha)
        art.calligraphy(AndroidGlyphMap.weekdays[(day.weekdayIndex + 1) % 7],
            RectF(w * .28f, h * .06f, w * .72f, h * (GlassLayout.CLOCK_DAY_END - .01f)))
        art.hijriDate(day, RectF(w * .06f, h * .645f, w * .94f, h * .795f))
        art.gregorianDate(day, levantine, RectF(w * .06f, h * .795f, w * .94f, h * .945f))
        return bitmap
    }

    /** 4x1 daily ayah design (design 2). */
    fun ayah(context: Context, size: WidgetSize, dp: Float, alpha: Float, colors: GlassColors,
             ayah: WidgetDailyAyah?, ayahLabel: String): Bitmap {
        val (bitmap, art) = canvas(context, size, dp, colors)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        art.glass(alpha)
        val pad = min(10f * dp, h * .10f)
        art.ayahBlock(ayah, ayahLabel, RectF(w * .04f, pad, w * .96f, h - pad))
        return bitmap
    }

    /** Clock text for the configure preview; the placed widget uses TextClock with the same pattern. */
    fun time(context: Context, width: Int, height: Int, dp: Float, colors: GlassColors,
             time: ZonedDateTime, twentyFour: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val art = Painter(context, Canvas(bitmap), dp, colors)
        val w = width.toFloat()
        val h = height.toFloat()
        val text = timeText(time, twentyFour)
        art.line(text, RectF(w * .04f, h * .08f, w * .96f, h * .92f), h * .78f, colors.ink, bold = true)
        return bitmap
    }

    private fun canvas(context: Context, size: WidgetSize, dp: Float, colors: GlassColors): Pair<Bitmap, Painter> {
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        return bitmap to Painter(context, Canvas(bitmap), dp, colors)
    }

    private class Painter(context: Context, private val canvas: Canvas, private val dp: Float, private val colors: GlassColors) {
        private val w = canvas.width.toFloat()
        private val h = canvas.height.toFloat()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bounds = Rect()
        private val context = context
        // The calligraphy is split into two faces: letter bodies (white) and marks — dots, tashkeel, ornaments (gold).
        private val calligraphyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.quran_calendar_elgharib_body)
            fontFeatureSettings = "'liga' 1"
        }
        private val marksPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.quran_calendar_elgharib_marks)
            fontFeatureSettings = "'liga' 1"
        }
        private val markBounds = Rect()
        private val uiFace = Typeface.create("sans-serif", Typeface.NORMAL)
        private val uiBold = Typeface.create("sans-serif-medium", Typeface.BOLD)

        fun glass(alpha: Float) {
            val inset = .75f * dp
            val box = RectF(inset, inset, w - inset, h - inset)
            val radius = min(22f * dp, min(w, h) / 2f)
            paint.style = Paint.Style.FILL
            paint.color = ColorUtils.setAlphaComponent(colors.tint, (alpha.coerceIn(0f, 1f) * 255).roundToInt())
            canvas.drawRoundRect(box, radius, radius, paint)
            // A faint top sheen keeps the frosted look without any ornament.
            paint.shader = LinearGradient(0f, 0f, 0f, h * .6f, 0x24FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(box, radius, radius, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (dp * 1f).coerceAtLeast(1f)
            paint.color = colors.border
            canvas.drawRoundRect(box, radius, radius, paint)
            paint.style = Paint.Style.FILL
        }

        fun hairline(left: Float, right: Float, y: Float) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (dp * .6f).coerceAtLeast(1f)
            paint.color = 0x59FFFFFF
            canvas.drawLine(left, y, right, y, paint)
            paint.style = Paint.Style.FILL
        }

        /** Calligraphy glyph scaled to fit [box], with the shared text shadow. */
        fun calligraphy(value: String, box: RectF, align: Float = .5f): Float {
            val size = calligraphySize(value) ?: return 0f
            val factor = min(box.width() / size.width(), box.height() / size.height())
            val drawnWidth = size.width() * factor
            val cx = box.left + (box.width() - drawnWidth) * align + drawnWidth / 2f
            calligraphyPaint.color = colors.ink
            calligraphyPaint.setShadowLayer(2.2f * dp / factor, 0f, .8f * dp / factor, colors.shadow)
            marksPaint.color = GOLD
            marksPaint.setShadowLayer(1.6f * dp / factor, 0f, .6f * dp / factor, colors.shadow)
            canvas.save()
            canvas.translate(cx, box.centerY())
            canvas.scale(factor, factor)
            canvas.drawText(value, -size.exactCenterX(), -size.exactCenterY(), calligraphyPaint)
            canvas.drawText(value, -size.exactCenterX(), -size.exactCenterY(), marksPaint)
            canvas.restore()
            return drawnWidth
        }

        /** Union of body and mark bounds at 128px. */
        private fun calligraphySize(value: String): Rect? {
            calligraphyPaint.textSize = 128f
            marksPaint.textSize = 128f
            calligraphyPaint.getTextBounds(value, 0, value.length, bounds)
            marksPaint.getTextBounds(value, 0, value.length, markBounds)
            val union = Rect(bounds)
            if (!markBounds.isEmpty) union.union(markBounds)
            return union.takeIf { !it.isEmpty }
        }

        /** «١٢ [month] ١٤٤٨»: plain numerals beside a calligraphy month. */
        fun hijriDate(day: CalendarSnapshot, box: RectF) {
            val month = checkNotNull(context.getDrawable(HIJRI_MONTHS[day.hijri.month - 1])).mutate()
            dateRow(day.hijri.day, day.hijri.year, box) { area, measureOnly ->
                val ratio = month.intrinsicWidth.toFloat() / month.intrinsicHeight
                val width = min(area.width(), area.height() * ratio)
                if (!measureOnly) shadowedDrawable(month, RectF(area.left, area.top, area.left + width, area.bottom))
                width
            }
        }

        fun gregorianDate(day: CalendarSnapshot, levantine: Boolean, box: RectF) {
            val names = if (levantine) AndroidGlyphMap.levantine else AndroidGlyphMap.gregorian
            val glyph = names[day.date.monthValue - 1]
            dateRow(day.date.dayOfMonth, day.date.year, box) { area, measureOnly ->
                val size = calligraphySize(glyph) ?: return@dateRow 0f
                val width = min(area.width(), area.height() * size.width() / size.height())
                if (!measureOnly) calligraphy(glyph, RectF(area.left, area.top, area.left + width, area.bottom))
                width
            }
        }

        /** Lays out day · month · year right-to-left, centred in [box]. Month height stays legible. */
        private fun dateRow(dayNumber: Int, year: Int, box: RectF, month: (RectF, Boolean) -> Float) {
            val numberSize = box.height() * .62f
            val brush = brush(numberSize, colors.soft, uiFace)
            val dayText = dayNumber.toString().arabicDigits()
            val yearText = year.toString().arabicDigits()
            val gap = box.height() * .28f
            val monthBox = RectF(0f, 0f, box.width() * .62f, box.height() * 1.05f)
            val monthWidth = month(monthBox, true)
            var total = brush.measureText(dayText) + brush.measureText(yearText) + monthWidth + gap * 2
            val scale = if (total > box.width()) box.width() / total else 1f
            brush.textSize *= scale
            val g = gap * scale
            val mw = monthWidth * scale
            total = brush.measureText(dayText) + brush.measureText(yearText) + mw + g * 2
            var right = box.centerX() + total / 2f
            val fm = brush.fontMetrics
            val baseline = box.centerY() - (fm.ascent + fm.descent) / 2f
            brush.textAlign = Paint.Align.RIGHT
            canvas.drawText(dayText, right, baseline, brush)
            right -= brush.measureText(dayText) + g
            val mh = monthBox.height() * scale
            month(RectF(right - mw, box.centerY() - mh / 2f, right, box.centerY() + mh / 2f), false)
            right -= mw + g
            canvas.drawText(yearText, right, baseline, brush)
        }

        /** Vector month (white body, gold marks) with the shared soft shadow. */
        private fun shadowedDrawable(drawable: android.graphics.drawable.Drawable, box: RectF) {
            val bw = box.width().roundToInt().coerceAtLeast(1)
            val bh = box.height().roundToInt().coerceAtLeast(1)
            val layer = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, bw, bh)
            drawable.draw(Canvas(layer))
            val offset = IntArray(2)
            val blur = Paint().apply { maskFilter = android.graphics.BlurMaskFilter(1.8f * dp, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            val shadow = layer.extractAlpha(blur, offset)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.shadow }
            canvas.drawBitmap(shadow, box.left + offset[0], box.top + offset[1] + .6f * dp, shadowPaint)
            canvas.drawBitmap(layer, box.left, box.top, null)
        }

        /** One centred line, shrunk to the box width when needed. */
        fun line(value: String, box: RectF, size: Float, color: Int, bold: Boolean = false, face: Typeface? = null) {
            val brush = brush(size, color, face ?: if (bold) uiBold else uiFace)
            val width = brush.measureText(value)
            if (width > box.width()) brush.textSize *= box.width() / width
            val fm = brush.fontMetrics
            val baseline = box.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(value, box.centerX(), baseline, brush)
        }

        fun ayahBlock(ayah: WidgetDailyAyah?, label: String, box: RectF) {
            val labelH = min(box.height() * .2f, 15f * dp)
            val captionH = if (ayah != null) min(box.height() * .19f, 14f * dp) else 0f
            line(label, RectF(box.left, box.top, box.right, box.top + labelH), labelH * .8f, colors.soft)
            if (ayah == null) return
            val textBox = RectF(box.left, box.top + labelH, box.right, box.bottom - captionH)
            if (ayah.pageFace != null && ayah.glyphWords.isNotEmpty()) glyphParagraph(ayah.glyphWords, ayah.pageFace, textBox)
            else paragraph(ayah.text, ayah.face, textBox)
            line(ayah.caption, RectF(box.left, box.bottom - captionH, box.right, box.bottom), captionH * .78f, colors.soft)
        }

        /** Ayah text: the largest size whose lines fit the box, ellipsized only as a last resort. */
        private fun paragraph(text: String, face: Typeface?, box: RectF) {
            val width = box.width().toInt().coerceAtLeast(1)
            var size = min(26f * dp, box.height() * .62f)
            val minSize = 10f * dp
            var layout: StaticLayout
            while (true) {
                layout = build(text, face, size, width, Int.MAX_VALUE)
                if (layout.height <= box.height() || size <= minSize) break
                size = (size * .92f).coerceAtLeast(minSize)
            }
            if (layout.height > box.height()) {
                val lineH = layout.height.toFloat() / layout.lineCount.coerceAtLeast(1)
                val lines = (box.height() / lineH).toInt().coerceAtLeast(1)
                layout = build(text, face, size, width, lines)
            }
            canvas.save()
            canvas.translate(box.left, box.centerY() - layout.height / 2f)
            layout.draw(canvas)
            canvas.restore()
        }

        /** Madinah page-font glyph words, wrapped and sized like the Home daily-ayah dialog. */
        private fun glyphParagraph(words: List<String>, face: Typeface, box: RectF) {
            val brush = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = face
                color = colors.ink
                textAlign = Paint.Align.CENTER
            }
            fun wrap(size: Float): List<String> {
                brush.textSize = size
                val lines = ArrayList<String>(4)
                val current = StringBuilder()
                for (word in words) {
                    val trial = current.toString() + word
                    if (current.isNotEmpty() && brush.measureText(trial) > box.width()) {
                        lines += current.toString(); current.clear()
                    }
                    current.append(word)
                }
                if (current.isNotEmpty()) lines += current.toString()
                return lines
            }
            fun height(lines: List<String>, size: Float) = lines.size * size * 1.18f
            var lo = 8f * dp
            var hi = min(30f * dp, box.height())
            var best = lo
            repeat(14) {
                val mid = (lo + hi) / 2f
                val lines = wrap(mid)
                val fits = height(lines, mid) <= box.height() && lines.all { brush.measureText(it) <= box.width() + 1f }
                if (fits) { best = mid; lo = mid } else hi = mid
            }
            var lines = wrap(best)
            val pitch = best * 1.18f
            val maxLines = (box.height() / pitch).toInt().coerceAtLeast(1)
            if (lines.size > maxLines) lines = lines.take(maxLines)
            brush.textSize = best
            val fm = brush.fontMetrics
            // Draw into a layer first: QCF4 faces are colour fonts, and the widget shows the ayah in plain white.
            val layer = Bitmap.createBitmap(box.width().roundToInt().coerceAtLeast(1),
                box.height().roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val layerCanvas = Canvas(layer)
            var top = layer.height / 2f - lines.size * pitch / 2f
            for (line in lines) {
                val baseline = top + pitch / 2f - (fm.ascent + fm.descent) / 2f
                layerCanvas.drawText(line, layer.width / 2f, baseline, brush)
                top += pitch
            }
            whiten(layer)
            drawWithShadow(layer, box.left, box.top)
        }

        /**
         * Monochrome white: every colour layer (tajweed, marker ornament, digits) becomes white, keeping only
         * light ink. Dark fills such as the marker disc fade out so the digits stay readable on the glass.
         */
        private fun whiten(layer: Bitmap) {
            val pixels = IntArray(layer.width * layer.height)
            layer.getPixels(pixels, 0, layer.width, 0, 0, layer.width, layer.height)
            for (i in pixels.indices) {
                val c = pixels[i]
                val a = c ushr 24
                if (a == 0) continue
                // Colours are premultiplied-free here (getPixels returns unpremultiplied ARGB).
                val lum = (0.2126f * ((c shr 16) and 0xFF) + 0.7152f * ((c shr 8) and 0xFF) + 0.0722f * (c and 0xFF)) / 255f
                val t = ((lum - .22f) / .30f).coerceIn(0f, 1f)
                val k = t * t * (3f - 2f * t)
                pixels[i] = ((a * k).roundToInt() shl 24) or 0xFFFFFF
            }
            layer.setPixels(pixels, 0, layer.width, 0, 0, layer.width, layer.height)
        }

        private fun drawWithShadow(layer: Bitmap, left: Float, top: Float) {
            val offset = IntArray(2)
            val blur = Paint().apply { maskFilter = android.graphics.BlurMaskFilter(1.8f * dp, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            val shadow = layer.extractAlpha(blur, offset)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.shadow }
            canvas.drawBitmap(shadow, left + offset[0], top + offset[1] + .6f * dp, shadowPaint)
            canvas.drawBitmap(layer, left, top, null)
        }

        private fun build(text: String, face: Typeface?, size: Float, width: Int, maxLines: Int): StaticLayout {
            val brush = brush(size, colors.ink, face ?: uiFace).apply { textAlign = Paint.Align.LEFT }
            return StaticLayout.Builder.obtain(text, 0, text.length, brush, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.05f)
                .setMaxLines(maxLines)
                .setEllipsize(if (maxLines == Int.MAX_VALUE) null else TextUtils.TruncateAt.END)
                .build()
        }

        private fun brush(size: Float, color: Int, face: Typeface) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = face
            textAlign = Paint.Align.CENTER
            setShadowLayer(2f * dp, 0f, .7f * dp, colors.shadow)
        }
    }
}

private const val GOLD = 0xFFF0A030.toInt()

private val HIJRI_MONTHS = intArrayOf(
    R.drawable.quran_calendar_hijri_01, R.drawable.quran_calendar_hijri_02, R.drawable.quran_calendar_hijri_03,
    R.drawable.quran_calendar_hijri_04, R.drawable.quran_calendar_hijri_05, R.drawable.quran_calendar_hijri_06,
    R.drawable.quran_calendar_hijri_07, R.drawable.quran_calendar_hijri_08, R.drawable.quran_calendar_hijri_09,
    R.drawable.quran_calendar_hijri_10, R.drawable.quran_calendar_hijri_11, R.drawable.quran_calendar_hijri_12,
)

internal object WidgetText {
    val weekdays = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    val levantine = listOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول",
        "تشرين الأول", "تشرين الثاني", "كانون الأول")
    val international = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر",
        "أكتوبر", "نوفمبر", "ديسمبر")
    val hijriNames = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
}
