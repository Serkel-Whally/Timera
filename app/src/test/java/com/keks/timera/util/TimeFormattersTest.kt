package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormattersTest {
    @Test
    fun formatDurationUsesMinutesAndSecondsBelowAnHour() {
        assertEquals("00:00", formatDuration(0))
        assertEquals("01:05", formatDuration(65))
        assertEquals("59:59", formatDuration(3599))
    }

    @Test
    fun formatDurationIncludesHoursWhenNeeded() {
        assertEquals("01:00:00", formatDuration(3600))
        assertEquals("02:03:04", formatDuration(7384))
    }

    @Test
    fun formatDurationShortUsesReadableUnits() {
        assertEquals("0m", formatDurationShort(0))
        assertEquals("11m", formatDurationShort(719))
        assertEquals("12m", formatDurationShort(720))
        assertEquals("1h 5m", formatDurationShort(3900))
    }

    @Test
    fun formatClockAlwaysUsesMinutesAndSeconds() {
        assertEquals("00:00", formatClock(0))
        assertEquals("25:00", formatClock(1500))
        assertEquals("05:09", formatClock(309))
    }
}
