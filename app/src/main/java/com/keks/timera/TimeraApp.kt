package com.keks.timera
import com.keks.timera.data.model.Tab
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.data.model.TrackingEntry
import com.keks.timera.data.repository.TimeraPreferencesRepository
import com.keks.timera.ui.screens.*
import com.keks.timera.ui.theme.*
import com.keks.timera.util.addTrackingInterval
import com.keks.timera.util.addTaskTrackingInterval
import com.keks.timera.util.taskTrackingTotals
import com.keks.timera.util.adjustTrackingEntryTotals
import com.keks.timera.util.trackingSecondsForDate
import com.keks.timera.util.trackingWeekEndingOn
import com.keks.timera.util.recordFocusSession
import com.keks.timera.util.focusSessionsForDate
import com.keks.timera.util.focusTimerRemainingSeconds
import com.keks.timera.util.isFocusTimerExpired
import com.keks.timera.util.nextRecurringTask
import com.keks.timera.util.recordTaskCompletion
import com.keks.timera.util.undoTaskCompletion
import com.keks.timera.util.taskCompletionsForWeek
import com.keks.timera.util.currentTaskStreak
import com.keks.timera.util.habitCompletionsForWeek
import com.keks.timera.util.currentHabitStreak
import com.keks.timera.notifications.FocusNotificationScheduler
import com.keks.timera.notifications.TaskReminderScheduler


import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Build
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.provider.CalendarContract
import android.provider.Settings as AndroidSettings
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.outlined.History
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
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar


@Composable
fun TimeraApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("timera_local", android.content.Context.MODE_PRIVATE) }
    val repository = remember(prefs) { TimeraPreferencesRepository(prefs) }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            val backup = JSONObject().apply {
                put("format", "timera-backup")
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("preferences", JSONObject().apply {
                    prefs.all.forEach { (key, value) ->
                        val typedValue = when (value) {
                            is Set<*> -> JSONObject().put("type", "string_set").put("value", JSONArray().also { array -> value.filterIsInstance<String>().forEach(array::put) })
                            is String -> JSONObject().put("type", "string").put("value", value)
                            is Boolean -> JSONObject().put("type", "boolean").put("value", value)
                            is Int -> JSONObject().put("type", "int").put("value", value)
                            is Long -> JSONObject().put("type", "long").put("value", value)
                            is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
                            else -> null
                        }
                        if (typedValue != null) put(key, typedValue)
                    }
                })
            }
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(backup.toString(2)) }
                    ?: error("Unable to open destination")
            }.isSuccess
            Toast.makeText(context, if (saved) "Timera data exported" else "Couldn't save your backup", Toast.LENGTH_LONG).show()
        }
    }
    var pendingRestorePreferences by remember { mutableStateOf<JSONObject?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val parsed = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { JSONObject(it.readText()) }
                    ?: error("Unable to read backup")
            }.getOrNull()
            val preferences = parsed?.optJSONObject("preferences")
            val valid = parsed != null && parsed.optString("format") == "timera-backup" && parsed.optInt("version") == 2 && preferences != null
            if (valid) pendingRestorePreferences = preferences
            else Toast.makeText(context, "This isn't a supported Timera backup.", Toast.LENGTH_LONG).show()
        }
    }
    val tasks = remember {
        mutableStateListOf<TimeraTask>().apply { addAll(repository.loadTasks()) }
    }
    fun saveTasks() = repository.saveTasks(tasks.toList())

    var selectedTab by remember { mutableStateOf(Tab.HOME) }
    var selectedTaskId by remember { mutableLongStateOf(tasks.firstOrNull { !it.done }?.id ?: 2L) }
    var trackerTaskId by remember { mutableLongStateOf(repository.getLong("tracker_task_id", selectedTaskId)) }
    var trackerStartedAtMillis by remember { mutableLongStateOf(repository.getLong("tracker_started_at", 0L)) }
    var trackerRunning by remember { mutableStateOf(repository.getBoolean("tracker_running", false) && trackerStartedAtMillis > 0L) }
    val trackingByDay = remember {
        mutableStateMapOf<String, Long>().apply {
            putAll(repository.loadLongHistory("tracking_days"))
        }
    }
    var trackerNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val liveTrackingHistory = if (trackerRunning) {
        addTrackingInterval(trackingByDay.toMap(), trackerStartedAtMillis, trackerNowMillis)
    } else trackingByDay.toMap()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = java.time.ZonedDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val millisUntilMidnight = java.time.Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
            delay(millisUntilMidnight)
            today = LocalDate.now()
        }
    }
    val trackedTodaySeconds = trackingSecondsForDate(liveTrackingHistory, today)
    val weeklyTrackedSeconds = trackingWeekEndingOn(liveTrackingHistory, today)
    fun persistTrackingHistory(history: Map<String, Long>) {
        repository.saveLongHistory("tracking_days", history)
    }
    val taskTrackingByDay = remember {
        mutableStateMapOf<String, Long>().apply { putAll(repository.loadLongHistory("task_tracking_days")) }
    }
    val trackingEntries = remember {
        mutableStateListOf<TrackingEntry>().apply { addAll(repository.loadTrackingEntries()) }
    }
    var historyDate by remember { mutableStateOf(LocalDate.now()) }
    val liveTaskTrackingHistory = if (trackerRunning) {
        addTaskTrackingInterval(taskTrackingByDay.toMap(), trackerTaskId, trackerStartedAtMillis, trackerNowMillis)
    } else taskTrackingByDay.toMap()
    val taskTimeTotals = taskTrackingTotals(liveTaskTrackingHistory)
    val trackedTaskBreakdown = tasks.mapNotNull { task ->
        val seconds = taskTimeTotals[task.id] ?: 0L
        if (seconds > 0L) task.title to seconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else null
    }.sortedByDescending { it.second }.take(5)
    fun persistTaskTrackingHistory(history: Map<String, Long>) {
        taskTrackingByDay.clear()
        taskTrackingByDay.putAll(history)
        repository.saveLongHistory("task_tracking_days", history)
    }
    val focusSessionsByDay = remember {
        mutableStateMapOf<String, Int>().apply {
            putAll(repository.loadIntHistory("focus_sessions_by_day"))
        }
    }
    fun persistFocusSessions(history: Map<String, Int>) {
        repository.saveIntHistory("focus_sessions_by_day", history)
    }
    val focusSessionsToday = focusSessionsForDate(focusSessionsByDay, today)
    val taskCompletionsByDay = remember {
        mutableStateMapOf<String, Int>().apply {
            putAll(repository.loadIntHistory("task_completions_by_day"))
        }
    }
    fun persistTaskCompletions(history: Map<String, Int>) {
        taskCompletionsByDay.clear()
        taskCompletionsByDay.putAll(history)
        repository.saveIntHistory("task_completions_by_day", history)
    }
    val weeklyTaskCompletions = taskCompletionsForWeek(taskCompletionsByDay, today)
    val taskCompletionStreak = currentTaskStreak(taskCompletionsByDay, today)
    val restoredFocusDeadline = remember { repository.getLong("focus_deadline_at", 0L) }
    val restoredFocusWasRunning = remember { repository.getBoolean("focus_running", false) }
    val restoredFocusIsBreak = remember { repository.getBoolean("focus_is_break", false) }
    val restoredFocusSeconds = remember { repository.getInt("focus_seconds", 25 * 60).coerceIn(0, 25 * 60) }
    val restoredRemainingSeconds = if (restoredFocusWasRunning && restoredFocusDeadline > 0L) {
        focusTimerRemainingSeconds(restoredFocusDeadline, System.currentTimeMillis())
    } else restoredFocusSeconds
    var focusSeconds by remember { mutableIntStateOf(restoredRemainingSeconds) }
    var focusRunning by remember { mutableStateOf(restoredFocusWasRunning && restoredFocusDeadline > System.currentTimeMillis()) }
    var focusDeadlineMillis by remember { mutableLongStateOf(if (restoredFocusWasRunning) restoredFocusDeadline else 0L) }
    var focusIsBreak by remember { mutableStateOf(restoredFocusIsBreak) }
    var pendingTaskReminder by remember { mutableStateOf<TimeraTask?>(null) }
    val focusNotificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && focusDeadlineMillis > 0L) {
            FocusNotificationScheduler.schedule(context, focusDeadlineMillis, focusIsBreak)
        }
        if (granted) {
            pendingTaskReminder?.let { task ->
                task.reminderAtMillis?.let { TaskReminderScheduler.schedule(context, task.id, task.title, it) }
                pendingTaskReminder = null
            }
        }
    }
    var focusCompleted by remember { mutableIntStateOf(repository.getInt("focus_completed", 0)) }
    var showAddTask by remember { mutableStateOf(false) }
    var editingTaskId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteTaskId by remember { mutableStateOf<Long?>(null) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskCategory by remember { mutableStateOf("Work") }
    var newTaskDueAtMillis by remember { mutableStateOf<Long?>(null) }
    var newTaskReminderAtMillis by remember { mutableStateOf<Long?>(null) }
    var newTaskRecurrence by remember { mutableStateOf("Never") }

    fun chooseTaskDateTime(onSelected: (Long) -> Unit) {
        val now = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        selected.set(Calendar.HOUR_OF_DAY, hour)
                        selected.set(Calendar.MINUTE, minute)
                        onSelected(selected.timeInMillis)
                    },
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE),
                    false
                ).show()
            },
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
    var completedHabits by remember(today) { mutableStateOf(repository.loadStringSet("habits_${today}")) }
    val trackedHabitNames = listOf("Read for 20 minutes", "Move your body", "Plan tomorrow")
    val habitHistory = remember(today) {
        buildMap<String, Set<String>> {
            (0L..365L).forEach { offset ->
                val date = today.minusDays(offset)
                put(date.toString(), repository.loadStringSet("habits_${date}"))
            }
        }
    }
    val weeklyHabitCompletions = habitCompletionsForWeek(habitHistory, today, trackedHabitNames.size)
    val habitStreaks = trackedHabitNames.associateWith { currentHabitStreak(habitHistory, it, today) }

    LaunchedEffect(trackerRunning) {
        while (trackerRunning) {
            delay(1000)
            trackerNowMillis = System.currentTimeMillis()
        }
    }
    fun completeFocusSession() {
        FocusNotificationScheduler.cancelScheduled(context)
        if (!focusIsBreak) {
            focusCompleted += 1
            repository.putInt("focus_completed", focusCompleted)
            val updatedHistory = recordFocusSession(focusSessionsByDay.toMap(), LocalDate.now())
            focusSessionsByDay.clear()
            focusSessionsByDay.putAll(updatedHistory)
            persistFocusSessions(updatedHistory)
        }
        focusRunning = false
        focusDeadlineMillis = 0L
        repository.putBoolean("focus_running", false)
        repository.remove("focus_deadline_at")
        repository.putInt("focus_seconds", 0)
    }

    LaunchedEffect(Unit) {
        if (restoredFocusWasRunning && isFocusTimerExpired(restoredFocusDeadline, System.currentTimeMillis())) {
            focusSeconds = 0
            completeFocusSession()
        } else if (
            restoredFocusWasRunning &&
            restoredFocusDeadline > System.currentTimeMillis() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        ) {
            FocusNotificationScheduler.schedule(context, restoredFocusDeadline, restoredFocusIsBreak)
        }
    }
    LaunchedEffect(focusRunning, focusDeadlineMillis) {
        while (focusRunning && focusDeadlineMillis > 0L) {
            val remaining = focusTimerRemainingSeconds(focusDeadlineMillis, System.currentTimeMillis())
            focusSeconds = remaining
            if (remaining <= 0) {
                completeFocusSession()
                break
            }
            delay(250L)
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
                            Tab.HISTORY -> Icons.Outlined.History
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
                        tasks, trackedTodaySeconds, trackerRunning, selectedTaskId, trackerTaskId,
                        onSelectTask = { selectedTaskId = it },
                        onToggleTracker = {
                            if (trackerRunning) {
                                val now = System.currentTimeMillis()
                                val updatedHistory = addTrackingInterval(trackingByDay.toMap(), trackerStartedAtMillis, now)
                                trackingByDay.clear()
                                trackingByDay.putAll(updatedHistory)
                                persistTrackingHistory(updatedHistory)
                                val taskHistory = addTaskTrackingInterval(taskTrackingByDay.toMap(), trackerTaskId, trackerStartedAtMillis, now)
                                persistTaskTrackingHistory(taskHistory)
                                if (trackerStartedAtMillis > 0L && now > trackerStartedAtMillis) {
                                    val nextId = maxOf(now, (trackingEntries.maxOfOrNull { it.id } ?: 0L) + 1L)
                                    trackingEntries.add(
                                        TrackingEntry(
                                            id = nextId,
                                            taskId = trackerTaskId,
                                            taskTitle = tasks.firstOrNull { it.id == trackerTaskId }?.title ?: "Unassigned task",
                                            startMillis = trackerStartedAtMillis,
                                            endMillis = now
                                        )
                                    )
                                    repository.saveTrackingEntries(trackingEntries.toList())
                                }
                                trackerStartedAtMillis = 0L
                                trackerRunning = false
                                trackerNowMillis = now
                                repository.putBoolean("tracker_running", false)
                                repository.remove("tracker_started_at")
                            } else {
                                val now = System.currentTimeMillis()
                                trackerStartedAtMillis = now
                                trackerNowMillis = now
                                trackerTaskId = selectedTaskId
                                trackerRunning = true
                                repository.putLong("tracker_started_at", now)
                                repository.putLong("tracker_task_id", trackerTaskId)
                                repository.putBoolean("tracker_running", true)
                            }
                        },
                        onOpenFocus = { selectedTab = Tab.FOCUS },
                        completedHabits = completedHabits,
                        onToggleHabit = { habit ->
                            completedHabits = if (habit in completedHabits) completedHabits - habit else completedHabits + habit
                            repository.saveStringSet("habits_${today}", completedHabits)
                        },
                        onOpenPlanner = { selectedTab = Tab.PLANNER },
                        onOpenNotificationSettings = {
                            val settingsIntent = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(settingsIntent) }
                        }
                    )
                    Tab.PLANNER -> PlannerScreen(
                        tasks,
                        onToggleTask = { id ->
                            val index = tasks.indexOfFirst { it.id == id }
                            if (index >= 0) {
                                val original = tasks[index]
                                val completedAt = System.currentTimeMillis()
                                val updated = original.copy(
                                    done = !original.done,
                                    completedAtMillis = if (!original.done) completedAt else null
                                )
                                tasks[index] = updated
                                val completionDate = if (!original.done) {
                                    LocalDate.now()
                                } else {
                                    original.completedAtMillis?.let {
                                        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                                    }
                                }
                                if (completionDate != null) {
                                    val taskHistory = if (updated.done) {
                                        recordTaskCompletion(taskCompletionsByDay.toMap(), completionDate)
                                    } else {
                                        undoTaskCompletion(taskCompletionsByDay.toMap(), completionDate)
                                    }
                                    persistTaskCompletions(taskHistory)
                                }
                                if (updated.done) {
                                    TaskReminderScheduler.cancel(context, id)
                                    val nextId = maxOf(
                                        System.currentTimeMillis(),
                                        (tasks.maxOfOrNull { it.id } ?: 0L) + 1L
                                    )
                                    nextRecurringTask(updated, nextId, System.currentTimeMillis())?.let { nextTask ->
                                        tasks.add(nextTask)
                                        nextTask.reminderAtMillis?.let { reminder ->
                                            TaskReminderScheduler.schedule(context, nextTask.id, nextTask.title, reminder)
                                        }
                                    }
                                } else {
                                    updated.reminderAtMillis?.let { TaskReminderScheduler.schedule(context, id, updated.title, it) }
                                }
                            }
                            saveTasks()
                        },
                        onAddTask = {
                            editingTaskId = null
                            newTaskTitle = ""
                            newTaskCategory = "Work"
                            newTaskDueAtMillis = null
                            newTaskReminderAtMillis = null
                            newTaskRecurrence = "Never"
                            showAddTask = true
                        },
                        onEditTask = { task ->
                            editingTaskId = task.id
                            newTaskTitle = task.title
                            newTaskCategory = task.category
                            newTaskDueAtMillis = task.dueAtMillis
                            newTaskReminderAtMillis = task.reminderAtMillis
                            newTaskRecurrence = task.recurrence
                            showAddTask = true
                        },
                        onDeleteTask = { pendingDeleteTaskId = it },
                        onAddToCalendar = { task ->
                            val start = task.dueAtMillis ?: return@PlannerScreen
                            val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
                                data = CalendarContract.Events.CONTENT_URI
                                putExtra(CalendarContract.Events.TITLE, task.title)
                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 60L * 60L * 1000L)
                                putExtra(CalendarContract.Events.DESCRIPTION, "Planned in Timera")
                            }
                            runCatching { context.startActivity(calendarIntent) }
                        }
                    )
                    Tab.FOCUS -> FocusScreen(
                        focusSeconds, focusRunning, focusCompleted, focusIsBreak,
                        onToggle = {
                            if (focusRunning) {
                                val remaining = focusTimerRemainingSeconds(focusDeadlineMillis, System.currentTimeMillis())
                                focusSeconds = remaining
                                focusRunning = false
                                focusDeadlineMillis = 0L
                                repository.putInt("focus_seconds", remaining)
                                repository.putBoolean("focus_running", false)
                                repository.remove("focus_deadline_at")
                                FocusNotificationScheduler.cancel(context)
                            } else {
                                val duration = if (focusSeconds <= 0) {
                                    if (focusIsBreak) 5 * 60 else 25 * 60
                                } else focusSeconds
                                focusSeconds = duration
                                focusDeadlineMillis = System.currentTimeMillis() + duration * 1000L
                                focusRunning = true
                                repository.putInt("focus_seconds", duration)
                                repository.putBoolean("focus_is_break", focusIsBreak)
                                repository.putLong("focus_deadline_at", focusDeadlineMillis)
                                repository.putBoolean("focus_running", true)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    focusNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    FocusNotificationScheduler.schedule(context, focusDeadlineMillis, focusIsBreak)
                                }
                            }
                        },
                        onReset = {
                            focusRunning = false
                            focusDeadlineMillis = 0L
                            focusIsBreak = false
                            focusSeconds = 25 * 60
                            repository.putBoolean("focus_running", false)
                            repository.remove("focus_deadline_at")
                            FocusNotificationScheduler.cancel(context)
                            repository.putInt("focus_seconds", focusSeconds)
                            repository.putBoolean("focus_is_break", false)
                        },
                        onShortBreak = {
                            focusRunning = false
                            focusDeadlineMillis = 0L
                            focusIsBreak = true
                            focusSeconds = 5 * 60
                            repository.putBoolean("focus_running", false)
                            repository.remove("focus_deadline_at")
                            FocusNotificationScheduler.cancel(context)
                            repository.putInt("focus_seconds", focusSeconds)
                            repository.putBoolean("focus_is_break", true)
                        }
                    )
                    Tab.INSIGHTS -> InsightsScreen(
                        trackedTodaySeconds, weeklyTrackedSeconds, focusSessionsToday, focusCompleted,
                        tasks.count { it.done }, tasks.size, weeklyTaskCompletions, taskCompletionStreak,
                        weeklyHabitCompletions, habitStreaks,
                        trackedTaskBreakdown = trackedTaskBreakdown,
                        onExportData = {
                            val fileName = "Timera-backup-${LocalDate.now()}.json"
                            backupLauncher.launch(fileName)
                        },
                        onImportData = {
                            restoreLauncher.launch(arrayOf("application/json", "text/json", "text/plain"))
                        }
                    )
                    Tab.HISTORY -> TrackingHistoryScreen(
                        date = historyDate,
                        entries = trackingEntries.filter { entry ->
                            Instant.ofEpochMilli(entry.startMillis).atZone(ZoneId.systemDefault()).toLocalDate() == historyDate
                        }.sortedByDescending { it.startMillis },
                        onPreviousDay = { historyDate = historyDate.minusDays(1) },
                        onNextDay = { if (historyDate < today) historyDate = historyDate.plusDays(1) },
                        canGoNextDay = historyDate < today,
                        onPickDate = {
                            DatePickerDialog(
                                context,
                                { _, year, month, day -> historyDate = LocalDate.of(year, month + 1, day) },
                                historyDate.year,
                                historyDate.monthValue - 1,
                                historyDate.dayOfMonth
                            ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        },
                        onEditEntry = { entry, minutes ->
                            val newEnd = entry.startMillis + minutes * 60_000L
                            val updatedEntry = entry.copy(endMillis = newEnd)
                            val daily = adjustTrackingEntryTotals(
                                adjustTrackingEntryTotals(trackingByDay.toMap(), entry.startMillis, entry.endMillis, -1),
                                updatedEntry.startMillis, updatedEntry.endMillis, 1
                            )
                            trackingByDay.clear()
                            trackingByDay.putAll(daily)
                            persistTrackingHistory(daily)
                            if (entry.taskId > 0L) {
                                val taskTotals = adjustTrackingEntryTotals(
                                    adjustTrackingEntryTotals(taskTrackingByDay.toMap(), entry.startMillis, entry.endMillis, -1, entry.taskId),
                                    updatedEntry.startMillis, updatedEntry.endMillis, 1, entry.taskId
                                )
                                persistTaskTrackingHistory(taskTotals)
                            }
                            val index = trackingEntries.indexOfFirst { it.id == entry.id }
                            if (index >= 0) trackingEntries[index] = updatedEntry
                            repository.saveTrackingEntries(trackingEntries.toList())
                        },
                        onDeleteEntry = { entry ->
                            val daily = adjustTrackingEntryTotals(trackingByDay.toMap(), entry.startMillis, entry.endMillis, -1)
                            trackingByDay.clear()
                            trackingByDay.putAll(daily)
                            persistTrackingHistory(daily)
                            if (entry.taskId > 0L) {
                                val taskTotals = adjustTrackingEntryTotals(taskTrackingByDay.toMap(), entry.startMillis, entry.endMillis, -1, entry.taskId)
                                persistTaskTrackingHistory(taskTotals)
                            }
                            trackingEntries.removeAll { it.id == entry.id }
                            repository.saveTrackingEntries(trackingEntries.toList())
                        }
                    )
                }
            }
        }

        if (showAddTask) {
            AlertDialog(
                onDismissRequest = { showAddTask = false },
                title = { Text(if (editingTaskId == null) "Add a task" else "Edit task", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it },
                            label = { Text("What do you want to do?") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedButton(
                            onClick = { chooseTaskDateTime { newTaskDueAtMillis = it } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.EventNote, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(newTaskDueAtMillis?.let { "Due: " + java.text.SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(java.util.Date(it)) } ?: "Add due date & time")
                        }
                        OutlinedButton(
                            onClick = { chooseTaskDateTime { newTaskReminderAtMillis = it } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(newTaskReminderAtMillis?.let { "Remind: " + java.text.SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(java.util.Date(it)) } ?: "Set a reminder")
                        }
                        if (newTaskReminderAtMillis != null && newTaskReminderAtMillis!! <= System.currentTimeMillis()) {
                            Text("Choose a reminder time in the future.", color = Color(0xFFDC6B55), fontSize = 11.sp)
                        }
                        Text("REPEAT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Never", "Daily", "Weekly").forEach { repeat ->
                                FilterChip(
                                    selected = newTaskRecurrence == repeat,
                                    onClick = { newTaskRecurrence = repeat },
                                    label = { Text(repeat) }
                                )
                            }
                        }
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
                            val reminder = newTaskReminderAtMillis?.takeIf { it > System.currentTimeMillis() }
                            val existingIndex = editingTaskId?.let { id -> tasks.indexOfFirst { it.id == id } } ?: -1
                            val task = TimeraTask(
                                id = editingTaskId ?: System.currentTimeMillis(),
                                title = newTaskTitle.trim(),
                                category = newTaskCategory,
                                done = if (existingIndex >= 0) tasks[existingIndex].done else false,
                                dueAtMillis = newTaskDueAtMillis,
                                reminderAtMillis = reminder,
                                recurrence = newTaskRecurrence
                            )
                            if (existingIndex >= 0) {
                                TaskReminderScheduler.cancel(context, task.id)
                                tasks[existingIndex] = task
                            } else {
                                tasks.add(task)
                            }
                            selectedTaskId = task.id
                            saveTasks()
                            if (reminder != null && !task.done) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    pendingTaskReminder = task
                                    focusNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    TaskReminderScheduler.schedule(context, task.id, task.title, reminder)
                                }
                            }
                            editingTaskId = null
                            newTaskTitle = ""
                            newTaskCategory = "Work"
                            newTaskDueAtMillis = null
                            newTaskReminderAtMillis = null
                            newTaskRecurrence = "Never"
                            showAddTask = false
                        }
                    }) { Text(if (editingTaskId == null) "Add task" else "Save changes") }
                },
                dismissButton = { TextButton(onClick = { showAddTask = false; editingTaskId = null; newTaskDueAtMillis = null; newTaskReminderAtMillis = null; newTaskRecurrence = "Never" }) { Text("Cancel") } },
                containerColor = Color.White
            )
        }
        if (pendingRestorePreferences != null) {
            AlertDialog(
                onDismissRequest = { pendingRestorePreferences = null },
                title = { Text("Replace this app's data?", fontWeight = FontWeight.Bold) },
                text = { Text("Restoring this backup replaces the tasks, time records, focus history and habit check-ins currently stored on this device.") },
                confirmButton = {
                    TextButton(onClick = {
                        val data = pendingRestorePreferences
                        if (data != null) {
                            val editor = prefs.edit().clear()
                            val keys = data.keys()
                            while (keys.hasNext()) {
                                val key = keys.next()
                                val entry = data.optJSONObject(key) ?: continue
                                val value = entry.opt("value")
                                when (entry.optString("type")) {
                                    "string" -> if (value is String) editor.putString(key, value)
                                    "boolean" -> if (value is Boolean) editor.putBoolean(key, value)
                                    "int" -> if (value is Number) editor.putInt(key, value.toInt())
                                    "long" -> if (value is Number) editor.putLong(key, value.toLong())
                                    "float" -> if (value is Number) editor.putFloat(key, value.toFloat())
                                    "string_set" -> if (value is JSONArray) {
                                        val strings = buildSet {
                                            for (index in 0 until value.length()) {
                                                val item = value.opt(index)
                                                if (item is String) add(item)
                                            }
                                        }
                                        editor.putStringSet(key, strings)
                                    }
                                }
                            }
                            val restored = editor.commit()
                            pendingRestorePreferences = null
                            if (restored) {
                                FocusNotificationScheduler.cancel(context)
                                repository.loadTasks().filter { !it.done }.forEach { task ->
                                    task.reminderAtMillis?.takeIf { it > System.currentTimeMillis() }?.let { reminder ->
                                        TaskReminderScheduler.schedule(context, task.id, task.title, reminder)
                                    }
                                }
                                FocusNotificationScheduler.rescheduleSavedTimer(context)
                                Toast.makeText(context, "Timera backup restored", Toast.LENGTH_LONG).show()
                                (context as? Activity)?.recreate()
                            } else {
                                Toast.makeText(context, "Couldn't restore this backup.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }) { Text("Replace data") }
                },
                dismissButton = { TextButton(onClick = { pendingRestorePreferences = null }) { Text("Cancel") } },
                containerColor = Color.White
            )
        }
        if (pendingDeleteTaskId != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteTaskId = null },
                title = { Text("Delete this task?", fontWeight = FontWeight.Bold) },
                text = { Text("This task and its scheduled reminder will be removed from your planner.") },
                confirmButton = {
                    TextButton(onClick = {
                        val id = pendingDeleteTaskId
                        if (id != null) {
                            TaskReminderScheduler.cancel(context, id)
                            tasks.removeAll { it.id == id }
                            if (selectedTaskId == id) selectedTaskId = tasks.firstOrNull { !it.done }?.id ?: 0L
                            saveTasks()
                        }
                        pendingDeleteTaskId = null
                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { pendingDeleteTaskId = null }) { Text("Keep task") } },
                containerColor = Color.White
            )
        }
    }
}
