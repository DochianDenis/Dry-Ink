package com.denis.dryink.domain

import java.time.LocalDate

/**
 * Pure business rules for DryInk's paper-like notebook behavior.
 */
object NotebookRules {
    const val MIN_ROWS = 3
    const val DEFAULT_ROWS = 8
    const val MAX_ROWS = 12
    const val MAX_TASK_LENGTH = 160

    /**
     * Past days are strictly read-only archives. Today and future days are interactive.
     */
    fun isReadOnly(date: LocalDate, today: LocalDate): Boolean = date.isBefore(today)

    /**
     * Returns true when every row slot from 0 until [rowCount] has a locked (dried-ink) task.
     */
    fun areAllRowsFilled(rowCount: Int, filledRowIndices: Set<Int>): Boolean {
        val clamped = clampRowCount(rowCount)
        return (0 until clamped).all { it in filledRowIndices }
    }

    /**
     * Returns the highest empty row index in `0 until rowCount`, or null if all rows are filled.
     */
    fun findLastEmptyRowIndex(rowCount: Int, filledRowIndices: Set<Int>): Int? {
        val clamped = clampRowCount(rowCount)
        return (clamped - 1 downTo 0).firstOrNull { it !in filledRowIndices }
    }

    /**
     * Users can add a new line only on today or future days, once all existing lines are filled,
     * and up to [MAX_ROWS].
     */
    fun canAddRow(
        currentRowCount: Int,
        filledRowIndices: Set<Int>,
        date: LocalDate,
        today: LocalDate,
    ): Boolean =
        !isReadOnly(date, today) &&
            currentRowCount < MAX_ROWS &&
            areAllRowsFilled(currentRowCount, filledRowIndices)

    /**
     * Users can remove an empty line on today or future days whenever at least one line is empty
     * and the page stays at or above [MIN_ROWS]. Locked tasks below the removed empty line shift
     * up by one slot to keep their order intact.
     */
    fun canRemoveRow(
        currentRowCount: Int,
        filledRowIndices: Set<Int>,
        date: LocalDate,
        today: LocalDate,
    ): Boolean =
        !isReadOnly(date, today) &&
            currentRowCount > MIN_ROWS &&
            !areAllRowsFilled(currentRowCount, filledRowIndices)

    fun clampRowCount(rowCount: Int): Int = rowCount.coerceIn(MIN_ROWS, MAX_ROWS)

    fun isValidRowCount(rowCount: Int): Boolean = rowCount in MIN_ROWS..MAX_ROWS

    /**
     * Returns trimmed non-empty text constrained to [MAX_TASK_LENGTH], or null if blank.
     */
    fun normalizeTaskText(raw: String): String? =
        raw.trim().take(MAX_TASK_LENGTH).takeIf { it.isNotEmpty() }
}
