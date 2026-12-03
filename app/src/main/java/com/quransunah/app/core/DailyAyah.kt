package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef
import com.quransunah.app.domain.repository.MushafRepository

/** Conservative bounds for the Home/widget cards: the selected ayah should fit in one or two lines. */
internal const val DAILY_AYAH_MAX_WORDS = 12
internal const val DAILY_AYAH_MAX_GLYPH_LENGTH = 46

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

/** Today's ayah for [epochDay]; shared by the Home card and the home-screen widgets. */
suspend fun MushafRepository.loadDailyAyah(epochDay: Long): DailyAyah {
    // Keep the day deterministic while advancing through the packaged Quran when the seed
    // would require three or more visual lines. The bounded resolver guarantees progress and
    // never introduces a hand-maintained verse list.
    val ref = resolveDailyAyahRef(epochDay) { candidate ->
        val words = getAyahWords(candidate.surah, candidate.ayah)
            .filterNot { it.isAyahMarker }
        dailyAyahFits(words.size, words.sumOf { it.textLigature.length })
    }
    val words = getAyahWords(ref.surah, ref.ayah).sortedBy { it.wordIndex }
    val bodyText = words.filterNot { it.isAyahMarker }.joinToString(" ") { it.textHafs }
    val glyphWords = words.map { it.textLigature }.filter { it.isNotBlank() }
    val surahName = getSurahs().firstOrNull { it.number == ref.surah }?.nameArabic.orEmpty()
    return DailyAyah(
        ref,
        bodyText,
        glyphWords.joinToString(""),
        glyphWords,
        surahName,
        getPageForAyah(ref.surah, ref.ayah),
        epochDay,
    )
}
