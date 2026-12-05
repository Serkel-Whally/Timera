package com.keks.timera.ui.screens

import com.keks.timera.R
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.ui.components.SectionHeading
import com.keks.timera.ui.components.TaskRow
import com.keks.timera.ui.theme.*
import com.keks.timera.util.formatDuration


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
fun HomeScreen(
    tasks: SnapshotStateList<TimeraTask>,
    trackedSeconds: Int,
    trackerRunning: Boolean,
    selectedTaskId: Long,
    trackingTaskId: Long,
    onSelectTask: (Long) -> Unit,
    onToggleTracker: () -> Unit,
    onOpenFocus: () -> Unit,
    completedHabits: Set<String>,
    onToggleHabit: (String) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("YOUR SPACE", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("Make today count.", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = (-0.7).sp)
                    Text("A little progress goes a long way.", color = Muted, fontSize = 13.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onOpenNotificationSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Notification settings", tint = Muted)
                    }
                    Image(
                        painter = painterResource(R.drawable.timera_hero),
                        contentDescription = "Timera time and focus illustration",
                        modifier = Modifier.size(68.dp)
                    )
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(26.dp), color = Indigo, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("TIME TRACKER", color = Color.White.copy(alpha = .72f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            Spacer(Modifier.height(5.dp))
                            AnimatedContent(targetState = formatDuration(trackedSeconds), label = "tracked-time") { value ->
                                Text(value, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                            }
                        }
                        val pulse by rememberInfiniteTransition(label = "tracker-pulse").animateFloat(
                            initialValue = 1f,
                            targetValue = 1.12f,
                            animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
                            label = "pulse-scale"
                        )
                        Box(Modifier.size(48.dp).graphicsLayer {
                            scaleX = if (trackerRunning) pulse else 1f
                            scaleY = if (trackerRunning) pulse else 1f
                        }.clip(CircleShape).background(Color.White.copy(alpha = .14f)), Alignment.Center) {
                            Icon(Icons.Outlined.Schedule, "Time tracker", tint = Color.White, modifier = Modifier.size(25.dp))
                        }
                    }
                    Text(
                        if (trackerRunning) "Tracking: ${tasks.firstOrNull { it.id == trackingTaskId }?.title ?: "your task"}" else "Choose a task and start tracking your time.",
                        color = Color.White.copy(alpha = .78f), fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onToggleTracker,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Indigo),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
                        ) {
                            Icon(if (trackerRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(if (trackerRunning) "Pause timer" else "Start timer", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("Today", color = Color.White.copy(alpha = .7f), fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            SectionHeading("Your tasks", "View planner", onPlanner = onOpenPlanner)
            Spacer(Modifier.height(10.dp))
            AnimatedVisibility(
                visible = tasks.isNotEmpty(),
                enter = fadeIn(tween(220)) + expandVertically(tween(260)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    tasks.take(3).forEach { task ->
                        TaskRow(
                            task = task,
                            selected = selectedTaskId == task.id,
                            onClick = { if (!trackerRunning) onSelectTask(task.id) }
                        )
                    }
                }
            }
        }
        item {
            SectionHeading("Daily habits", "${completedHabits.size}/3 complete")
            Spacer(Modifier.height(10.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                    listOf("Read for 20 minutes", "Move your body", "Plan tomorrow").forEachIndexed { index, habit ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onToggleHabit(habit) }.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(listOf(PaleSky, PaleMint, PaleIndigo)[index]),
                                Alignment.Center
                            ) {
                                Icon(listOf(Icons.Outlined.MenuBook, Icons.Outlined.FitnessCenter, Icons.Outlined.EventNote)[index], null, tint = listOf(Color(0xFF0284C7), Color(0xFF059669), Indigo)[index], modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(habit, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
                            Box(
                                Modifier.size(25.dp).clip(CircleShape).background(if (habit in completedHabits) Mint else Canvas),
                                Alignment.Center
                            ) {
                                AnimatedContent(targetState = habit in completedHabits, label = "habit-check") { checked ->
                                    if (checked) Icon(Icons.Outlined.Check, "Completed", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (index != 2) HorizontalDivider(color = Line)
                    }
                }
            }
        }
        item {
            Surface(
                color = PaleSky,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenFocus)
            ) {
                Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color.White), Alignment.Center) {
                        Icon(Icons.Outlined.Timer, null, tint = Color(0xFF0284C7))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Need a little focus?", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text("Start a quiet 25-minute session.", color = Muted, fontSize = 11.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFF0284C7))
                }
            }
        }
    }
}
