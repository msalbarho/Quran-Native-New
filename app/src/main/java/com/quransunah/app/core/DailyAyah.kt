package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef

/** Stable for a local calendar day. Uses only the packaged Quran, with no network or randomness. */
fun dailyAyahRef(epochDay: Long): AyahRef {
    val (surah, ayah) = SurahAyahCounts.fromAyahId(
        Math.floorMod(epochDay, SurahAyahCounts.counts.sum().toLong()).toInt() + 1,
    )!!
    return AyahRef(surah, ayah)
}

data class DailyAyah(val ref: AyahRef, val text: String, val page: Int, val epochDay: Long)
