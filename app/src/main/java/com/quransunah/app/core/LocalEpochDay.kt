package com.quransunah.app.core

/** Day number in the device's local time zone (used by the daily wird and daily ayah). */
fun localEpochDay(now: Long = System.currentTimeMillis()): Long =
    Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
