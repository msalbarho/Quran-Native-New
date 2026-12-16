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
import com.quransunah.app.core.AppLog
import com.quransunah.app.ui.theme.PaperPaletteId
import com.quransunah.app.ui.theme.PaperPalettes
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Bitmap size for a widget of [width] x [height] dp, with up to twice the previous raster resolution on each axis. */
data class WidgetSize(val width: Int, val height: Int) {
    companion object {
        fun fromDp(width: Float, height: Float, pixelBudget: Float = 1_040_000f): WidgetSize {
            val safeWidth = width.coerceIn(60f, 800f)
            val safeHeight = height.coerceIn(40f, 600f)
            val ratio = min(5f, sqrt(pixelBudget / (safeWidth * safeHeight)))
            return WidgetSize((safeWidth * ratio).roundToInt().coerceAtLeast(1), (safeHeight * ratio).roundToInt().coerceAtLeast(1))
        }
    }
}

private object GlassColors {
    const val INK = 0xFFFFFFFF.toInt()
    const val SOFT = 0xE0FFFFFF.toInt()
    const val SHADOW = 0x8C000000.toInt()
}

internal data class GlassTint(val top: Int, val bottom: Int) {
    companion object {
        fun resolve(palette: PaperPaletteId, night: Boolean): GlassTint {
            val (deep, light) = PaperPalettes.swatchGradient(palette)
            return GlassTint(
                ColorUtils.blendARGB(deep.toArgb(), light.toArgb(), if (night) .14f else .27f),
                ColorUtils.blendARGB(deep.toArgb(), android.graphics.Color.BLACK, if (night) .44f else .30f),
            )
        }
    }
}

/** Fractions mirrored by the clock and ayah hit-area weights in the RemoteViews layouts. */
internal enum class GlassLayout(
    val greetingEnd: Float,
    val clockStart: Float,
    val clockEnd: Float,
    val ayahStart: Float?,
) {
    // The long widget greeting (about 5.5:1) shares the day name's horizontal box and is drawn 12% smaller than
    // its band (see calendar()), so it comes out slightly narrower than the day name below it.
    WITH_GREETING(.14f, .34f, .48f, .74f),
    WITHOUT_GREETING(0f, .24f, .40f, null),
}

internal object GlassArt {
    @Volatile private var widgetFace: Typeface? = null

    /**
     * The widget lettering face. Never throws: if res/font/widget_font cannot be loaded the widget is still
     * drawn (with the platform default face) instead of crashing the launcher's widget host.
     */
    private fun widgetTypeface(context: Context): Typeface {
        widgetFace?.let { return it }
        val loaded = try {
            ResourcesCompat.getFont(context, R.font.widget_font)
        } catch (e: Exception) {
            AppLog.e("GlassArt", "widget font failed to load; using the default typeface", e)
            null
        }
        if (loaded == null) {
            AppLog.w("GlassArt", "widget font unavailable; using the default typeface")
            return Typeface.DEFAULT
        }
        widgetFace = loaded
        return loaded
    }

    private const val AYAH_TEXT_SCALE = .88f
    /** Must match MONTH_HEIGHT_SCALE in tools/build_widget_font.py: the month glyphs are drawn this much taller. */
    private const val MONTH_HEIGHT_SCALE = 1.22f
    // Matches the TextClock weight in glass_widget_clock_slot.xml.
    const val CLOCK_DIGIT_WIDTH = .48f
    const val CLOCK_DIGIT_PADDING_DP = 2f

    /** Same pattern and digits as the widget's TextClock (the phone's locale). */
    fun timeText(time: ZonedDateTime, twentyFour: Boolean): String {
        val locale = Locale.getDefault()
        return DateTimeFormatter.ofPattern(if (twentyFour) "HH:mm" else "hh:mm", locale)
            .withDecimalStyle(java.time.format.DecimalStyle.of(locale)).format(time)
    }

    fun hijriLine(day: CalendarSnapshot) =
        "${day.hijri.day} ${WidgetText.hijriNames[day.hijri.month - 1]} ${day.hijri.year}".arabicDigits()

    fun gregorianLine(day: CalendarSnapshot, levantine: Boolean): String {
        val names = if (levantine) WidgetText.levantine else WidgetText.international
        return "${day.date.dayOfMonth} ${names[day.date.monthValue - 1]} ${day.date.year}".arabicDigits()
    }

    /** Screen-reader text; month names follow the widget's Levantine / يناير choice like the drawn glyphs. */
    fun description(context: Context, day: CalendarSnapshot, levantine: Boolean, showGreeting: Boolean): String =
        listOfNotNull(
            context.getString(day.greeting.labelRes).takeIf { showGreeting }, WidgetText.weekdays[day.weekdayIndex],
            hijriLine(day), gregorianLine(day, levantine),
        ).joinToString("، ")

    fun calendar(
        context: Context, size: WidgetSize, dp: Float,
        day: CalendarSnapshot, levantine: Boolean, ayah: WidgetDailyAyah?, ayahLabel: String,
        layout: GlassLayout, tint: GlassTint, density: Float,
    ): Bitmap {
        val (bitmap, art) = canvas(context, size, dp)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        art.glass(tint, density)
        if (layout.greetingEnd > 0f) {
            art.frostCard(RectF(w * .05f, h * .017f, w * .95f, h * (layout.greetingEnd + .008f)))
            // Drawn 12% smaller than its band, centred, so it is slightly narrower than the day name below it.
            val greetingBox = RectF(w * .075f, h * .025f, w * .925f, h * layout.greetingEnd).apply {
                inset(width() * .06f, height() * .06f)
            }
            art.calligraphy(day.greeting.widgetGlyph, greetingBox)
        }
        val dayTop = h * (layout.greetingEnd + .025f)
        val dayBottom = h * (layout.clockStart - .016f)
        art.frostCard(RectF(w * .05f, dayTop, w * .95f, dayBottom))
        art.calligraphy(
            AndroidGlyphMap.weekdays[day.weekdayIndex],
            RectF(w * .075f, dayTop + h * .008f, w * .925f, dayBottom - h * .008f),
        )
        val clockTop = h * layout.clockStart
        val clockBottom = h * layout.clockEnd
        art.frostCard(RectF(w * .05f, clockTop, w * .95f, clockBottom))
        art.calligraphy(
            AndroidGlyphMap.ClockLabel,
            RectF(w * .54f, clockTop + h * .008f, w * .88f, clockBottom - h * .008f),
        )
        art.calligraphy(":", RectF(w * .485f, clockTop, w * .53f, clockBottom).apply {
            inset(0f, height() * .27f)
        })
        val top = h * (layout.clockEnd + .015f)
        val bottom = h * (layout.ayahStart?.minus(.015f) ?: .94f)
        art.hijriDate(day, RectF(w * .515f, top, w * .95f, bottom))
        art.gregorianDate(day, levantine, RectF(w * .05f, top, w * .485f, bottom))
        layout.ayahStart?.let { start ->
            art.frostCard(RectF(w * .05f, h * start, w * .95f, h * .977f))
            art.ayahBlock(ayah, ayahLabel, RectF(w * .065f, h * (start + .009f), w * .935f, h * .965f))
        }
        return bitmap
    }

    /** 4x1 daily ayah design (design 2). */
    fun ayah(context: Context, size: WidgetSize, dp: Float,
             ayah: WidgetDailyAyah?, ayahLabel: String, tint: GlassTint, density: Float): Bitmap {
        val (bitmap, art) = canvas(context, size, dp)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        art.glass(tint, density)
        art.frostCard(RectF(w * .025f, h * .05f, w * .975f, h * .95f))
        val pad = min(10f * dp, h * .10f)
        art.ayahBlock(ayah, ayahLabel, RectF(w * .04f, pad, w * .96f, h - pad))
        return bitmap
    }

    /** Clock text for the configure preview; the placed widget uses TextClock with the same pattern. */
    fun time(context: Context, width: Int, height: Int, dp: Float,
             time: ZonedDateTime, twentyFour: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val art = Painter(context, Canvas(bitmap), dp)
        val w = width.toFloat()
        val h = height.toFloat()
        val text = timeText(time, twentyFour)
        art.line(
            text, RectF(0f, h * .08f, w - CLOCK_DIGIT_PADDING_DP * dp, h * .92f),
            clockTextSize(w, h), GlassColors.INK, bold = true, align = Paint.Align.RIGHT,
        )
        return bitmap
    }

    fun clockTextSize(width: Float, height: Float): Float = min(height * .70f, width * .88f / 2.8f)

    private fun canvas(context: Context, size: WidgetSize, dp: Float): Pair<Bitmap, Painter> {
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        return bitmap to Painter(context, Canvas(bitmap), dp)
    }

    private class Painter(context: Context, private val canvas: Canvas, private val dp: Float) {
        private val w = canvas.width.toFloat()
        private val h = canvas.height.toFloat()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bounds = Rect()
        private val calendarFace = widgetTypeface(context)
        private val calligraphyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = calendarFace
        }
        private val uiFace = Typeface.create("sans-serif", Typeface.NORMAL)
        private val uiBold = Typeface.create("sans-serif-medium", Typeface.BOLD)

        fun glass(tint: GlassTint, density: Float) {
            val box = RectF(0f, 0f, w, h)
            val radius = min(22f * dp, min(w, h) / 2f)
            paint.style = Paint.Style.FILL
            val alpha = (density.coerceIn(0f, 1f) * 255).roundToInt()
            paint.shader = LinearGradient(
                0f, 0f, 0f, h,
                ColorUtils.setAlphaComponent(tint.top, alpha),
                ColorUtils.setAlphaComponent(tint.bottom, alpha),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(box, radius, radius, paint)
            paint.shader = null
        }

        fun frostCard(box: RectF) {
            val radius = min(10f * dp, box.height() * .22f)
            val shadow = RectF(box).apply { offset(0f, dp) }
            paint.color = 0x24000000
            paint.maskFilter = android.graphics.BlurMaskFilter(dp * 1.6f, android.graphics.BlurMaskFilter.Blur.NORMAL)
            canvas.drawRoundRect(shadow, radius, radius, paint)
            paint.maskFilter = null
            paint.color = 0x15FFFFFF
            canvas.drawRoundRect(box, radius, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp * .65f
            paint.color = 0x28FFFFFF
            canvas.drawRoundRect(box, radius, radius, paint)
            paint.style = Paint.Style.FILL
        }

        /** Calligraphy glyph scaled to fit [box], with the shared text shadow. */
        fun calligraphy(value: String, box: RectF) {
            val size = calligraphySize(value) ?: return
            val factor = min(box.width() / size.width(), box.height() / size.height())
            calligraphyPaint.color = GlassColors.INK
            calligraphyPaint.setShadowLayer(1.1f * dp / factor, 0f, .8f * dp / factor, GlassColors.SHADOW)
            canvas.save()
            canvas.translate(box.centerX(), box.centerY())
            canvas.scale(factor, factor)
            canvas.drawText(value, -size.exactCenterX(), -size.exactCenterY(), calligraphyPaint)
            canvas.restore()
        }

        /** Bounds of the complete calligraphy glyph at 128px. */
        private fun calligraphySize(value: String): Rect? {
            calligraphyPaint.textSize = 128f
            calligraphyPaint.getTextBounds(value, 0, value.length, bounds)
            return bounds.takeUnless { it.isEmpty }
        }

        fun hijriDate(day: CalendarSnapshot, box: RectF) =
            dateColumn(day.hijri.day, day.hijri.year, AndroidGlyphMap.hijri[day.hijri.month - 1], box)

        fun gregorianDate(day: CalendarSnapshot, levantine: Boolean, box: RectF) {
            val names = if (levantine) AndroidGlyphMap.levantine else AndroidGlyphMap.gregorian
            dateColumn(day.date.dayOfMonth, day.date.year, names[day.date.monthValue - 1], box)
        }

        private fun dateColumn(dayNumber: Int, year: Int, month: String, box: RectF) {
            frostCard(box)
            val rowHeight = box.height() / 3f
            val left = box.left + box.width() * .08f
            val right = box.right - box.width() * .08f
            val first = box.top + rowHeight
            val second = first + rowHeight
            calligraphy(dayNumber.toString().arabicDigits(), RectF(left, box.top + rowHeight * .20f, right, first - rowHeight * .20f))
            // The month lettering is drawn 22% taller than its row slot (see MONTH_HEIGHT_SCALE in tools/build_widget_font.py);
            // the slot grows with it, about its centre, so the fit-to-box scaling does not cancel the taller glyphs.
            val monthBox = RectF(left, first + rowHeight * .08f, right, second - rowHeight * .08f)
                .apply { inset(0f, -height() * (MONTH_HEIGHT_SCALE - 1f) / 2f) }
            calligraphy(month, monthBox)
            calligraphy(year.toString().arabicDigits(), RectF(left, second + rowHeight * .22f, right, box.bottom - rowHeight * .22f))
        }

        /** One centred line, shrunk to the box width when needed. */
        fun line(
            value: String, box: RectF, size: Float, color: Int, bold: Boolean = false,
            face: Typeface? = null, align: Paint.Align = Paint.Align.CENTER,
        ) {
            val brush = brush(size, color, face ?: if (bold) uiBold else uiFace)
            val width = brush.measureText(value)
            if (width > box.width()) brush.textSize *= box.width() / width
            val fm = brush.fontMetrics
            val baseline = box.centerY() - (fm.ascent + fm.descent) / 2f
            brush.textAlign = align
            canvas.drawText(value, if (align == Paint.Align.RIGHT) box.right else box.centerX(), baseline, brush)
        }

        fun ayahBlock(ayah: WidgetDailyAyah?, label: String, box: RectF) {
            val labelH = min(box.height() * .2f, 15f * dp)
            val captionH = if (ayah != null) min(box.height() * .19f, 14f * dp) else 0f
            line(label, RectF(box.left, box.top, box.right, box.top + labelH), labelH * .8f, GlassColors.SOFT)
            if (ayah == null) return
            val textBox = RectF(box.left, box.top + labelH, box.right, box.bottom - captionH)
            if (ayah.pageFace != null && ayah.glyphWords.isNotEmpty()) glyphParagraph(ayah.glyphWords, ayah.pageFace, textBox)
            else paragraph(ayah.text, ayah.face, textBox)
            line(ayah.caption, RectF(box.left, box.bottom - captionH, box.right, box.bottom), captionH * .78f, GlassColors.SOFT)
        }

        /** Ayah text: draw the complete selected ayah; selection rejects text needing extra lines. */
        private fun paragraph(text: String, face: Typeface?, box: RectF) {
            val width = box.width().toInt().coerceAtLeast(1)
            var size = min(26f * dp, box.height() * .62f)
            val minSize = min(1f, size)
            var layout: StaticLayout
            while (true) {
                layout = build(text, face, size, width, Int.MAX_VALUE)
                if (layout.height <= box.height() || size <= minSize) break
                size = (size * .92f).coerceAtLeast(minSize)
            }
            layout = build(text, face, size * AYAH_TEXT_SCALE, width, Int.MAX_VALUE)
            canvas.save()
            canvas.translate(box.left, box.centerY() - layout.height / 2f)
            layout.draw(canvas)
            canvas.restore()
        }

        /** Madinah page-font glyph words, wrapped and sized like the Home daily-ayah dialog. */
        private fun glyphParagraph(words: List<String>, face: Typeface, box: RectF) {
            val brush = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = face
                color = GlassColors.INK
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
            fun height(lines: List<String>, size: Float) = lines.size * size * 1.36f
            var hi = min(30f * dp, box.height())
            var lo = min(1f, hi)
            var best = lo
            repeat(14) {
                val mid = (lo + hi) / 2f
                val lines = wrap(mid)
                val fits = height(lines, mid) <= box.height() && lines.all { brush.measureText(it) <= box.width() + 1f }
                if (fits) { best = mid; lo = mid } else hi = mid
            }
            val textSize = best * AYAH_TEXT_SCALE
            val lines = wrap(textSize)
            val pitch = textSize * 1.36f
            brush.textSize = textSize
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
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GlassColors.SHADOW }
            canvas.drawBitmap(shadow, left + offset[0], top + offset[1] + .6f * dp, shadowPaint)
            canvas.drawBitmap(layer, left, top, null)
        }

        private fun build(text: String, face: Typeface?, size: Float, width: Int, maxLines: Int): StaticLayout {
            val brush = brush(size, GlassColors.INK, face ?: uiFace).apply { textAlign = Paint.Align.LEFT }
            return StaticLayout.Builder.obtain(text, 0, text.length, brush, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.20f)
                .setMaxLines(maxLines)
                .setEllipsize(null)
                .build()
        }

        private fun brush(size: Float, color: Int, face: Typeface) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = face
            textAlign = Paint.Align.CENTER
            setShadowLayer(2f * dp, 0f, .7f * dp, GlassColors.SHADOW)
        }
    }
}

internal object WidgetText {
    val weekdays = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    val levantine = listOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول",
        "تشرين الأول", "تشرين الثاني", "كانون الأول")
    val international = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر",
        "أكتوبر", "نوفمبر", "ديسمبر")
    val hijriNames = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
}
