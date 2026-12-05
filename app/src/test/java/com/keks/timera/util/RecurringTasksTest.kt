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
        val task = TimeraTask(10L, "Study", "Learning", true, due, reminder, "Daily", completedAtMillis = 1_765_000_000_000L)
        val completedAt = LocalDateTime.of(2026, 12, 5, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val next = nextRecurringTask(task, 11L, completedAt, zone)
        assertEquals(11L, next?.id)
        assertEquals("Study", next?.title)
        assertEquals(false, next?.done)
        assertNull(next?.completedAtMillis)
        assertEquals("Daily", next?.recurrence)
        assertEquals(LocalDateTime.of(2026, 12, 6, 9, 30).atZone(zone).toInstant().toEpochMilli(), next?.dueAtMillis)
        assertEquals(LocalDateTime.of(2026, 12, 6, 9, 0).atZone(zone).toInstant().toEpochMilli(), next?.reminderAtMillis)
    }

    @Test
    fun weeklyTaskWithoutDatesStillCreatesNextOccurrence() {
        val task = TimeraTask(1L, "Workout", "Personal", true, recurrence = "Weekly")
        val next = nextRecurringTask(task, 2L, 1_000L, zone)
        assertEquals(2L, next?.id)
        assertNull(next?.dueAtMillis)
        assertNull(next?.reminderAtMillis)
    }

    @Test
    fun dailyTaskSkipsOccurrencesThatAreAlreadyPastWhenCompletedLate() {
        val due = LocalDateTime.of(2026, 12, 1, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val task = TimeraTask(20L, "Daily review", "Work", true, due, recurrence = "Daily")
        val completedAt = LocalDateTime.of(2026, 12, 5, 11, 0).atZone(zone).toInstant().toEpochMilli()

        val next = nextRecurringTask(task, 21L, completedAt, zone)

        assertEquals(
            LocalDateTime.of(2026, 12, 6, 9, 0).atZone(zone).toInstant().toEpochMilli(),
            next?.dueAtMillis
        )
    }

    @Test
    fun neverRepeatingTaskDoesNotCreateAnotherOccurrence() {
        val task = TimeraTask(1L, "One-off", "Work", true)
        assertNull(nextRecurringTask(task, 2L, 1_000L, zone))
    }
}
