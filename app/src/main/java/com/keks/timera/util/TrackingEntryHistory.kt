package com.keks.timera.util

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Adds or removes the calendar-day portions of a saved session.
 * A null taskId updates overall daily totals; a task ID updates task-specific totals.
 */
fun adjustTrackingEntryTotals(
    existing: Map<String, Long>,
    startMillis: Long,
    endMillis: Long,
    delta: Int,
    taskId: Long? = null,
    zoneId: ZoneId = ZoneId.systemDefault()
): Map<String, Long> {
    if (startMillis <= 0L || endMillis <= startMillis || delta == 0) return existing
    if (taskId != null && taskId <= 0L) return existing
    val result = existing.toMutableMap()
    var cursor = Instant.ofEpochMilli(startMillis)
    val end = Instant.ofEpochMilli(endMillis)
    while (cursor < end) {
        val date = cursor.atZone(zoneId).toLocalDate()
        val nextDay = date.plusDays(1).atStartOfDay(zoneId).toInstant()
        val segmentEnd = if (nextDay < end) nextDay else end
        val seconds = ChronoUnit.SECONDS.between(cursor, segmentEnd).coerceAtLeast(0L)
        if (seconds > 0L) {
            val dayKey = date.toString()
            val key = if (taskId == null) dayKey else "$taskId|$dayKey"
            val current = result[key] ?: 0L
            val updated = if (delta < 0) {
                (current - seconds).coerceAtLeast(0L)
            } else {
                if (Long.MAX_VALUE - current < seconds) Long.MAX_VALUE else current + seconds
            }
            if (updated == 0L) result.remove(key) else result[key] = updated
        }
        cursor = segmentEnd
    }
    return result
}
