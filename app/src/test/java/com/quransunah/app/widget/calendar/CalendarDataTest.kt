package com.quransunah.app.widget.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarDataTest {
    @Test fun greetingUsesTheOriginalGlyphsAtTimeBoundaries() {
        assertEquals("\uE120", Greeting.at(4).glyph)
        assertEquals("\uE11F", Greeting.at(5).glyph)
        assertEquals("\uE11F", Greeting.at(11).glyph)
        assertEquals("\uE120", Greeting.at(12).glyph)
        assertEquals("\uE120", Greeting.at(23).glyph)
    }

    @Test fun calendarDatePreservesNumericFieldOrder() {
        assertEquals("٢٠٢٦/١١/٢١", CalendarDate(2026, 11, 21).numerals)
        assertEquals("١٤٤٨/٠١/٠٣", CalendarDate(1448, 1, 3).numerals)
    }
}
