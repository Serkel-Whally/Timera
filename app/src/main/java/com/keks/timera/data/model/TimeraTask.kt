package com.keks.timera.data.model

data class TimeraTask(
    val id: Long,
    val title: String,
    val category: String,
    val done: Boolean = false,
    val dueAtMillis: Long? = null,
    val reminderAtMillis: Long? = null,
    val recurrence: String = "Never"
)

enum class Tab(val label: String) {
    HOME("Today"), PLANNER("Planner"), FOCUS("Focus"), INSIGHTS("Insights")
}
