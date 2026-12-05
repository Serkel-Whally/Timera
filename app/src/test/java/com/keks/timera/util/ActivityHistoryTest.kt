package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ActivityHistoryTest {
    private val today = LocalDate.parse("2026-12-05")

    @Test
    fun taskCompletionCanBeRecordedAndUndone() {
        val recorded = recordTaskCompletion(emptyMap(), today)
        assertEquals(1, recorded[today.toString()])
        assertEquals(emptyMap<String, Int>(), undoTaskCompletion(recorded, today))
    }

    @Test
    fun taskWeekStartsOnMonday() {
        val history = mapOf("2026-11-30" to 2, "2026-12-02" to 1, "2026-12-06" to 3)
        assertEquals(listOf(2, 0, 1, 0, 0, 0, 3), taskCompletionsForWeek(history, today))
    }

    @Test
    fun taskStreakIncludesYesterdayBeforeTodaysFirstCompletion() {
        val history = mapOf("2026-12-03" to 1, "2026-12-04" to 2)
        assertEquals(2, currentTaskStreak(history, today))
        assertEquals(3, currentTaskStreak(recordTaskCompletion(history, today), today))
    }

    @Test
    fun habitWeekCountsCompletedHabitsAndCapsAtTrackedCount() {
        val history = mapOf(
            "2026-11-30" to setOf("Read", "Move"),
            "2026-12-01" to setOf("Read", "Move", "Plan", "Extra")
        )
        assertEquals(listOf(2, 3, 0, 0, 0, 0, 0), habitCompletionsForWeek(history, today, 3))
    }

    @Test
    fun habitStreakIsCalculatedIndependentlyForEachHabit() {
        val history = mapOf(
            "2026-12-03" to setOf("Read"),
            "2026-12-04" to setOf("Read", "Move"),
            "2026-12-05" to setOf("Move")
        )
        assertEquals(0, currentHabitStreak(history, "Read", today))
        assertEquals(3, currentHabitStreak(history, "Move", today))
    }
}
