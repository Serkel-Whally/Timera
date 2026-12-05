package com.keks.timera.util

import com.keks.timera.data.model.TimeraTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RecurringTasksTest {
    private val zone = ZoneId.of("UTC")

    @Test
    fun dailyTaskCreatesNextOccurrenceAndKeepsTimeOfDay() {
        val due = LocalDateTime.of(2026, 12, 5, 9, 30).atZone(zone).toInstant().toEpochMilli()
        val reminder = LocalDateTime.of(2026, 12, 5, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val task = TimeraTask(10L, "Study", "Learning", true, due, reminder, "Daily")
        val next = nextRecurringTask(task, 11L, zone)
        assertEquals(11L, next?.id)
        assertEquals("Study", next?.title)
        assertEquals(false, next?.done)
        assertEquals("Daily", next?.recurrence)
        assertEquals(LocalDateTime.of(2026, 12, 6, 9, 30).atZone(zone).toInstant().toEpochMilli(), next?.dueAtMillis)
        assertEquals(LocalDateTime.of(2026, 12, 6, 9, 0).atZone(zone).toInstant().toEpochMilli(), next?.reminderAtMillis)
    }

    @Test
    fun weeklyTaskWithoutDatesStillCreatesNextOccurrence() {
        val task = TimeraTask(1L, "Workout", "Personal", true, recurrence = "Weekly")
        val next = nextRecurringTask(task, 2L, zone)
        assertEquals(2L, next?.id)
        assertNull(next?.dueAtMillis)
        assertNull(next?.reminderAtMillis)
    }

    @Test
    fun neverRepeatingTaskDoesNotCreateAnotherOccurrence() {
        val task = TimeraTask(1L, "One-off", "Work", true)
        assertNull(nextRecurringTask(task, 2L, zone))
    }
}
