package com.keks.timera

data class TimeraTask(
    val id: Long,
    val title: String,
    val category: String,
    val done: Boolean = false
)

enum class Tab(val label: String) {
    HOME("Today"), PLANNER("Planner"), FOCUS("Focus"), INSIGHTS("Insights")
}
