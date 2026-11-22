package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

class DailyAyahTest {
    @Test fun deterministicAndAlwaysInQuranIncludingNegativeEpochDays() {
        for (day in listOf(-100000L, -1L, 0L, 1L, 6235L, 6236L, 100000L)) {
            val ref = dailyAyahRef(day)
            assertEquals(ref, dailyAyahRef(day))
            assertTrue(ref.surah in 1..114)
            assertTrue(ref.ayah in 1..SurahAyahCounts.ayahCount(ref.surah))
        }
        assertNotEquals(dailyAyahRef(100), dailyAyahRef(101))
        assertEquals(dailyAyahRef(0), dailyAyahRef(6236))
    }

    @Test fun resolveWalksForwardUntilAyahFitsAndStaysDeterministic() {
        val allowed = setOf(AyahRef(2, 3), AyahRef(112, 1))
        val day = 10L
        val first = runBlocking { resolveDailyAyahRef(day) { it in allowed } }
        val again = runBlocking { resolveDailyAyahRef(day) { it in allowed } }
        assertEquals(first, again)
        assertTrue(first in allowed)
        val seed = dailyAyahRef(day)
        if (seed !in allowed) {
            assertNotEquals(seed, first)
        }
    }

    @Test fun resolveFallsBackToSeedWhenNothingFits() {
        val day = 7L
        val seed = dailyAyahRef(day)
        assertEquals(seed, runBlocking { resolveDailyAyahRef(day) { false } })
    }

    @Test fun nextAyahRefWrapsFromNasToFatiha() {
        assertEquals(AyahRef(1, 1), nextAyahRef(AyahRef(114, 6)))
        assertEquals(AyahRef(1, 2), nextAyahRef(AyahRef(1, 1)))
    }

    @Test fun dailyAyahFitsUsesWordAndGlyphBounds() {
        assertTrue(dailyAyahFits(4, 20))
        assertTrue(!dailyAyahFits(0, 20))
        assertTrue(!dailyAyahFits(4, 0))
        assertTrue(!dailyAyahFits(DAILY_AYAH_MAX_WORDS + 1, 20))
        assertTrue(!dailyAyahFits(4, DAILY_AYAH_MAX_GLYPH_LENGTH + 1))
    }
}
