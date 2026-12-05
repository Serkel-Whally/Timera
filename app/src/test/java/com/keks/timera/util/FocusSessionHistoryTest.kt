package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FocusSessionHistoryTest {
    @Test
    fun completionIncrementsOnlyTheSelectedDay() {
        val history = mapOf("2026-12-04" to 2)
        val result = recordFocusSession(history, LocalDate.parse("2026-12-05"))

        assertEquals(2, result["2026-12-04"])
        assertEquals(1, result["2026-12-05"])
    }

    @Test
    fun dailyLookupDefaultsToZero() {
        assertEquals(0, focusSessionsForDate(emptyMap(), LocalDate.parse("2026-12-05")))
    }

    @Test
    fun weeklySummaryStartsOnMonday() {
        val history = mapOf(
            "2026-11-30" to 1,
            "2026-12-01" to 2,
            "2026-12-06" to 3
        )
        assertEquals(
            listOf(1, 2, 0, 0, 0, 0, 3),
            focusSessionsForWeek(history, LocalDate.parse("2026-12-05"))
        )
    }
}
