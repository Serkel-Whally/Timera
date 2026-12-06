package com.keks.timera.data.repository

import android.content.SharedPreferences
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.data.model.TrackingEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small persistence boundary for Timera's offline-first MVP.
 * UI code works with typed values and does not own JSON serialization.
 */
class TimeraPreferencesRepository(private val preferences: SharedPreferences) {
    fun loadTasks(): List<TimeraTask> {
        val raw = preferences.getString(KEY_TASKS, null)
        val loaded = runCatching {
            val array = JSONArray(raw ?: return@runCatching emptyList<TimeraTask>())
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        TimeraTask(
                            item.getLong("id"),
                            item.getString("title"),
                            item.optString("category", "Personal"),
                            item.optBoolean("done"),
                            item.takeIf { it.has("dueAtMillis") && !it.isNull("dueAtMillis") }?.optLong("dueAtMillis"),
                            item.takeIf { it.has("reminderAtMillis") && !it.isNull("reminderAtMillis") }?.optLong("reminderAtMillis"),
                            item.optString("recurrence", "Never").takeIf { it in setOf("Never", "Daily", "Weekly") } ?: "Never",
                            item.takeIf { it.has("completedAtMillis") && !it.isNull("completedAtMillis") }?.optLong("completedAtMillis")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        return if (raw == null) {
            listOf(
                TimeraTask(1, "Plan the day", "Personal", true),
                TimeraTask(2, "Deep work session", "Work"),
                TimeraTask(3, "Read 20 pages", "Learning")
            )
        } else loaded
    }

    fun saveTasks(tasks: List<TimeraTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("category", task.category)
                    .put("done", task.done)
                    .put("dueAtMillis", task.dueAtMillis)
                    .put("reminderAtMillis", task.reminderAtMillis)
                    .put("recurrence", task.recurrence)
                    .put("completedAtMillis", task.completedAtMillis)
            )
        }
        preferences.edit().putString(KEY_TASKS, array.toString()).apply()
    }

    fun loadTrackingEntries(): List<TrackingEntry> = runCatching {
        val raw = preferences.getString(KEY_TRACKING_ENTRIES, null) ?: return@runCatching emptyList()
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    TrackingEntry(
                        id = item.getLong("id"),
                        taskId = item.optLong("taskId", 0L),
                        taskTitle = item.optString("taskTitle", "Unassigned task"),
                        startMillis = item.getLong("startMillis"),
                        endMillis = item.getLong("endMillis")
                    )
                )
            }
        }.filter { it.id > 0L && it.startMillis > 0L && it.endMillis > it.startMillis }
    }.getOrDefault(emptyList())

    fun saveTrackingEntries(entries: List<TrackingEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("taskId", entry.taskId)
                    .put("taskTitle", entry.taskTitle)
                    .put("startMillis", entry.startMillis)
                    .put("endMillis", entry.endMillis)
            )
        }
        preferences.edit().putString(KEY_TRACKING_ENTRIES, array.toString()).apply()
    }

    fun loadLongHistory(key: String): Map<String, Long> =
        loadJsonObject(key) { json, name -> json.optLong(name, 0L).coerceAtLeast(0L) }

    fun saveLongHistory(key: String, history: Map<String, Long>) {
        val json = JSONObject()
        history.forEach { (date, value) -> json.put(date, value.coerceAtLeast(0L)) }
        preferences.edit().putString(key, json.toString()).apply()
    }

    fun loadIntHistory(key: String): Map<String, Int> =
        loadJsonObject(key) { json, name -> json.optInt(name, 0).coerceAtLeast(0) }

    fun saveIntHistory(key: String, history: Map<String, Int>) {
        val json = JSONObject()
        history.forEach { (date, value) -> json.put(date, value.coerceAtLeast(0)) }
        preferences.edit().putString(key, json.toString()).apply()
    }

    fun loadStringSet(key: String): Set<String> =
        preferences.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    fun saveStringSet(key: String, values: Set<String>) {
        preferences.edit().putStringSet(key, values.toSet()).apply()
    }

    fun getLong(key: String, default: Long = 0L): Long = preferences.getLong(key, default)
    fun putLong(key: String, value: Long) { preferences.edit().putLong(key, value).apply() }
    fun getInt(key: String, default: Int = 0): Int = preferences.getInt(key, default)
    fun putInt(key: String, value: Int) { preferences.edit().putInt(key, value).apply() }
    fun getBoolean(key: String, default: Boolean = false): Boolean = preferences.getBoolean(key, default)
    fun putBoolean(key: String, value: Boolean) { preferences.edit().putBoolean(key, value).apply() }
    fun remove(key: String) { preferences.edit().remove(key).apply() }

    private inline fun <T> loadJsonObject(
        key: String,
        read: (JSONObject, String) -> T
    ): Map<String, T> = runCatching {
        val raw = preferences.getString(key, null) ?: return@runCatching emptyMap()
        val json = JSONObject(raw)
        buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                put(name, read(json, name))
            }
        }
    }.getOrDefault(emptyMap())

    private companion object {
        const val KEY_TASKS = "tasks"
        const val KEY_TRACKING_ENTRIES = "tracking_entries"
    }
}
