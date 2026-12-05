package com.keks.timera.ui.screens
import com.keks.timera.ui.components.MetricCard
import com.keks.timera.ui.theme.*
import com.keks.timera.util.formatDurationShort


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale


@Composable
fun InsightsScreen(
    trackedSeconds: Int,
    weeklyTrackedSeconds: List<Int>,
    focusSessionsToday: Int,
    focusCompleted: Int,
    completedTasks: Int,
    totalTasks: Int,
    weeklyTaskCompletions: List<Int>,
    taskCompletionStreak: Int,
    weeklyHabitCompletions: List<Int>,
    habitStreaks: Map<String, Int>,
    trackedTaskBreakdown: List<Pair<String, Int>>,
    onExportData: () -> Unit,
    onImportData: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("YOUR PROGRESS", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Time well spent.", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("A clearer picture of your productivity.", color = Muted, fontSize = 13.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Tracked today", formatDurationShort(trackedSeconds), PaleIndigo, Indigo, Modifier.weight(1f))
                MetricCard("Focus today", focusSessionsToday.toString(), PaleSky, Color(0xFF0284C7), Modifier.weight(1f))
            }
            Text("$focusCompleted focus sessions completed all-time", color = Muted, fontSize = 11.sp)
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("This week", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (weeklyTrackedSeconds.any { it > 0 }) "Daily tracked time, Monday to Sunday." else "Your tracked time will appear here as you use the timer.", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, day ->
                            val maxSeconds = weeklyTrackedSeconds.maxOrNull()?.coerceAtLeast(1) ?: 1
                            val value = (weeklyTrackedSeconds.getOrElse(index) { 0 }.toFloat() / maxSeconds).coerceIn(0f, 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f)) {
                                Box(Modifier.width(19.dp).height(92.dp).clip(RoundedCornerShape(8.dp)).background(Canvas), contentAlignment = Alignment.BottomCenter) {
                                    if (value > 0f) Box(Modifier.fillMaxWidth().fillMaxHeight(value).clip(RoundedCornerShape(8.dp)).background(Indigo))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(day, color = if (value > 0f) Indigo else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Time by task", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("See where your tracked time goes.", color = Muted, fontSize = 11.sp)
                    if (trackedTaskBreakdown.isEmpty()) {
                        Text("Start the timer from a selected task to build your breakdown.", color = Muted, fontSize = 12.sp)
                    } else {
                        val maxSeconds = trackedTaskBreakdown.maxOf { it.second }.coerceAtLeast(1)
                        trackedTaskBreakdown.forEach { (taskTitle, seconds) ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(taskTitle, modifier = Modifier.weight(1f), color = Ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatDurationShort(seconds), color = Indigo, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { (seconds.toFloat() / maxSeconds).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = Indigo,
                                    trackColor = PaleIndigo
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Task completion", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$completedTasks / $totalTasks", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.width(8.dp))
                        Text("tasks completed", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = Mint,
                        trackColor = PaleMint
                    )
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Task activity", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Completions recorded each day", color = Muted, fontSize = 11.sp)
                        }
                        Text("$taskCompletionStreak day streak", color = Indigo, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        val maxTasks = weeklyTaskCompletions.maxOrNull()?.coerceAtLeast(1) ?: 1
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, day ->
                            val count = weeklyTaskCompletions.getOrElse(index) { 0 }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(count.toString(), color = if (count > 0) Indigo else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(7.dp)).background(Canvas), contentAlignment = Alignment.BottomCenter) {
                                    if (count > 0) Box(Modifier.fillMaxWidth().fillMaxHeight((count.toFloat() / maxTasks).coerceIn(0f, 1f)).clip(RoundedCornerShape(7.dp)).background(Indigo))
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(day, color = Muted, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Habit consistency", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Daily check-ins this week", color = Muted, fontSize = 11.sp)
                        }
                        val weeklyCheckIns = weeklyHabitCompletions.sum()
                        Text("$weeklyCheckIns / 21", color = Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, day ->
                            val count = weeklyHabitCompletions.getOrElse(index) { 0 }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$count/3", color = if (count > 0) Mint else Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(7.dp)).background(Canvas), contentAlignment = Alignment.BottomCenter) {
                                    if (count > 0) Box(Modifier.fillMaxWidth().fillMaxHeight((count / 3f).coerceIn(0f, 1f)).clip(RoundedCornerShape(7.dp)).background(Mint))
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(day, color = Muted, fontSize = 9.sp)
                            }
                        }
                    }
                    HorizontalDivider(color = Line)
                    habitStreaks.forEach { (habit, streak) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(habit, modifier = Modifier.weight(1f), color = Ink, fontSize = 12.sp)
                            Text(if (streak == 1) "1 day" else "$streak days", color = if (streak > 0) Indigo else Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your data, yours to keep", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Create a JSON copy of your tasks, tracked time, focus history and habit check-ins. The file is saved wherever you choose.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    OutlinedButton(onClick = onExportData, modifier = Modifier.fillMaxWidth()) {
                        Text("Export my data")
                    }
                    OutlinedButton(onClick = onImportData, modifier = Modifier.fillMaxWidth()) {
                        Text("Restore from backup")
                    }
                }
            }
        }
        item {
            Text("Insights grow as you track your time. Keep using Timera to discover your patterns.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
