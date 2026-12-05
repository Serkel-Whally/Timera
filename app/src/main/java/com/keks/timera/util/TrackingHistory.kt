package com.keks.timera.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Splits a tracked interval into local-calendar-day buckets.
 * The end timestamp is exclusive, so pausing exactly at midnight does not
 * create a zero-length entry for the next day.
 */
fun addTrackingInterval(
    existing: Map<String, Long>,
    startMillis: Long,
    endMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): Map<String, Long> {
    if (startMillis <= 0L || endMillis <= startMillis) return existing

    val result = existing.toMutableMap()
    var cursor = Instant.ofEpochMilli(startMillis)
    val end = Instant.ofEpochMilli(endMillis)

    while (cursor < end) {
        val date = cursor.atZone(zoneId).toLocalDate()
        val nextDay = date.plusDays(1).atStartOfDay(zoneId).toInstant()
        val segmentEnd = if (nextDay < end) nextDay else end
        val seconds = ChronoUnit.SECONDS.between(cursor, segmentEnd).coerceAtLeast(0L)
        if (seconds > 0L) {
            val key = date.toString()
            result[key] = (result[key] ?: 0L) + seconds
        }
        cursor = segmentEnd
    }
    return result
}

fun trackingSecondsForDate(buckets: Map<String, Long>, date: LocalDate): Int =
    (buckets[date.toString()] ?: 0L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

fun trackingWeekEndingOn(buckets: Map<String, Long>, today: LocalDate): List<Int> {
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return (0L..6L).map { offset ->
        trackingSecondsForDate(buckets, monday.plusDays(offset))
    }
}
