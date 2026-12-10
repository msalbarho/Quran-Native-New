package com.quransunah.app.core

import com.quransunah.app.domain.model.AyahRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DailyAyahTest {
    @Test fun deterministicAndAlwaysInQuranIncludingNegativeEpochDays() {
        for (day in listOf(-100000L, -1L, 0L, 1L, 6235L, 6236L, 100000L)) {
            val ref = dailyAyahRef(day)
            assertEquals(ref, dailyAyahRef(day))
            assertTrue(ref.surah in 1..114)
            assertTrue(ref.ayah in 1..SurahAyahCounts.ayahCount(ref.surah))
        }
        assertNotEquals(dailyAyahRef(100), dailyAyahRef(101))
    }

    @Test fun resolveWalksForwardUntilAyahFitsAndStaysDeterministic() {
        val day = 6L
        val allowed = setOf(nextAyahRef(dailyAyahRef(day)))
        val first = runBlocking { resolveDailyAyahRef(day) { it in allowed } }
        val again = runBlocking { resolveDailyAyahRef(day) { it in allowed } }
        assertEquals(first, again)
        assertTrue(first in allowed)
        val seed = dailyAyahRef(day)
        if (seed !in allowed) {
            assertNotEquals(seed, first)
        }
    }

    @Test fun sixStableSelectionsAndMidnightDoesNotRepeat() = runBlocking {
        val day = ZonedDateTime.of(2026, 12, 9, 0, 0, 0, 0, ZoneId.of("Europe/Berlin"))
        val selections = (0..6).map { period ->
            val start = day.plusHours(period * 4L)
            val slot = dailyAyahSlot(start)
            assertEquals(slot, dailyAyahSlot(start.plusHours(4).minusSeconds(1)))
            assertEquals(start.plusHours(4), nextDailyAyahBoundary(start))
            val first = resolveDailyAyahRef(slot) { it.ayah % 5 == 0 }
            assertEquals(first, resolveDailyAyahRef(slot) { it.ayah % 5 == 0 })
            first
        }
        assertEquals(6, selections.take(6).toSet().size)
        assertNotEquals(selections[5], selections[6])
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
