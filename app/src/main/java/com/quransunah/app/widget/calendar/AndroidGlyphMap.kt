package com.quransunah.app.widget.calendar

object AndroidGlyphMap {
    const val January = "\uE01F"
    const val February = "\uE020"
    const val March = "\uE021"
    const val April = "\uE022"
    const val May = "\uE023"
    const val June = "\uE024"
    const val July = "\uE025"
    const val August = "\uE026"
    const val September = "\uE027"
    const val October = "\uE028"
    const val November = "\uE029"
    const val December = "\uE02A"
    const val KanunThani = "\uE013"
    const val Shubat = "\uE014"
    const val Adhar = "\uE015"
    const val Nisan = "\uE016"
    const val Ayyar = "\uE017"
    const val Haziran = "\uE018"
    const val Tammuz = "\uE019"
    const val Ab = "\uE01A"
    const val Aylul = "\uE01B"
    const val TishrinAwwal = "\uE01C"
    const val TishrinThani = "\uE01D"
    const val KanunAwwal = "\uE01E"
    const val Saturday = "\uE006"
    const val Sunday = "\uE000"
    const val Monday = "\uE001"
    const val Tuesday = "\uE002"
    const val Wednesday = "\uE003"
    const val Thursday = "\uE004"
    const val Friday = "\uE005"
    const val ClockLabel = "\uE031"
    const val GoodMorning = "\uE11F"
    const val GoodEvening = "\uE120"
    const val GoodAfternoon = "\uE032"
    const val PeaceBeUponYou = "\uE033"
    // Long versions of the greetings for the day widget; the Home page keeps the short ones above.
    const val GoodMorningLong = "\uE121"
    const val GoodAfternoonLong = "\uE122"
    const val GoodEveningLong = "\uE123"
    const val PeaceBeUponYouLong = "\uE124"
    val gregorian = listOf(January, February, March, April, May, June, July, August, September, October, November, December)
    val levantine = listOf(KanunThani, Shubat, Adhar, Nisan, Ayyar, Haziran, Tammuz, Ab, Aylul, TishrinAwwal, TishrinThani, KanunAwwal)
    val weekdays = listOf(Sunday, Monday, Tuesday, Wednesday, Thursday, Friday, Saturday)
    val hijri = (0xE007..0xE012).map { it.toChar().toString() }
    val greetings = listOf(GoodMorning, GoodAfternoon, GoodEvening, PeaceBeUponYou)
    val all = gregorian + levantine + weekdays + hijri + greetings + ClockLabel
}
