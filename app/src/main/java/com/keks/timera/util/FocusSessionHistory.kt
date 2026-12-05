package com.keks.timera.util

import java.time.LocalDate

fun recordFocusSession(existing: Map<String, Int>, date: LocalDate): Map<String, Int> {
    val key = date.toString()
    return existing.toMutableMap().apply {
        this[key] = ((this[key] ?: 0) + 1).coerceAtMost(Int.MAX_VALUE)
    }
}

fun focusSessionsForDate(history: Map<String, Int>, date: LocalDate): Int =
    (history[date.toString()] ?: 0).coerceAtLeast(0)

fun focusSessionsForWeek(history: Map<String, Int>, date: LocalDate): List<Int> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0L..6L).map { offset -> focusSessionsForDate(history, monday.plusDays(offset)) }
}
