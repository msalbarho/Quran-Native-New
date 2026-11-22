package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef

/** Upper bound so the Home card can show the ayah in QCF script on about three lines. */
internal const val DAILY_AYAH_MAX_WORDS = 14
internal const val DAILY_AYAH_MAX_GLYPH_LENGTH = 52

/** Stable for a local calendar day. Uses only the packaged Quran, with no network or randomness. */
fun dailyAyahRef(epochDay: Long): AyahRef {
    val (surah, ayah) = SurahAyahCounts.fromAyahId(
        Math.floorMod(epochDay, SurahAyahCounts.counts.sum().toLong()).toInt() + 1,
    )!!
    return AyahRef(surah, ayah)
}

fun nextAyahRef(ref: AyahRef): AyahRef =
    SurahAyahCounts.next(ref.surah, ref.ayah)?.let { AyahRef(it.first, it.second) } ?: AyahRef(1, 1)

fun dailyAyahFits(wordCount: Int, glyphLength: Int): Boolean =
    wordCount in 1..DAILY_AYAH_MAX_WORDS && glyphLength in 1..DAILY_AYAH_MAX_GLYPH_LENGTH

/**
 * Walks forward from [dailyAyahRef] until [fits] is true, wrapping the Quran,
 * and falls back to the seed if nothing matches. Deterministic for a given day.
 */
suspend fun resolveDailyAyahRef(epochDay: Long, fits: suspend (AyahRef) -> Boolean): AyahRef {
    val start = dailyAyahRef(epochDay)
    var ref = start
    val guard = SurahAyahCounts.counts.sum().coerceAtLeast(1)
    repeat(guard) {
        if (fits(ref)) return ref
        ref = nextAyahRef(ref)
        if (ref == start) return start
    }
    return start
}

data class DailyAyah(
    val ref: AyahRef,
    val text: String,
    val glyphs: String,
    val glyphWords: List<String>,
    val surahName: String,
    val page: Int,
    val epochDay: Long,
)
