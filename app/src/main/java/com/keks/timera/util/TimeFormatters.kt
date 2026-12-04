package com.keks.timera.util

import java.util.Locale

fun formatDuration(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, secs)
    else String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
}

private fun formatDurationShort(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun formatClock(seconds: Int): String =
    String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)
