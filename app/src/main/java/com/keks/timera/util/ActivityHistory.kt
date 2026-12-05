package com.keks.timera.util

import java.time.LocalDate

fun recordTaskCompletion(existing: Map<String, Int>, date: LocalDate): Map<String, Int> {
    val key = date.toString()
    return existing.toMutableMap().apply {
        this[key] = ((this[key] ?: 0) + 1).coerceAtMost(Int.MAX_VALUE)
    }
}

fun undoTaskCompletion(existing: Map<String, Int>, date: LocalDate): Map<String, Int> {
    val key = date.toString()
    val updated = existing.toMutableMap()
    val remaining = ((updated[key] ?: 0) - 1).coerceAtLeast(0)
    if (remaining == 0) updated.remove(key) else updated[key] = remaining
    return updated
}

fun taskCompletionsForWeek(history: Map<String, Int>, date: LocalDate): List<Int> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0L..6L).map { offset -> (history[monday.plusDays(offset).toString()] ?: 0).coerceAtLeast(0) }
}

/** Keeps a streak alive during the current day before today's first completion. */
fun currentTaskStreak(history: Map<String, Int>, today: LocalDate): Int {
    var cursor = if ((history[today.toString()] ?: 0) > 0) today else today.minusDays(1)
    var streak = 0
    while ((history[cursor.toString()] ?: 0) > 0) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

fun habitCompletionsForWeek(
    history: Map<String, Set<String>>,
    date: LocalDate,
    trackedHabitCount: Int
): List<Int> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0L..6L).map { offset ->
        (history[monday.plusDays(offset).toString()]?.size ?: 0).coerceIn(0, trackedHabitCount)
    }
}

fun currentHabitStreak(history: Map<String, Set<String>>, habit: String, today: LocalDate): Int {
    var cursor = if (habit in history[today.toString()].orEmpty()) today else today.minusDays(1)
    var streak = 0
    while (habit in history[cursor.toString()].orEmpty()) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
