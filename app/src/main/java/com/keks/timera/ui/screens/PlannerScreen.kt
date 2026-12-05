package com.keks.timera.ui.screens
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.ui.theme.*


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
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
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
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle


@Composable
fun PlannerScreen(
    tasks: SnapshotStateList<TimeraTask>,
    onToggleTask: (Long) -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (TimeraTask) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddToCalendar: (TimeraTask) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val today = LocalDate.now()
    var selectedDate by remember(today) { mutableStateOf(today) }
    val filteredTasks = tasks.filter { selectedCategory == "All" || it.category == selectedCategory }
    fun dueDate(task: TimeraTask): LocalDate? = task.dueAtMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    val overdueTasks = if (selectedDate == today) filteredTasks.filter {
        !it.done && dueDate(it)?.isBefore(today) == true
    } else emptyList()
    val scheduledTasks = filteredTasks.filter { dueDate(it) == selectedDate }
    val anytimeTasks = filteredTasks.filter { it.dueAtMillis == null }
    val visibleTasks = (overdueTasks + scheduledTasks + anytimeTasks)
        .distinctBy { it.id }
        .sortedWith(compareBy<TimeraTask> { it.done }.thenBy { it.dueAtMillis ?: Long.MAX_VALUE })

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PLAN WITH PURPOSE", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Your planner", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Keep your next step clear.", color = Muted, fontSize = 13.sp)
            }
            FilledIconButton(onClick = onAddTask, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Indigo)) {
                Icon(Icons.Outlined.Add, "Add task", tint = Color.White)
            }
        }
        Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val monday = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
            (0L..6L).forEach { offset ->
                val date = monday.plusDays(offset)
                val isSelected = date == selectedDate
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) PaleIndigo else Color.Transparent)
                        .clickable { selectedDate = date }
                        .semantics {
                            contentDescription = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
                            selected = isSelected
                        }
                        .padding(horizontal = 9.dp, vertical = 10.dp)
                ) {
                    Text(date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()).take(3), color = if (isSelected) Indigo else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
                    Text(date.dayOfMonth.toString(), color = if (isSelected) Indigo else Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("All", "Work", "Learning", "Personal").forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category, fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily schedule", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())), color = Muted, fontSize = 11.sp)
            }
            Text("${visibleTasks.count { it.done }} of ${visibleTasks.size} done", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleTasks.isEmpty()) {
                item {
                    Text(
                        "Nothing planned for this day yet. Add a task or choose another date.",
                        color = Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            if (overdueTasks.isNotEmpty()) {
                item { PlannerSectionLabel("OVERDUE") }
                items(overdueTasks, key = { it.id }) { task ->
                    PlannerTaskItem(task, onToggleTask, onEditTask, onDeleteTask, onAddToCalendar)
                }
            }
            if (scheduledTasks.isNotEmpty()) {
                item { PlannerSectionLabel("SCHEDULED") }
                items(scheduledTasks, key = { it.id }) { task ->
                    PlannerTaskItem(task, onToggleTask, onEditTask, onDeleteTask, onAddToCalendar)
                }
            }
            if (anytimeTasks.isNotEmpty()) {
                item { PlannerSectionLabel("ANYTIME") }
                items(anytimeTasks, key = { it.id }) { task ->
                    PlannerTaskItem(task, onToggleTask, onEditTask, onDeleteTask, onAddToCalendar)
                }
            }
            item {
                OutlinedButton(onClick = onAddTask, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Add another task")
                }
            }
        }
    }
}

@Composable
private fun PlannerSectionLabel(label: String) {
    Text(
        label,
        color = Muted,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun PlannerTaskItem(
    task: TimeraTask,
    onToggleTask: (Long) -> Unit,
    onEditTask: (TimeraTask) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddToCalendar: (TimeraTask) -> Unit
) {
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(220)).clickable { onToggleTask(task.id) }
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (task.done) Mint else Canvas), Alignment.Center) {
                if (task.done) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, color = if (task.done) Muted else Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(task.category, color = Muted, fontSize = 11.sp)
                task.dueAtMillis?.let { dueAt ->
                    val dueLabel = java.text.SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(java.util.Date(dueAt))
                    Text("Due $dueLabel", color = if (dueAt < System.currentTimeMillis() && !task.done) Color(0xFFDC6B55) else Indigo, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
                if (task.reminderAtMillis != null) Text("Reminder set", color = Muted, fontSize = 9.sp)
                if (task.recurrence != "Never") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Repeat, null, tint = Indigo, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(task.recurrence, color = Indigo, fontSize = 9.sp)
                    }
                }
            }
            Text(if (task.done) "DONE" else "TO DO", color = if (task.done) Color(0xFF059669) else Indigo, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Task options", tint = Muted)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit task") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                        onClick = { menuExpanded = false; onEditTask(task) }
                    )
                    if (task.dueAtMillis != null) {
                        DropdownMenuItem(
                            text = { Text("Add to calendar") },
                            leadingIcon = { Icon(Icons.Outlined.EventNote, null) },
                            onClick = { menuExpanded = false; onAddToCalendar(task) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete task", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onDeleteTask(task.id) }
                    )
                }
            }
        }
    }
}
