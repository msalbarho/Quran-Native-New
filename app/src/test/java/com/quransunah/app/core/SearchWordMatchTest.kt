package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahSearchHit
import com.quransunah.app.domain.model.QuranWord
import org.junit.Assert.*
import org.junit.Test

class SearchWordMatchTest {
    private val words = listOf("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ").mapIndexed { i, text ->
        QuranWord(i + 1, 1, 1, i + 1, "", text)
    }
    private fun hit(snippet: String, start: Int = 0, end: Int = snippet.length) =
        AyahSearchHit(1, 1, 1, text = "", surahName = "", snippet = snippet, highlightStart = start, highlightEnd = end)

    @Test fun matchesFoldedWordsAndPhrases() {
        assertEquals(2, SearchWordMatch.find(words, hit("الله الرحمن")))
        assertEquals(3, SearchWordMatch.find(words, hit("الرحمن")))
    }
    @Test fun absentOrInvalidMatchDoesNotPickTheFirstWord() {
        assertNull(SearchWordMatch.find(words, hit("موسى")))
        assertNull(SearchWordMatch.find(words, hit("الله", -1, 4)))
    }
}
