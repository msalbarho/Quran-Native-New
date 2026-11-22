package com.quransunah.app.widget.calendar

import com.quransunah.app.R

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.LruCache
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb
import com.quransunah.app.ui.theme.PaperPaletteId
import com.quransunah.app.ui.theme.PaperPalettes
import com.quransunah.app.ui.theme.luxPaper
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal object WidgetArt {
    val weekdays = listOf("الأحد","الاثنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت")
    val international = listOf("يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر")
    val levantine = listOf("كانون الثاني","شباط","آذار","نيسان","أيار","حزيران","تموز","آب","أيلول","تشرين الأول","تشرين الثاني","كانون الأول")
    val hijriNames = listOf("محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة")
    private val hijriDrawables = intArrayOf(R.drawable.quran_calendar_hijri_01,R.drawable.quran_calendar_hijri_02,R.drawable.quran_calendar_hijri_03,
        R.drawable.quran_calendar_hijri_04,R.drawable.quran_calendar_hijri_05,R.drawable.quran_calendar_hijri_06,R.drawable.quran_calendar_hijri_07,R.drawable.quran_calendar_hijri_08,
        R.drawable.quran_calendar_hijri_09,R.drawable.quran_calendar_hijri_10,R.drawable.quran_calendar_hijri_11,R.drawable.quran_calendar_hijri_12)
    private val time24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val time12 = DateTimeFormatter.ofPattern("h:mm", Locale.ROOT)
    private data class ArtKey(val size: WidgetSize, val day: CalendarSnapshot, val palette: CalendarWidgetColors)
    private val cards = object : LruCache<ArtKey, Bitmap>(2_000_000) {
        override fun sizeOf(key: ArtKey, value: Bitmap) = value.byteCount
    }

    fun timeText(time: ZonedDateTime, twentyFour: Boolean) =
        (if (twentyFour) time24 else time12).format(time).arabicDigits()

    fun description(day: CalendarSnapshot): String {
        val month = day.date.monthValue - 1
        return listOf(day.greeting.label, weekdays[day.weekdayIndex],
            "الميلادي ${day.gregorian.numerals}، ${levantine[month]} — ${international[month]}",
            "الهجري ${day.hijri.numerals}، ${hijriNames[day.hijri.month - 1]}").joinToString("، ")
    }

    fun card(context: Context, size: WidgetSize, day: CalendarSnapshot, palette: CalendarWidgetColors): Bitmap {
        val key = ArtKey(size, day, palette)
        cards.get(key)?.let { return it }
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val side = w * .5f
        val edge = min(w, h) * .04f
        val art = Painter(context, canvas, palette)
        val paint = art.paint
        val inset = RectF(1.5f, 1.5f, w-1.5f, h-1.5f)
        paint.shader = LinearGradient(0f, 0f, w*.32f, h,
            intArrayOf(palette.start, palette.end), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(inset, edge * 2.7f, edge * 2.7f, paint)
        paint.shader = null
        run {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (h*.006f).coerceIn(1f, 2f)
            paint.color = palette.ornament
            canvas.drawRoundRect(inset, edge * 2.7f, edge * 2.7f, paint)
            paint.style = Paint.Style.FILL
        }
        run {
            for (x in listOf(edge*1.55f, w-edge*1.55f)) {
                art.star(x, edge*1.45f, edge*.7f, palette.ornament)
                art.star(x, h-edge*1.45f, edge*.52f, palette.ornament)
            }
        }
        run {
            val area = RectF(w*.22f,h*.055f,w*.78f,h*.235f)
            art.text(day.greeting.glyph, area, palette.ink)
            art.rule(w*.095f, w*.213f, h*.147f, edge*.32f, true)
            art.rule(w*.787f, w*.905f, h*.147f, edge*.32f, true)
        }
        art.text(AndroidGlyphMap.weekdays[(day.weekdayIndex + 1) % 7],
            RectF(w*.565f, h*.292f, w*.935f, h*.532f), palette.ink)
        paint.color = ColorUtils.setAlphaComponent(palette.ornament, 115)
        paint.strokeWidth = 1f
        canvas.drawLine(side,h*.285f,side,h*.553f,paint)
        art.star(side,h*.419f,edge*.55f,palette.ornament)
        art.rule(w*.075f,w*.45f,h*.58f,edge*.35f,true)
        art.rule(w*.55f,w*.925f,h*.58f,edge*.35f,true)

        val left = RectF(w*.042f,h*.624f,w*.482f,h*.936f)
        val right = RectF(w*.518f,h*.624f,w*.958f,h*.936f)
        for (box in listOf(left,right)) {
            paint.color = palette.panel
            canvas.drawRoundRect(box,edge,edge,paint)
            paint.color = ColorUtils.setAlphaComponent(palette.ornament, 155)
            paint.strokeWidth = 1f
            paint.style = Paint.Style.STROKE
            canvas.drawRoundRect(box,edge,edge,paint)
            paint.style = Paint.Style.FILL
            art.rule(box.left+box.width()*.09f,box.right-box.width()*.09f,h*.78f,0f,false)
        }
        art.text(day.gregorian.numerals,RectF(left.left+w*.066f,h*.665f,left.right-w*.027f,h*.754f),palette.ink)
        art.text(day.hijri.numerals,RectF(right.left+w*.066f,h*.665f,right.right-w*.027f,h*.754f),palette.ink)
        art.calendarIcon(left.left+w*.037f,h*.709f,edge*.58f,false)
        art.calendarIcon(right.left+w*.037f,h*.709f,edge*.66f,true)
        val month = day.date.monthValue - 1
        val monthArea = RectF(left.left+w*.022f,h*.796f,left.right-w*.022f,h*.914f)
        val gap = monthArea.width()*.04f
        val join = monthArea.left + monthArea.width()*.43f
        art.text(AndroidGlyphMap.gregorian[month], RectF(monthArea.left,monthArea.top,join-gap,monthArea.bottom),palette.ink)
        art.text(AndroidGlyphMap.levantine[month], RectF(join+gap,monthArea.top,monthArea.right,monthArea.bottom),palette.ink)
        paint.color = palette.ornament
        paint.strokeWidth = 1f
        canvas.drawLine(join-gap*.7f,monthArea.centerY(),join+gap*.7f,monthArea.centerY(),paint)
        art.drawable(hijriDrawables[day.hijri.month - 1],RectF(right.left+w*.04f,h*.791f,right.right-w*.04f,h*.919f))
        cards.put(key, bitmap)
        return bitmap
    }

    fun clock(context: Context, size: WidgetSize, time: ZonedDateTime, twentyFour: Boolean, palette: CalendarWidgetColors): Bitmap {
        val w = size.width/2
        val h = (size.height*.32f).roundToInt()
        val bitmap = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val art = Painter(context, Canvas(bitmap), palette)
        val bottom = if (twentyFour) h*.86f else h*.64f
        art.text(timeText(time,twentyFour),RectF(w*.17f,h*.15f,w*.87f,bottom),palette.ink)
        if (!twentyFour) {
            art.arabic(if (time.hour < 12) "صباحًا" else "مساءً",
                RectF(w*.2f,h*.685f,w*.84f,h*.94f),palette.ornament)
        }
        return bitmap
    }

    private class Painter(private val context: Context, private val canvas: Canvas, private val palette: CalendarWidgetColors) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val calligraphy = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.quran_calendar_elgharib)
            fontFeatureSettings = "'liga' 1"
        }
        private val bounds = android.graphics.Rect()

        fun text(value: String, box: RectF, color: Int) {
            calligraphy.textSize = 128f
            calligraphy.getTextBounds(value,0,value.length,bounds)
            if (bounds.isEmpty) return
            val factor = min(box.width()/bounds.width(),box.height()/bounds.height())
            calligraphy.color = color
            canvas.save()
            canvas.translate(box.centerX(),box.centerY())
            canvas.scale(factor,factor)
            canvas.drawText(value,-bounds.exactCenterX(),-bounds.exactCenterY(),calligraphy)
            canvas.restore()
        }

        fun arabic(value: String, box: RectF, color: Int) {
            val brush = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = box.height()*.81f
                this.color = color
                typeface = Typeface.create("serif",Typeface.NORMAL)
            }
            val width = box.width().toInt().coerceAtLeast(1)
            val lineWidth = brush.measureText(value)
            if (lineWidth > width*.9f) brush.textSize *= width*.9f/lineWidth
            val layout = StaticLayout.Builder.obtain(value,0,value.length,brush,width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(1)
                .setTextDirection(TextDirectionHeuristics.RTL).build()
            canvas.save()
            canvas.translate(box.left,box.centerY()-layout.height*.5f)
            layout.draw(canvas)
            canvas.restore()
        }

        fun drawable(resource: Int, box: RectF) {
            val drawable = checkNotNull(context.getDrawable(resource)).mutate()
            drawable.setTint(palette.ink)
            val factor = min(box.width()/drawable.intrinsicWidth,box.height()/drawable.intrinsicHeight)
            val w = drawable.intrinsicWidth*factor
            val h = drawable.intrinsicHeight*factor
            drawable.setBounds((box.centerX()-w/2).roundToInt(),(box.centerY()-h/2).roundToInt(),
                (box.centerX()+w/2).roundToInt(),(box.centerY()+h/2).roundToInt())
            drawable.draw(canvas)
        }

        fun star(x: Float, y: Float, r: Float, color: Int) {
            val shape = Path()
            for (i in 0 until 16) {
                val angle = i*Math.PI/8
                val length = if (i%2==0) r else r*.55f
                val px = x+cos(angle).toFloat()*length
                val py = y+sin(angle).toFloat()*length
                if (i==0) shape.moveTo(px,py) else shape.lineTo(px,py)
            }
            shape.close()
            paint.color = color
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (r*.13f).coerceAtLeast(1f)
            canvas.drawPath(shape,paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(x,y,r*.21f,paint)
        }

        fun rule(left: Float, right: Float, y: Float, r: Float, ornate: Boolean) {
            paint.strokeWidth = 1f
            paint.color = ColorUtils.setAlphaComponent(palette.ornament, 155)
            val mid = (left+right)/2
            if (ornate) {
                canvas.drawLine(left,y,mid-r*1.1f,y,paint)
                canvas.drawLine(mid+r*1.1f,y,right,y,paint)
                star(mid,y,r,palette.ornament)
            } else canvas.drawLine(left,y,right,y,paint)
        }

        fun calendarIcon(x: Float, y: Float, r: Float, dome: Boolean) {
            paint.color = palette.ornament
            paint.strokeWidth = (r*.15f).coerceAtLeast(1f)
            if (dome) {
                val arch = Path().apply {
                    moveTo(x-r,y+r*.65f); cubicTo(x-r,y-r*.2f,x-r*.25f,y-r*.45f,x,y-r)
                    cubicTo(x+r*.25f,y-r*.45f,x+r,y-r*.2f,x+r,y+r*.65f); close()
                }
                canvas.drawPath(arch,paint)
                canvas.drawLine(x-r,y+r,x+r,y+r,paint)
            } else {
                paint.style = Paint.Style.STROKE
                canvas.drawRoundRect(x-r,y-r*.64f,x+r,y+r,r*.18f,r*.18f,paint)
                paint.style = Paint.Style.FILL
                canvas.drawLine(x-r,y-r*.18f,x+r,y-r*.18f,paint)
                for (dx in listOf(-.5f,.0f,.5f)) for (dy in listOf(.22f,.62f)) {
                    canvas.drawCircle(x+r*dx,y+r*dy,r*.09f,paint)
                }
            }
        }
    }
}

data class WidgetSize(val width: Int, val height: Int) {
    companion object {
        fun fromDp(width: Float, height: Float, pixelBudget: Float = 185_000f): WidgetSize {
            val safeWidth = width.coerceIn(150f,800f)
            val safeHeight = height.coerceIn(85f,500f)
            val ratio = min(2f, min(760f/safeWidth, sqrt(pixelBudget/(safeWidth*safeHeight))))
            return WidgetSize((safeWidth*ratio).roundToInt(),(safeHeight*ratio).roundToInt())
        }
    }
}

internal data class CalendarWidgetColors(val start: Int, val end: Int, val panel: Int, val ink: Int, val ornament: Int) {
    companion object {
        fun resolve(id: PaperPaletteId, night: Boolean): CalendarWidgetColors {
            val paper = PaperPalettes.resolve(id, night)
            val (light, tint) = luxPaper(id)
            val start = if (night) paper.pageBackground.toArgb() else light.toArgb()
            val end = if (night) ColorUtils.blendARGB(start, PaperPalettes.swatchGradient(id).first.toArgb(), .32f)
                else tint.toArgb()
            val panel = ColorUtils.blendARGB(start, end, .45f)
            val preferredInk = paper.textStrong.toArgb()
            val ink = if (listOf(start, end, panel).all { ColorUtils.calculateContrast(preferredInk, it) >= 4.5 }) {
                preferredInk
            } else if (ColorUtils.calculateLuminance(panel) < .18) 0xFFFFF9ED.toInt() else 0xFF211810.toInt()
            val ornament = if (night) 0xFFE8BC68.toInt() else 0xFF795214.toInt()
            return CalendarWidgetColors(start, end, panel, ink, ornament)
        }
    }
}
