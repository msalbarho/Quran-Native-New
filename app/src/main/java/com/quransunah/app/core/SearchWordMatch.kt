package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahSearchHit
import com.quransunah.app.domain.model.QuranWord

/** Map the displayed search match back to Quran word IDs; never highlight a random word. */
object SearchWordMatch {
    fun find(words: List<QuranWord>, hit: AyahSearchHit): Int? {
        if (hit.highlightStart < 0 || hit.highlightEnd <= hit.highlightStart || hit.highlightEnd > hit.snippet.length) return null
        val matched = ArabicNormalize.fold(hit.snippet.substring(hit.highlightStart, hit.highlightEnd))
        if (matched.isBlank()) return null
        val joined = StringBuilder()
        val spans = words.filterNot { it.isAyahMarker }.map { word ->
            if (joined.isNotEmpty()) joined.append(' ')
            val start = joined.length
            joined.append(ArabicNormalize.fold(word.textHafs))
            Triple(word.id, start, joined.length)
        }
        val start = joined.indexOf(matched)
        if (start < 0) return null
        return spans.firstOrNull { start >= it.second && start < it.third }?.first
    }
}
