package com.quransunah.app.widget.calendar

object AndroidGlyphMap {
    const val January = "\uE100"
    const val February = "\uE101"
    const val March = "\uE102"
    const val April = "\uE103"
    const val May = "\uE104"
    const val June = "\uE105"
    const val July = "\uE106"
    const val August = "\uE107"
    const val September = "\uE108"
    const val October = "\uE109"
    const val November = "\uE10A"
    const val December = "\uE10B"
    const val KanunThani = "\uE10C"
    const val Shubat = "\uE10D"
    const val Adhar = "\uE10E"
    const val Nisan = "\uE10F"
    const val Ayyar = "\uE110"
    const val Haziran = "\uE111"
    const val Tammuz = "\uE112"
    const val Ab = "\uE113"
    const val Aylul = "\uE114"
    const val TishrinAwwal = "\uE115"
    const val TishrinThani = "\uE116"
    const val KanunAwwal = "\uE117"
    const val Saturday = "0"
    const val Sunday = "1"
    const val Monday = "2"
    const val Tuesday = "3"
    const val Wednesday = "4"
    const val Thursday = "5"
    const val Friday = "6"
    const val GoodMorning = "\uE11F"
    const val GoodEvening = "\uE120"
    val gregorian = listOf(January, February, March, April, May, June, July, August, September, October, November, December)
    val levantine = listOf(KanunThani, Shubat, Adhar, Nisan, Ayyar, Haziran, Tammuz, Ab, Aylul, TishrinAwwal, TishrinThani, KanunAwwal)
    val weekdays = listOf(Saturday, Sunday, Monday, Tuesday, Wednesday, Thursday, Friday)
    val greetings = listOf(GoodMorning, GoodEvening)
    val all = gregorian + levantine + weekdays + greetings
}
