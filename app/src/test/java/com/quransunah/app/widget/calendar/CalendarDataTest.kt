package com.quransunah.app.widget.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CalendarDataTest {
    private fun berlin(hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, 8, hour, minute, 0, 0, ZoneId.of("Europe/Berlin"))

    @Test fun greetingUsesTheExpectedGlyphAtEachTimeBoundary() {
        assertEquals("\uE033", Greeting.at(berlin(0)).glyph)
        assertEquals("\uE033", Greeting.at(berlin(4, 59)).glyph)
        assertEquals("\uE11F", Greeting.at(berlin(5)).glyph)
        assertEquals("\uE11F", Greeting.at(berlin(11, 59)).glyph)
        assertEquals("\uE032", Greeting.at(berlin(12)).glyph)
        assertEquals("\uE032", Greeting.at(berlin(16, 59)).glyph)
        assertEquals("\uE120", Greeting.at(berlin(17)).glyph)
        assertEquals("\uE120", Greeting.at(berlin(23, 59)).glyph)
    }

    @Test fun widgetUsesTheLongGreetingWhileHomeKeepsTheShortOne() {
        assertEquals("\uE124", Greeting.OVERNIGHT.widgetGlyph)
        assertEquals("\uE121", Greeting.MORNING.widgetGlyph)
        assertEquals("\uE122", Greeting.AFTERNOON.widgetGlyph)
        assertEquals("\uE123", Greeting.EVENING.widgetGlyph)
        assertEquals(listOf("\uE033", "\uE11F", "\uE032", "\uE120"), Greeting.entries.map { it.glyph })
    }

    @Test fun greetingUsesLocalTimeForTheSameInstant() {
        val noon = berlin(12)
        assertEquals(Greeting.AFTERNOON, Greeting.at(noon))
        assertEquals(Greeting.MORNING, Greeting.at(noon.withZoneSameInstant(ZoneId.of("UTC"))))
    }

    @Test fun widgetRefreshesAtTheNextGreetingBoundaryOrAtMidnight() {
        assertEquals(berlin(5), Greeting.nextWidgetRefresh(berlin(4, 59)))
        assertEquals(berlin(12), Greeting.nextWidgetRefresh(berlin(5)))
        assertEquals(berlin(17), Greeting.nextWidgetRefresh(berlin(12)))
        assertEquals(berlin(0).plusDays(1), Greeting.nextWidgetRefresh(berlin(17)))
    }

    @Test fun calendarDatePreservesNumericFieldOrder() {
        assertEquals("٢٠٢٦/١١/٢١", CalendarDate(2026, 11, 21).numerals)
        assertEquals("١٤٤٨/٠١/٠٣", CalendarDate(1448, 1, 3).numerals)
    }
}
