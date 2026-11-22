package com.quransunah.app.widget.calendar

import android.icu.util.Calendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

enum class Greeting(val label: String, val glyph: String) {
    MORNING("صباح الخير", AndroidGlyphMap.GoodMorning),
    EVENING("مساء الخير", AndroidGlyphMap.GoodEvening);

    companion object {
        const val MORNING_START = 5
        const val EVENING_START = 12

        fun at(hour: Int) = if (hour in MORNING_START until EVENING_START) MORNING else EVENING
    }
}

data class CalendarDate(val year: Int, val month: Int, val day: Int) {
    val numerals: String
        get() = String.format(Locale.ROOT, "%04d/%02d/%02d", year, month, day).arabicDigits()
}

data class CalendarSnapshot(val date: LocalDate, val hijri: CalendarDate, val greeting: Greeting) {
    val weekdayIndex get() = date.dayOfWeek.value % 7
    val gregorian get() = CalendarDate(date.year, date.monthValue, date.dayOfMonth)

    companion object {
        fun at(time: ZonedDateTime): CalendarSnapshot {
            val date = time.toLocalDate()
            val calendar = IslamicCalendar(TimeZone.getTimeZone("UTC"))
            calendar.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            // Convert the already-resolved local civil date, independently of DST and UTC offset.
            calendar.timeInMillis = date.toEpochDay() * 86_400_000L + 43_200_000L
            return CalendarSnapshot(date, CalendarDate(calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH)), Greeting.at(time.hour))
        }
    }
}

fun String.arabicDigits(): String = map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
