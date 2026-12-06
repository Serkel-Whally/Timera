package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TrackingEntryHistoryTest {
    private val utc = ZoneId.of("UTC")

    @Test
    fun removingSessionSubtractsAcrossCalendarDays() {
        val start = LocalDate.parse("2026-12-05").atTime(23, 59).atZone(utc).toInstant().toEpochMilli()
        val end = LocalDate.parse("2026-12-06").atTime(0, 1).atZone(utc).toInstant().toEpochMilli()
        val existing = mapOf("2026-12-05" to 180L, "2026-12-06" to 240L)

        val updated = adjustTrackingEntryTotals(existing, start, end, -1, zoneId = utc)

        assertEquals(mapOf("2026-12-05" to 120L, "2026-12-06" to 180L), updated)
    }

    @Test
    fun taskScopedUpdatesOnlyThatTasksDailyTotals() {
        val start = LocalDate.parse("2026-12-05").atTime(10, 0).atZone(utc).toInstant().toEpochMilli()
        val end = start + 300_000L
        val existing = mapOf("7|2026-12-05" to 600L, "8|2026-12-05" to 90L)

        val updated = adjustTrackingEntryTotals(existing, start, end, -1, taskId = 7L, zoneId = utc)

        assertEquals(mapOf("7|2026-12-05" to 300L, "8|2026-12-05" to 90L), updated)
    }

    @Test
    fun additionsCreateBucketsAndSubtractionNeverGoesNegative() {
        val start = 1_000L
        val end = 61_000L
        assertEquals(mapOf("1970-01-01" to 60L), adjustTrackingEntryTotals(emptyMap(), start, end, 1, zoneId = utc))
        assertEquals(emptyMap<String, Long>(), adjustTrackingEntryTotals(emptyMap(), start, end, -1, zoneId = utc))
    }
}
