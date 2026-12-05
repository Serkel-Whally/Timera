package com.keks.timera
import com.keks.timera.data.model.Tab
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.ui.screens.*
import com.keks.timera.ui.theme.*
import com.keks.timera.util.addTrackingInterval
import com.keks.timera.util.trackingSecondsForDate
import com.keks.timera.util.trackingWeekEndingOn
import com.keks.timera.util.recordFocusSession
import com.keks.timera.util.focusSessionsForDate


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
import java.time.LocalDate


@Composable
fun TimeraApp() {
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
    var trackerStartedAtMillis by remember { mutableLongStateOf(prefs.getLong("tracker_started_at", 0L)) }
    var trackerRunning by remember { mutableStateOf(prefs.getBoolean("tracker_running", false) && trackerStartedAtMillis > 0L) }
    val trackingByDay = remember {
        mutableStateMapOf<String, Long>().apply {
            runCatching {
                val saved = prefs.getString("tracking_days", null)
                if (!saved.isNullOrBlank()) {
                    val json = JSONObject(saved)
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, json.optLong(key, 0L).coerceAtLeast(0L))
                    }
                }
            }
        }
    }
    var trackerNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val liveTrackingHistory = if (trackerRunning) {
        addTrackingInterval(trackingByDay.toMap(), trackerStartedAtMillis, trackerNowMillis)
    } else trackingByDay.toMap()
    val today = LocalDate.now()
    val trackedTodaySeconds = trackingSecondsForDate(liveTrackingHistory, today)
    val weeklyTrackedSeconds = trackingWeekEndingOn(liveTrackingHistory, today)
    fun persistTrackingHistory(history: Map<String, Long>) {
        val json = JSONObject()
        history.forEach { (date, seconds) -> json.put(date, seconds) }
        prefs.edit().putString("tracking_days", json.toString()).apply()
    }
    val focusSessionsByDay = remember {
        mutableStateMapOf<String, Int>().apply {
            runCatching {
                val saved = prefs.getString("focus_sessions_by_day", null)
                if (!saved.isNullOrBlank()) {
                    val json = JSONObject(saved)
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, json.optInt(key, 0).coerceAtLeast(0))
                    }
                }
            }
        }
    }
    fun persistFocusSessions(history: Map<String, Int>) {
        val json = JSONObject()
        history.forEach { (date, count) -> json.put(date, count) }
        prefs.edit().putString("focus_sessions_by_day", json.toString()).apply()
    }
    val focusSessionsToday = focusSessionsForDate(focusSessionsByDay, LocalDate.now())
    var focusSeconds by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }
    var focusIsBreak by remember { mutableStateOf(false) }
    var focusCompleted by remember { mutableIntStateOf(prefs.getInt("focus_completed", 0)) }
    var showAddTask by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskCategory by remember { mutableStateOf("Work") }
    var completedHabits by remember { mutableStateOf(prefs.getStringSet("habits", emptySet())?.toSet() ?: emptySet()) }

    LaunchedEffect(trackerRunning) {
        while (trackerRunning) {
            delay(1000)
            trackerNowMillis = System.currentTimeMillis()
        }
    }
    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000)
            focusSeconds -= 1
            if (focusSeconds == 0) {
                focusRunning = false
                if (!focusIsBreak) {
                    focusCompleted += 1
                    prefs.edit().putInt("focus_completed", focusCompleted).apply()
                    val updatedHistory = recordFocusSession(focusSessionsByDay.toMap(), LocalDate.now())
                    focusSessionsByDay.clear()
                    focusSessionsByDay.putAll(updatedHistory)
                    persistFocusSessions(updatedHistory)
                }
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
                        tasks, trackedTodaySeconds, trackerRunning, selectedTaskId,
                        onSelectTask = { selectedTaskId = it },
                        onToggleTracker = {
                            if (trackerRunning) {
                                val now = System.currentTimeMillis()
                                val updatedHistory = addTrackingInterval(trackingByDay.toMap(), trackerStartedAtMillis, now)
                                trackingByDay.clear()
                                trackingByDay.putAll(updatedHistory)
                                persistTrackingHistory(updatedHistory)
                                trackerStartedAtMillis = 0L
                                trackerRunning = false
                                trackerNowMillis = now
                                prefs.edit().putBoolean("tracker_running", false).remove("tracker_started_at").apply()
                            } else {
                                val now = System.currentTimeMillis()
                                trackerStartedAtMillis = now
                                trackerNowMillis = now
                                trackerRunning = true
                                prefs.edit().putLong("tracker_started_at", now).putBoolean("tracker_running", true).apply()
                            }
                        },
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
                        focusSeconds, focusRunning, focusCompleted, focusIsBreak,
                        onToggle = {
                            if (focusRunning) {
                                focusRunning = false
                            } else {
                                if (focusSeconds <= 0) focusSeconds = if (focusIsBreak) 5 * 60 else 25 * 60
                                focusRunning = true
                            }
                        },
                        onReset = { focusRunning = false; focusIsBreak = false; focusSeconds = 25 * 60 },
                        onShortBreak = { focusRunning = false; focusIsBreak = true; focusSeconds = 5 * 60 }
                    )
                    Tab.INSIGHTS -> InsightsScreen(trackedTodaySeconds, weeklyTrackedSeconds, focusSessionsToday, focusCompleted, tasks.count { it.done }, tasks.size)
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
