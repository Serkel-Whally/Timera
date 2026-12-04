package com.keks.timera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

private val Indigo = Color(0xFF4F46E5)
private val Sky = Color(0xFF38BDF8)
private val Mint = Color(0xFF34D399)
private val Canvas = Color(0xFFF8FAFC)
private val Ink = Color(0xFF1E293B)
private val Muted = Color(0xFF64748B)
private val Line = Color(0xFFE8EDF4)
private val PaleIndigo = Color(0xFFEEF2FF)
private val PaleSky = Color(0xFFE0F2FE)
private val PaleMint = Color(0xFFECFDF5)

private data class TimeraTask(
    val id: Long,
    val title: String,
    val category: String,
    val done: Boolean = false
)

private enum class Tab(val label: String) {
    HOME("Today"), PLANNER("Planner"), FOCUS("Focus"), INSIGHTS("Insights")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(248, 250, 252)
        window.navigationBarColor = android.graphics.Color.rgb(248, 250, 252)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent { TimeraApp() }
    }
}

@Composable
private fun TimeraApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("timera_local", android.content.Context.MODE_PRIVATE) }
    val tasks = remember {
        mutableStateListOf<TimeraTask>().apply {
            val raw = prefs.getString("tasks", null)
            if (raw != null) {
                runCatching {
                    val array = JSONArray(raw)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(TimeraTask(item.getLong("id"), item.getString("title"), item.optString("category", "Personal"), item.optBoolean("done")))
                    }
                }
            }
            if (isEmpty()) {
                addAll(listOf(
                    TimeraTask(1, "Plan the day", "Personal", true),
                    TimeraTask(2, "Deep work session", "Work"),
                    TimeraTask(3, "Read 20 pages", "Learning")
                ))
            }
        }
    }
    fun saveTasks() {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().put("id", task.id).put("title", task.title).put("category", task.category).put("done", task.done))
        }
        prefs.edit().putString("tasks", array.toString()).apply()
    }

    var selectedTab by remember { mutableStateOf(Tab.HOME) }
    var selectedTaskId by remember { mutableLongStateOf(tasks.firstOrNull { !it.done }?.id ?: 2L) }
    var trackerRunning by remember { mutableStateOf(false) }
    var trackedSeconds by remember { mutableIntStateOf(prefs.getInt("tracked_seconds", 0)) }
    var focusSeconds by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }
    var focusCompleted by remember { mutableIntStateOf(prefs.getInt("focus_completed", 0)) }
    var showAddTask by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskCategory by remember { mutableStateOf("Work") }
    var completedHabits by remember { mutableStateOf(prefs.getStringSet("habits", emptySet())?.toSet() ?: emptySet()) }

    LaunchedEffect(trackerRunning) {
        while (trackerRunning) {
            delay(1000)
            trackedSeconds += 1
            if (trackedSeconds % 5 == 0) prefs.edit().putInt("tracked_seconds", trackedSeconds).apply()
        }
    }
    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000)
            focusSeconds -= 1
            if (focusSeconds == 0) {
                focusRunning = false
                focusCompleted += 1
                prefs.edit().putInt("focus_completed", focusCompleted).apply()
            }
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Indigo,
            secondary = Sky,
            tertiary = Mint,
            background = Canvas,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(76.dp)
                ) {
                    Tab.entries.forEach { tab ->
                        val icon = when (tab) {
                            Tab.HOME -> Icons.Outlined.Home
                            Tab.PLANNER -> Icons.Outlined.EventNote
                            Tab.FOCUS -> Icons.Outlined.Timer
                            Tab.INSIGHTS -> Icons.Outlined.Analytics
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                            label = { Text(tab.label, fontSize = 10.sp, fontWeight = if (selectedTab == tab) FontWeight.SemiBold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Indigo,
                                selectedTextColor = Indigo,
                                indicatorColor = PaleIndigo,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = selectedTab,
                label = "tab-content",
                modifier = Modifier.padding(padding)
            ) { tab ->
                when (tab) {
                    Tab.HOME -> HomeScreen(
                        tasks, trackedSeconds, trackerRunning, selectedTaskId,
                        onSelectTask = { selectedTaskId = it },
                        onToggleTracker = { trackerRunning = !trackerRunning },
                        onOpenFocus = { selectedTab = Tab.FOCUS },
                        completedHabits = completedHabits,
                        onToggleHabit = { habit ->
                            completedHabits = if (habit in completedHabits) completedHabits - habit else completedHabits + habit
                            prefs.edit().putStringSet("habits", completedHabits).apply()
                        },
                        onOpenPlanner = { selectedTab = Tab.PLANNER }
                    )
                    Tab.PLANNER -> PlannerScreen(
                        tasks,
                        onToggleTask = { id ->
                            val index = tasks.indexOfFirst { it.id == id }
                            if (index >= 0) tasks[index] = tasks[index].copy(done = !tasks[index].done)
                            saveTasks()
                        },
                        onAddTask = { showAddTask = true }
                    )
                    Tab.FOCUS -> FocusScreen(
                        focusSeconds, focusRunning, focusCompleted,
                        onToggle = { focusRunning = !focusRunning },
                        onReset = { focusRunning = false; focusSeconds = 25 * 60 },
                        onShortBreak = { focusRunning = false; focusSeconds = 5 * 60 }
                    )
                    Tab.INSIGHTS -> InsightsScreen(trackedSeconds, focusCompleted, tasks.count { it.done }, tasks.size)
                }
            }
        }

        if (showAddTask) {
            AlertDialog(
                onDismissRequest = { showAddTask = false },
                title = { Text("Add a task", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it },
                            label = { Text("What do you want to do?") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Text("CATEGORY", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Work", "Learning", "Personal").forEach { category ->
                                FilterChip(
                                    selected = newTaskCategory == category,
                                    onClick = { newTaskCategory = category },
                                    label = { Text(category) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newTaskTitle.isNotBlank()) {
                            val task = TimeraTask(System.currentTimeMillis(), newTaskTitle.trim(), newTaskCategory)
                            tasks.add(task)
                            selectedTaskId = task.id
                            saveTasks()
                            newTaskTitle = ""
                            showAddTask = false
                        }
                    }) { Text("Add task") }
                },
                dismissButton = { TextButton(onClick = { showAddTask = false }) { Text("Cancel") } },
                containerColor = Color.White
            )
        }
    }
}

@Composable
private fun HomeScreen(
    tasks: SnapshotStateList<TimeraTask>,
    trackedSeconds: Int,
    trackerRunning: Boolean,
    selectedTaskId: Long,
    onSelectTask: (Long) -> Unit,
    onToggleTracker: () -> Unit,
    onOpenFocus: () -> Unit,
    completedHabits: Set<String>,
    onToggleHabit: (String) -> Unit,
    onOpenPlanner: () -> Unit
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
                Image(
                    painter = painterResource(R.drawable.timera_hero),
                    contentDescription = "Timera time and focus illustration",
                    modifier = Modifier.size(88.dp)
                )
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
                        if (trackerRunning) "You're tracking time. Stay in your flow." else "Choose a task and start tracking your time.",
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
                            onClick = { onSelectTask(task.id) }
                        )
                    }
                }
            }
        }
        if (recentEntries.isNotEmpty()) {
            item {
                Text("Recent sessions", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentEntries.forEach { entry ->
                        Surface(color = Color.White, shape = RoundedCornerShape(15.dp)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Schedule, null, tint = Indigo, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.taskTitle, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${entry.category} · ${formatEntryTime(entry.startedAt)}", color = Muted, fontSize = 10.sp)
                                }
                                Text(formatDurationShort(entry.durationSeconds), color = Indigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionHeading("Daily habits", "Build consistency")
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

@Composable
private fun PlannerScreen(
    tasks: SnapshotStateList<TimeraTask>,
    onToggleTask: (Long) -> Unit,
    onAddTask: () -> Unit
) {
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
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { index, day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (index == 2) PaleIndigo else Color.Transparent).padding(horizontal = 9.dp, vertical = 10.dp)) {
                    Text(day, color = if (index == 2) Indigo else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
                    Text((index + 2).toString(), color = if (index == 2) Indigo else Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Today's tasks", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            Text("${tasks.count { it.done }} of ${tasks.size} done", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tasks, key = { it.id }) { task ->
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().animateContentSize(tween(220)).clickable { onToggleTask(task.id) }) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(if (task.done) Mint else Canvas), Alignment.Center) {
                            if (task.done) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(task.title, color = if (task.done) Muted else Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(task.category, color = Muted, fontSize = 11.sp)
                        }
                        Text(if (task.done) "DONE" else "TO DO", color = if (task.done) Color(0xFF059669) else Indigo, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    }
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
private fun FocusScreen(
    seconds: Int,
    running: Boolean,
    completed: Int,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onShortBreak: () -> Unit
) {
    val progress by animateFloatAsState(targetValue = seconds / (25f * 60f), label = "focus-progress")
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("FOCUS ON WHAT MATTERS", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(7.dp))
        Text("Focus mode", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("One thing at a time. You've got this.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(38.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = Indigo,
                trackColor = PaleIndigo,
                strokeWidth = 12.dp,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (running) "STAY IN FLOW" else "READY WHEN YOU ARE", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(9.dp))
                AnimatedContent(targetState = formatClock(seconds), label = "focus-clock") { time ->
                    Text(time, color = Ink, fontSize = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp)
                }
                Text("FOCUS SESSION", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
        }
        Spacer(Modifier.height(34.dp))
        Button(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo)
        ) {
            Icon(if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text(if (running) "Pause session" else "Start focusing", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Reset")
            }
            OutlinedButton(onClick = onShortBreak, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("5 min break")
            }
        }
        Spacer(Modifier.height(24.dp))
        Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(PaleMint), Alignment.Center) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF059669))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sessions completed", color = Muted, fontSize = 11.sp)
                    Text("$completed today", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Text("Keep it up", color = Color(0xFF059669), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun InsightsScreen(
    trackedSeconds: Int,
    focusCompleted: Int,
    completedTasks: Int,
    totalTasks: Int,
    timeEntries: List<TimeEntry>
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
                MetricCard("Focus sessions", focusCompleted.toString(), PaleSky, Color(0xFF0284C7), Modifier.weight(1f))
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("This week", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Your tracked time will build this picture.", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, day ->
                            val value = if (index == 2) (trackedSeconds / 3600f).coerceIn(0.08f, 1f) else 0f
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f)) {
                                Box(Modifier.width(19.dp).height(92.dp).clip(RoundedCornerShape(8.dp)).background(Canvas), contentAlignment = Alignment.BottomCenter) {
                                    if (value > 0f) Box(Modifier.fillMaxWidth().fillMaxHeight(value).clip(RoundedCornerShape(8.dp)).background(Indigo))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(day, color = if (index == 2) Indigo else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
            Text("Recent time entries", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (timeEntries.isEmpty()) {
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, null, tint = Indigo)
                        Spacer(Modifier.width(10.dp))
                        Text("Your saved sessions will appear here after you track a task.", color = Muted, fontSize = 12.sp)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeEntries.takeLast(8).reversed().forEach { entry ->
                        Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(PaleIndigo), Alignment.Center) {
                                    Icon(Icons.Outlined.Timer, null, tint = Indigo, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.taskTitle, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${entry.category} · ${formatEntryTime(entry.startedAt)}", color = Muted, fontSize = 10.sp)
                                }
                                Text(formatDurationShort(entry.durationSeconds), color = Indigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            val taskTotals = timeEntries.groupBy { it.taskId }
                .map { (_, entries) -> entries.first().taskTitle to entries.sumOf { it.durationSeconds } }
                .sortedByDescending { it.second }
            if (taskTotals.isNotEmpty()) {
                Text("Time by task", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        taskTotals.take(5).forEach { (title, seconds) ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatDurationShort(seconds), color = Indigo, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { (seconds.toFloat() / taskTotals.first().second.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = Sky,
                                    trackColor = PaleSky
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Insights grow as you track your time. Keep using Timera to discover your patterns.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun TaskRow(task: TimeraTask, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) PaleIndigo else Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (selected) Indigo else Sky))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(task.category, color = Muted, fontSize = 10.sp)
            }
            if (selected) Text("SELECTED", color = Indigo, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
            else Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun SectionHeading(title: String, action: String, onPlanner: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(action, color = Indigo, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = if (onPlanner != null) Modifier.clickable(onClick = onPlanner) else Modifier)
    }
}

@Composable
private fun MetricCard(title: String, value: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(background), Alignment.Center) {
                Icon(Icons.Outlined.Analytics, null, tint = foreground, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(13.dp))
            Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(title, color = Muted, fontSize = 10.sp)
        }
    }
}

private fun formatDuration(seconds: Int): String {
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

private fun formatEntryTime(timestamp: Long): String =
    SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(timestamp))

private fun formatClock(seconds: Int): String =
    String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)
