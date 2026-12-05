package com.keks.timera.util

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Stores task time by task ID and local calendar day. */
fun addTaskTrackingInterval(
    existing: Map<String, Long>,
    taskId: Long,
    startMillis: Long,
    endMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): Map<String, Long> {
    if (taskId <= 0L || startMillis <= 0L || endMillis <= startMillis) return existing
    val result = existing.toMutableMap()
    var cursor = Instant.ofEpochMilli(startMillis)
    val end = Instant.ofEpochMilli(endMillis)
    while (cursor < end) {
        val date = cursor.atZone(zoneId).toLocalDate()
        val nextDay = date.plusDays(1).atStartOfDay(zoneId).toInstant()
        val segmentEnd = if (nextDay < end) nextDay else end
        val seconds = ChronoUnit.SECONDS.between(cursor, segmentEnd).coerceAtLeast(0L)
        if (seconds > 0L) {
            val key = "$taskId|$date"
            val previous = result[key] ?: 0L
            result[key] = if (Long.MAX_VALUE - previous < seconds) Long.MAX_VALUE else previous + seconds
        }
        cursor = segmentEnd
    }
    return result
}

fun taskTrackingTotals(history: Map<String, Long>): Map<Long, Long> {
    val totals = mutableMapOf<Long, Long>()
    history.forEach { (key, seconds) ->
        val taskId = key.substringBefore('|').toLongOrNull() ?: return@forEach
        if (taskId <= 0L) return@forEach
        val previous = totals[taskId] ?: 0L
        val addition = seconds.coerceAtLeast(0L)
        totals[taskId] = if (Long.MAX_VALUE - previous < addition) Long.MAX_VALUE else previous + addition
    }
    return totals
}
