package com.keks.timera.util

import kotlin.math.ceil

/**
 * Returns whole seconds remaining until an absolute timer deadline.
 * Rounds up so a partially remaining second is still displayed.
 */
fun focusTimerRemainingSeconds(deadlineMillis: Long, nowMillis: Long): Int {
    if (deadlineMillis <= 0L || deadlineMillis <= nowMillis) return 0
    val remainingMillis = deadlineMillis - nowMillis
    return ceil(remainingMillis / 1_000.0)
        .toLong()
        .coerceIn(0L, Int.MAX_VALUE.toLong())
        .toInt()
}

fun isFocusTimerExpired(deadlineMillis: Long, nowMillis: Long): Boolean =
    deadlineMillis > 0L && deadlineMillis <= nowMillis
