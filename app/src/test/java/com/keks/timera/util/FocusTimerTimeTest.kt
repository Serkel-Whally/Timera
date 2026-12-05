package com.keks.timera.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerTimeTest {
    @Test
    fun roundsPartialSecondUpForCountdownDisplay() {
        assertEquals(2, focusTimerRemainingSeconds(2_500L, 1_000L))
        assertEquals(1, focusTimerRemainingSeconds(1_001L, 1_000L))
    }

    @Test
    fun returnsZeroAtOrAfterDeadline() {
        assertEquals(0, focusTimerRemainingSeconds(1_000L, 1_000L))
        assertEquals(0, focusTimerRemainingSeconds(900L, 1_000L))
    }

    @Test
    fun invalidDeadlineReturnsZero() {
        assertEquals(0, focusTimerRemainingSeconds(0L, 0L))
        assertEquals(0, focusTimerRemainingSeconds(-1L, 0L))
    }

    @Test
    fun expirationRequiresAValidDeadlineThatHasPassed() {
        assertTrue(isFocusTimerExpired(1_000L, 1_000L))
        assertTrue(isFocusTimerExpired(900L, 1_000L))
        assertFalse(isFocusTimerExpired(1_001L, 1_000L))
        assertFalse(isFocusTimerExpired(0L, 1_000L))
    }
}
