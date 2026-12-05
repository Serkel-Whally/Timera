package com.keks.timera.util

import com.keks.timera.data.model.TimeraTask
import java.time.Instant
import java.time.ZoneId

fun nextRecurringTask(
    task: TimeraTask,
    nextId: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): TimeraTask? {
    val daysToAdd = when (task.recurrence) {
        "Daily" -> 1L
        "Weekly" -> 7L
        else -> return null
    }
    fun advance(timestamp: Long?): Long? = timestamp?.let {
        Instant.ofEpochMilli(it).atZone(zoneId).plusDays(daysToAdd).toInstant().toEpochMilli()
    }
    return task.copy(
        id = nextId,
        done = false,
        dueAtMillis = advance(task.dueAtMillis),
        reminderAtMillis = advance(task.reminderAtMillis)
    )
}
