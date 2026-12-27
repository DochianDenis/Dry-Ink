package com.denis.dryink.ui.notebook

import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.NotebookRules
import java.time.LocalDate
import java.time.YearMonth

sealed interface NotebookRowUi {
    val rowIndex: Int

    data class Locked(
        override val rowIndex: Int,
        val text: String,
        val isCompleted: Boolean,
    ) : NotebookRowUi

    data class Empty(
        override val rowIndex: Int,
        val draftText: String = "",
        val isEditing: Boolean = false,
    ) : NotebookRowUi
}

data class NotebookUiState(
    val selectedDate: LocalDate,
    val today: LocalDate,
    val isReadOnly: Boolean,
    val rowCount: Int = NotebookRules.DEFAULT_ROWS,
    val minRows: Int = NotebookRules.MIN_ROWS,
    val maxRows: Int = NotebookRules.MAX_ROWS,
    val rows: List<NotebookRowUi> = emptyList(),
    val allRowsFilled: Boolean = false,
    val canAddRow: Boolean = false,
    val canRemoveRow: Boolean = true,
    val completedCount: Int = 0,
    val totalWrittenCount: Int = 0,
    val isCalendarOpen: Boolean = false,
    val calendarMonth: YearMonth = YearMonth.from(selectedDate),
    val monthSummaries: Map<LocalDate, CalendarDaySummary> = emptyMap(),
)
