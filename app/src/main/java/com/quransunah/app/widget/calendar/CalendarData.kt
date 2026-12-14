package com.quransunah.app.widget.calendar

import android.icu.util.Calendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale
import androidx.annotation.StringRes
import com.quransunah.app.R

/** [glyph] is the compact lettering for the Home page; [widgetGlyph] is the long version drawn in the day widget. */
enum class Greeting(
    @StringRes val labelRes: Int,
    val glyph: String,
    val widgetGlyph: String,
    private val startHour: Int,
) {
    OVERNIGHT(R.string.widget_greeting_overnight, AndroidGlyphMap.PeaceBeUponYou, AndroidGlyphMap.PeaceBeUponYouLong, 0),
    MORNING(R.string.widget_greeting_morning, AndroidGlyphMap.GoodMorning, AndroidGlyphMap.GoodMorningLong, 5),
    AFTERNOON(R.string.widget_greeting_afternoon, AndroidGlyphMap.GoodAfternoon, AndroidGlyphMap.GoodAfternoonLong, 12),
    EVENING(R.string.widget_greeting_evening, AndroidGlyphMap.GoodEvening, AndroidGlyphMap.GoodEveningLong, 17);

    companion object {
        fun at(time: ZonedDateTime) = entries.last { time.hour >= it.startHour }

        /** The next local time the widget's greeting or civil date changes. */
        fun nextWidgetRefresh(time: ZonedDateTime): ZonedDateTime {
            val today = time.toLocalDate()
            val midnight = today.plusDays(1).atStartOfDay(time.zone)
            return entries.asSequence()
                .map { today.atTime(it.startHour, 0).atZone(time.zone) }
                .filter { it.isAfter(time) && it.isBefore(midnight) }
                .minByOrNull { it.toInstant() } ?: midnight
        }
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
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH)), Greeting.at(time))
        }
    }
}

fun String.arabicDigits(): String = map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
