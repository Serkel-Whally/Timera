package com.keks.timera.data.model

data class TrackingEntry(
    val id: Long,
    val taskId: Long,
    val taskTitle: String,
    val startMillis: Long,
    val endMillis: Long
) {
    val durationSeconds: Int
        get() = ((endMillis - startMillis) / 1_000L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
}
