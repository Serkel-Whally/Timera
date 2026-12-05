package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TrackingHistoryTest {
    private val utc = ZoneId.of("UTC")

    @Test
    fun intervalIsSplitAcrossMidnight() {
        val start = LocalDate.parse("2026-12-04").atTime(23, 59).atZone(utc).toInstant().toEpochMilli()
        val end = LocalDate.parse("2026-12-05").atTime(0, 1).atZone(utc).toInstant().toEpochMilli()

        val result = addTrackingInterval(emptyMap(), start, end, utc)

        assertEquals(60L, result["2026-12-04"])
        assertEquals(60L, result["2026-12-05"])
    }

    @Test
    fun intervalAddsToExistingDayTotal() {
        val start = LocalDate.parse("2026-12-05").atTime(9, 0).atZone(utc).toInstant().toEpochMilli()
        val end = LocalDate.parse("2026-12-05").atTime(9, 30).atZone(utc).toInstant().toEpochMilli()

        val result = addTrackingInterval(mapOf("2026-12-05" to 300L), start, end, utc)

        assertEquals(2100L, result["2026-12-05"])
    }

    @Test
    fun invalidIntervalsDoNotChangeHistory() {
        val history = mapOf("2026-12-05" to 120L)

        assertEquals(history, addTrackingInterval(history, 500L, 400L, utc))
        assertEquals(history, addTrackingInterval(history, 0L, 400L, utc))
    }

    @Test
    fun weekStartsOnMondayAndContainsSevenDays() {
        val today = LocalDate.parse("2026-12-05")
        val history = mapOf(
            "2026-11-30" to 60L,
            "2026-12-01" to 120L,
            "2026-12-06" to 180L
        )

        assertEquals(listOf(60, 120, 0, 0, 0, 0, 180), trackingWeekEndingOn(history, today))
    }
}
