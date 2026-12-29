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

enum class AppTheme(
    val id: String,
    val displayName: String,
    val description: String,
    val isDark: Boolean = false,
) {
    CLASSIC_PAPER(
        id = "classic_paper",
        displayName = "Classic Paper",
        description = "Warm cream pages with archival ink",
        isDark = false,
    ),
    WHITE_PAPER(
        id = "white_paper",
        displayName = "White Paper",
        description = "Crisp plain white sheet with dark ink",
        isDark = false,
    ),
    OLED_DARK(
        id = "oled_dark",
        displayName = "OLED Dark",
        description = "True-black dark mode with high-contrast ink",
        isDark = true,
    ),
    ;

    companion object {
        fun fromId(id: String?): AppTheme =
            entries.firstOrNull { it.id == id } ?: CLASSIC_PAPER
    }
}

data class DayPageRecord(
    val date: LocalDate,
    val rowCount: Int,
)

data class RowCountSettingEntry(
    val effectiveFromDate: LocalDate,
    val rowCount: Int,
)

data class NotebookBackup(
    val tasks: List<TaskEntry>,
    val dayPages: List<DayPageRecord>,
    val rowCountHistory: List<RowCountSettingEntry>,
) {
    val taskCount: Int get() = tasks.size
    val dayCount: Int get() = tasks.map { it.date }.toSet().size
}
