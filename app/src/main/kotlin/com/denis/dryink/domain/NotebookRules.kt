package com.denis.dryink.domain

import java.time.LocalDate

/**
 * Pure business rules for DryInk's paper-like notebook behavior.
 */
object NotebookRules {
    const val DEFAULT_ROWS = 8
    const val MAX_ROWS = 10
    const val MAX_TASK_LENGTH = 160

    /**
     * Past days are strictly read-only archives. Today and future days are interactive.
     */
    fun isReadOnly(date: LocalDate, today: LocalDate): Boolean = date.isBefore(today)

    /**
     * Users can expand a page from 8 rows up to 10 rows only on today or future days.
     */
    fun canAddRow(currentRowCount: Int, date: LocalDate, today: LocalDate): Boolean =
        !isReadOnly(date, today) && currentRowCount < MAX_ROWS

    fun clampRowCount(rowCount: Int): Int = rowCount.coerceIn(DEFAULT_ROWS, MAX_ROWS)

    /**
     * Returns trimmed non-empty text constrained to [MAX_TASK_LENGTH], or null if blank.
     */
    fun normalizeTaskText(raw: String): String? =
        raw.trim().take(MAX_TASK_LENGTH).takeIf { it.isNotEmpty() }
}
