package com.quransunah.app.core

/** Local reading visits, not a claim about completed pages or reading duration. */
data class ReadingStats(
    val lastDay: Long = Long.MIN_VALUE,
    val streak: Int = 0,
    val totalDays: Int = 0,
    val pageTurns: Int = 0,
) {
    fun visit(day: Long, changedPage: Boolean): ReadingStats = copy(
        lastDay = maxOf(lastDay, day),
        streak = when { day == lastDay + 1 -> streak + 1; day > lastDay -> 1; else -> streak },
        totalDays = totalDays + if (day > lastDay) 1 else 0,
        pageTurns = pageTurns + if (changedPage) 1 else 0,
    )
    fun currentStreak(today: Long): Int = if (lastDay >= today - 1) streak else 0
}

fun localEpochDay(now: Long = System.currentTimeMillis()): Long =
    Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
