package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskTrackingHistoryTest {
    private val utc = ZoneId.of("UTC")

    @Test
    fun recordsTimeAgainstTaskAndSplitsAtMidnight() {
        val start = LocalDate.parse("2026-12-04").atTime(23, 59).atZone(utc).toInstant().toEpochMilli()
        val end = LocalDate.parse("2026-12-05").atTime(0, 1).atZone(utc).toInstant().toEpochMilli()

        val result = addTaskTrackingInterval(emptyMap(), 42L, start, end, utc)

        assertEquals(60L, result["42|2026-12-04"])
        assertEquals(60L, result["42|2026-12-05"])
    }

    @Test
    fun totalsAreGroupedByTaskAcrossDays() {
        val history = mapOf(
            "1|2026-12-04" to 120L,
            "1|2026-12-05" to 180L,
            "2|2026-12-05" to 60L
        )

        assertEquals(mapOf(1L to 300L, 2L to 60L), taskTrackingTotals(history))
    }

    @Test
    fun invalidIntervalsAndMalformedKeysAreIgnored() {
        val history = mapOf("bad-key" to 99L, "0|2026-12-05" to 30L)
        assertEquals(history, addTaskTrackingInterval(history, 2L, 500L, 400L, utc))
        assertEquals(emptyMap<Long, Long>(), taskTrackingTotals(history))
    }
}
