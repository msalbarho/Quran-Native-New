package com.quransunah.app.widget.calendar

import android.content.Context
import android.graphics.Typeface
import android.util.LruCache
import com.quransunah.app.core.AppConstants
import com.quransunah.app.data.local.mushaf.AyahIndexRow
import com.quransunah.app.data.local.mushaf.MushafDao
import com.quransunah.app.fonts.QpcV4Glyphs
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

internal const val VERSE_HOUR_MS = 3_600_000L

internal fun verseStillCurrent(selectedAt: Long, now: Long): Boolean =
    selectedAt > 0 && now >= selectedAt && now - selectedAt < VERSE_HOUR_MS

internal data class WidgetAyah(
    val ref: AyahIndexRow,
    val surahName: String,
    val face: Typeface,
    val words: List<String>
) {
    val caption get() = "$surahName · ${ref.ayahNumber.toString().arabicDigits()}"
}

internal data class WidgetAyahSelection(val ayah: WidgetAyah?, val nextUpdate: Long)

@Singleton
class CalendarAyahStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mushaf: MushafDao,
    private val glyphs: QpcV4Glyphs
) {
    private val preferences = context.getSharedPreferences("quran_calendar_hourly_ayah", Context.MODE_PRIVATE)
    private val faces = LruCache<Int, Typeface>(5)
    private var verses: List<AyahIndexRow>? = null
    private var wordPages: IntArray? = null
    private var lastAyah: WidgetAyah? = null
    private var retryAfter = 0L

    // Access is serialized by CalendarWidget's refresh mutex, including app theme refreshes.
    internal suspend fun choose(now: Long, widthsDp: Set<Float>): WidgetAyahSelection {
        val previous = preferences.getInt("verse_id", -1)
        val selectedAt = preferences.getLong("selected_at", 0L)
        if (widthsDp.isEmpty()) return WidgetAyahSelection(null, Long.MAX_VALUE)
        val index = verses ?: mushaf.getAyahIndex().also { verses = it }
        val old = index.firstOrNull { it.globalAyahIndex == previous }
        fun fits(ayah: WidgetAyah) = widthsDp.all { CalendarAyahArt.measure(ayah, it) != null }
        if (old != null && verseStillCurrent(selectedAt, now)) {
            val saved = resolve(old)
            if (saved != null && fits(saved)) return WidgetAyahSelection(saved, selectedAt + VERSE_HOUR_MS)
        }
        if (now < retryAfter) return WidgetAyahSelection(null, retryAfter)

        // Sample a bounded set so a receiver refresh cannot scan all 6,236 verses.
        val candidates = index.shuffled(Random).asSequence().filter { it != old }.take(96)
        for (candidate in candidates) {
            val ayah = resolve(candidate) ?: continue
            if (!fits(ayah)) continue
            check(preferences.edit().putInt("verse_id", candidate.globalAyahIndex).putLong("selected_at", now).commit())
            lastAyah = ayah
            return WidgetAyahSelection(ayah, now + VERSE_HOUR_MS)
        }
        val previousAyah = old?.let { resolve(it) }
        retryAfter = now + 15 * 60_000L
        return WidgetAyahSelection(previousAyah?.takeIf { fits(it) }, retryAfter)
    }

    private suspend fun resolve(ref: AyahIndexRow): WidgetAyah? {
        lastAyah?.takeIf { it.ref == ref }?.let { return it }
        val words = mushaf.getAyahWords(ref.surahId, ref.ayahNumber)
        if (words.isEmpty()) return null
        val pages = wordPages ?: loadWordPages().also { wordPages = it }
        val page = words.first().wordId?.let { pages.getOrNull(it) } ?: return null
        if (page !in 1..AppConstants.TOTAL_PAGES) return null
        val encoded = words.map { word ->
            val id = word.wordId ?: return null
            // A verse that crosses a page boundary is never rendered with one page's font.
            if (pages.getOrNull(id) != page) return null
            glyphs.forWord(id)?.takeIf(String::isNotBlank) ?: return null
        }
        val face = faces.get(page) ?: runCatching {
            // The general Mushaf loader has a fallback face. Use the exact bundled page here.
            Typeface.createFromAsset(context.assets, AppConstants.qcf4PageAsset(page))
        }.getOrNull()?.also { faces.put(page, it) } ?: return null
        val surah = mushaf.getSurah(ref.surahId)?.nameArabic ?: return null
        return WidgetAyah(ref, surah, face, encoded)
    }

    private suspend fun loadWordPages(): IntArray {
        val ranges = mushaf.getAyahLineRanges()
        val pages = IntArray((ranges.maxOfOrNull { it.lastWordIndex } ?: 0) + 1)
        for (range in ranges) {
            for (id in range.firstWordIndex..range.lastWordIndex) {
                pages[id] = when (pages[id]) {
                    0, range.pageNumber -> range.pageNumber
                    else -> -1
                }
            }
        }
        return pages
    }
}
