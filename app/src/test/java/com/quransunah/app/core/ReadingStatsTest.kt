package com.quransunah.app.core

import org.junit.Assert.*
import org.junit.Test

class ReadingStatsTest {
    @Test fun visitsDoNotInflateDaysAndOnlyPageChangesCountAsTurns() {
        val first = ReadingStats().visit(100, false)
        assertEquals(1, first.totalDays)
        assertEquals(0, first.pageTurns)
        val sameDay = first.visit(100, true).visit(100, false)
        assertEquals(1, sameDay.streak)
        assertEquals(1, sameDay.totalDays)
        assertEquals(1, sameDay.pageTurns)
        assertEquals(2, sameDay.visit(101, true).streak)
        assertEquals(1, sameDay.visit(103, true).streak)
        assertEquals(0, sameDay.currentStreak(102))
    }

    @Test fun backwardsClockDoesNotDuplicateAnActiveDayOrEraseStreak() {
        val stats = ReadingStats().visit(100, false).visit(101, true).visit(100, false)
        assertEquals(101L, stats.lastDay)
        assertEquals(2, stats.totalDays)
        assertEquals(2, stats.streak)
    }
}
