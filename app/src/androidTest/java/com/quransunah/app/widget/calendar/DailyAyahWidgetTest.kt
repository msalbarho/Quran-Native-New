package com.quransunah.app.widget.calendar

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quransunah.app.core.dailyAyahSlot
import com.quransunah.app.core.loadDailyAyah
import com.quransunah.app.ui.theme.PaperPaletteId
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class DailyAyahWidgetTest {
    @Test fun packagedAyahsStayInSyncAndRenderAtDifferentWidgetSizes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, CalendarWidgetEntryPoint::class.java)
        val repo = entry.mushaf()
        repo.warmup().getOrThrow()
        val day = ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, ZoneId.of("Europe/Berlin"))
        val ayahs = (0 until 6).map { period ->
            val start = day.plusHours(period * 4L)
            val home = repo.loadDailyAyah(dailyAyahSlot(start))
            val widget = repo.loadDailyAyah(dailyAyahSlot(start.plusHours(4).minusMinutes(1)))
            assertEquals(home.ref, widget.ref)
            assertTrue(home.text.isNotBlank())
            home
        }
        assertEquals(6, ayahs.map { it.ref }.toSet().size)

        val longest = ayahs.maxBy { it.text.length }
        val fonts = entry.fonts()
        val pageFace = checkNotNull(fonts.loadExactPageTypeface(longest.page, night = true))
        val sample = WidgetDailyAyah(
            longest.slot, "ar", longest.text, "Caption", fonts.loadUthmanicTypeface(), pageFace, longest.glyphWords,
        )
        val tint = GlassTint.resolve(PaperPaletteId.Green, night = true)
        val snapshot = CalendarSnapshot.at(day)
        for ((width, height) in listOf(200 to 150, 300 to 230, 480 to 320)) {
            val size = WidgetSize.fromDp(width.toFloat(), height.toFloat())
            val dp = size.width / width.toFloat()
            for (ayah in listOf(sample, sample.copy(pageFace = null))) {
                val empty = ayah.copy(text = "", glyphWords = emptyList())
                val blank = GlassArt.calendar(context, size, dp, snapshot, true, empty, "Verse", GlassLayout.WITH_GREETING, tint, .75f)
                val drawn = GlassArt.calendar(context, size, dp, snapshot, true, ayah, "Verse", GlassLayout.WITH_GREETING, tint, .75f)
                try {
                    assertTrue("Missing ayah at " + width + "x" + height, !drawn.sameAs(blank))
                    val aboveAyah = (size.height * checkNotNull(GlassLayout.WITH_GREETING.ayahStart)).toInt() - 1
                    for (x in 0 until size.width) assertEquals(blank.getPixel(x, aboveAyah), drawn.getPixel(x, aboveAyah))
                } finally {
                    blank.recycle()
                    drawn.recycle()
                }
            }
        }
    }
}
