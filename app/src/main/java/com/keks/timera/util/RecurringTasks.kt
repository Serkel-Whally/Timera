package com.keks.timera.util

import com.keks.timera.data.model.TimeraTask
import java.time.Instant
import java.time.ZoneId

/**
 * Creates the next future occurrence after a recurring task is completed.
 * Local calendar arithmetic preserves wall-clock time across daylight-saving changes.
 */
fun nextRecurringTask(
    task: TimeraTask,
    nextId: Long,
    completedAtMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): TimeraTask? {
    val daysToAdd = when (task.recurrence) {
        "Daily" -> 1L
        "Weekly" -> 7L
        else -> return null
    }

    fun advance(timestamp: Long?, steps: Long): Long? = timestamp?.let {
        Instant.ofEpochMilli(it).atZone(zoneId).plusDays(daysToAdd * steps).toInstant().toEpochMilli()
    }

    val anchor = task.dueAtMillis ?: task.reminderAtMillis
    var steps = 1L
    while (anchor != null && (advance(anchor, steps) ?: Long.MAX_VALUE) <= completedAtMillis) {
        steps++
    }

    return task.copy(
        id = nextId,
        done = false,
        completedAtMillis = null,
        dueAtMillis = advance(task.dueAtMillis, steps),
        reminderAtMillis = advance(task.reminderAtMillis, steps)
    )
}
