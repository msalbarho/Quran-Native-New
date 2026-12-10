package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef
import com.quransunah.app.domain.repository.MushafRepository
import java.time.ZonedDateTime

/** Conservative bounds for the Home/widget cards: the selected ayah should fit in one or two lines. */
internal const val DAILY_AYAH_MAX_WORDS = 12
internal const val DAILY_AYAH_MAX_GLYPH_LENGTH = 46

private const val HOURS_PER_SLOT = 4
private const val SLOTS_PER_DAY = 24 / HOURS_PER_SLOT
private val ayahCount = SurahAyahCounts.counts.sum()

internal fun dailyAyahSlot(time: ZonedDateTime): Long =
    time.toLocalDate().toEpochDay() * SLOTS_PER_DAY + time.hour / HOURS_PER_SLOT

internal fun nextDailyAyahBoundary(time: ZonedDateTime): ZonedDateTime {
    val nextHour = (time.hour / HOURS_PER_SLOT + 1) * HOURS_PER_SLOT
    val date = time.toLocalDate()
    return if (nextHour == 24) date.plusDays(1).atStartOfDay(time.zone)
    else date.atTime(nextHour, 0).atZone(time.zone)
}

// Give each local period a disjoint Quran range so advancing to a short verse
// cannot select the same reference in different periods of the day.
private fun slotRange(slot: Long): IntRange {
    val period = Math.floorMod(slot, SLOTS_PER_DAY.toLong()).toInt()
    return (ayahCount * period / SLOTS_PER_DAY + 1)..(ayahCount * (period + 1) / SLOTS_PER_DAY)
}

private fun ayahRef(id: Int): AyahRef {
    val (surah, ayah) = checkNotNull(SurahAyahCounts.fromAyahId(id))
    return AyahRef(surah, ayah)
}

private fun seedOffset(slot: Long, range: IntRange): Int =
    Math.floorMod(Math.floorDiv(slot, SLOTS_PER_DAY.toLong()), range.count().toLong()).toInt()

fun dailyAyahRef(slot: Long): AyahRef {
    val range = slotRange(slot)
    return ayahRef(range.first + seedOffset(slot, range))
}

fun nextAyahRef(ref: AyahRef): AyahRef =
    SurahAyahCounts.next(ref.surah, ref.ayah)?.let { AyahRef(it.first, it.second) } ?: AyahRef(1, 1)

fun dailyAyahFits(wordCount: Int, glyphLength: Int): Boolean =
    wordCount in 1..DAILY_AYAH_MAX_WORDS && glyphLength in 1..DAILY_AYAH_MAX_GLYPH_LENGTH

/** Walk forward within this period's range until an ayah fits, wrapping once. */
suspend fun resolveDailyAyahRef(slot: Long, fits: suspend (AyahRef) -> Boolean): AyahRef {
    val range = slotRange(slot)
    val start = dailyAyahRef(slot)
    val startOffset = seedOffset(slot, range)
    val count = range.last - range.first + 1
    for (offset in 0 until count) {
        val id = range.first + (startOffset + offset) % count
        val ref = ayahRef(id)
        if (fits(ref)) return ref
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
    val slot: Long,
)

/** The ayah for [slot], shared by the Home card and the widgets. */
suspend fun MushafRepository.loadDailyAyah(slot: Long): DailyAyah {
    // Keep the slot deterministic while advancing through the packaged Quran when the seed
    // would require three or more visual lines. The bounded resolver guarantees progress and
    // never introduces a hand-maintained verse list.
    val ref = resolveDailyAyahRef(slot) { candidate ->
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
        slot,
    )
}
