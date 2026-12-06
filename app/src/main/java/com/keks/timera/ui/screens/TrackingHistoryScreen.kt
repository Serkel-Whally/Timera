package com.keks.timera.ui.screens

import com.keks.timera.data.model.TrackingEntry
import com.keks.timera.ui.theme.*
import com.keks.timera.util.formatDurationShort
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TrackingHistoryScreen(
    date: LocalDate,
    entries: List<TrackingEntry>,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    canGoNextDay: Boolean,
    onPickDate: () -> Unit,
    onEditEntry: (TrackingEntry, Int) -> Unit,
    onDeleteEntry: (TrackingEntry) -> Unit
) {
    var editingEntry by remember { mutableStateOf<TrackingEntry?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<TrackingEntry?>(null) }
    var durationMinutes by remember(editingEntry) {
        mutableStateOf(editingEntry?.let { ((it.durationSeconds + 59) / 60).coerceAtLeast(1).toString() } ?: "")
    }
    val totalSeconds = entries.sumOf { it.durationSeconds.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Text("YOUR TIME", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Tracking history", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Review and adjust your recorded sessions.", color = Muted, fontSize = 13.sp)
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = Indigo)
                        Spacer(Modifier.width(9.dp))
                        Text(date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())), color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontSize = 13.sp)
                        IconButton(onClick = onPickDate) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Choose date", tint = Indigo)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPreviousDay) { Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day") }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatSessionDuration(totalSeconds), color = Indigo, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                            Text("${entries.size} ${if (entries.size == 1) "session" else "sessions"}", color = Muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = onNextDay, enabled = canGoNextDay) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day") }
                    }
                }
            }
        }
        if (entries.isEmpty()) {
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(PaleIndigo), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CalendarMonth, null, tint = Indigo, modifier = Modifier.size(23.dp))
                        }
                        Text("No sessions on this day", color = Ink, fontWeight = FontWeight.Bold)
                        Text("Tracked sessions will appear here when you pause the timer.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(PaleSky), contentAlignment = Alignment.Center) {
                            Text(entry.taskTitle.take(1).uppercase(), color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(entry.taskTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                            Text("${timeFormat.format(Date(entry.startMillis))} – ${timeFormat.format(Date(entry.endMillis))}", color = Muted, fontSize = 10.sp)
                            Text(formatSessionDuration(entry.durationSeconds), color = Indigo, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        IconButton(onClick = { editingEntry = entry }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit session duration", tint = Indigo)
                        }
                        IconButton(onClick = { pendingDeleteEntry = entry }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete session", tint = Color(0xFFDC6B55))
                        }
                    }
                }
            }
        }
        item {
            Text("Only sessions recorded after this update can be edited individually. Older time totals remain in your reports.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
    if (pendingDeleteEntry != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            title = { Text("Delete this session?", fontWeight = FontWeight.Bold) },
            text = { Text("This removes the session from your tracking history and adjusts your daily totals.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteEntry?.let(onDeleteEntry)
                    pendingDeleteEntry = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteEntry = null }) { Text("Cancel") } }
        )
    }
    if (editingEntry != null) {
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("Edit session", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(editingEntry?.taskTitle.orEmpty(), color = Muted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = durationMinutes,
                        onValueChange = { durationMinutes = it.filter(Char::isDigit).take(4) },
                        label = { Text("Duration in minutes") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text("The session start time stays the same.", color = Muted, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val minutes = durationMinutes.toIntOrNull()
                    val target = editingEntry
                    if (target != null && minutes != null && minutes in 1..1440) {
                        onEditEntry(target, minutes)
                        editingEntry = null
                    }
                }, enabled = durationMinutes.toIntOrNull()?.let { it in 1..1440 } == true) { Text("Save changes") }
            },
            dismissButton = { TextButton(onClick = { editingEntry = null }) { Text("Cancel") } }
        )
    }
}

private fun formatSessionDuration(seconds: Int): String =
    if (seconds < 60) "${seconds.coerceAtLeast(0)}s" else formatDurationShort(seconds)
