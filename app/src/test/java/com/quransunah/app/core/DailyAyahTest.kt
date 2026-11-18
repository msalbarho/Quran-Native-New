package com.quransunah.app.core

import org.junit.Assert.*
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
}
