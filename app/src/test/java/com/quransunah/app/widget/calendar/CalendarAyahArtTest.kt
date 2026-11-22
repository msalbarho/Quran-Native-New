package com.quransunah.app.widget.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarAyahArtTest {
    private fun word(width: Float, top: Float = -14f, bottom: Float = 2f) =
        VerseWordMetrics(width, top, bottom)

    @Test
    fun completeVerseFitsOnAtMostTwoLines() {
        val lines = fitVerseLines(
            listOf(word(30f), word(30f), word(30f)),
            maxWidth = 65f,
            maxHeight = 40f,
            gap = 3f,
            lineGap = 2f,
        )

        assertEquals(2, lines?.size)
        assertEquals(60f, lines?.get(0)?.width ?: 0f, 0.001f)
        assertEquals(30f, lines?.get(1)?.width ?: 0f, 0.001f)
    }

    @Test
    fun verseThatNeedsThreeLinesIsRejected() {
        val lines = fitVerseLines(
            listOf(word(30f), word(30f), word(30f)),
            maxWidth = 32f,
            maxHeight = 40f,
            gap = 3f,
            lineGap = 2f,
        )

        assertNull(lines)
    }

    @Test
    fun verseThatExceedsHeightIsRejected() {
        val lines = fitVerseLines(
            listOf(word(30f), word(30f), word(30f)),
            maxWidth = 65f,
            maxHeight = 20f,
            gap = 3f,
            lineGap = 2f,
        )

        assertNull(lines)
    }
}
