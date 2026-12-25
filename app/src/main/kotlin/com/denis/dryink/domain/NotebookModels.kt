package com.denis.dryink.domain

import java.time.LocalDate

data class TaskEntry(
    val date: LocalDate,
    val rowIndex: Int,
    val text: String,
    val isCompleted: Boolean,
    val createdAtMillis: Long,
)

data class DayPageData(
    val date: LocalDate,
    val rowCount: Int = NotebookRules.DEFAULT_ROWS,
    val tasksByRow: Map<Int, TaskEntry> = emptyMap(),
)

data class CalendarDaySummary(
    val date: LocalDate,
    val totalTasks: Int,
    val completedTasks: Int,
) {
    val hasTasks: Boolean get() = totalTasks > 0
    val allCompleted: Boolean get() = totalTasks > 0 && completedTasks >= totalTasks
}
