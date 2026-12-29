package com.denis.dryink.data.repository

import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.DayPageData
import com.denis.dryink.domain.NotebookBackup
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

interface NotebookRepository {
    fun observeDayPage(date: LocalDate): Flow<DayPageData>
    fun observeDaySummaries(startDate: LocalDate, endDate: LocalDate): Flow<Map<LocalDate, CalendarDaySummary>>
    fun observeMonthSummaries(yearMonth: YearMonth): Flow<Map<LocalDate, CalendarDaySummary>>
    fun observeDefaultRowCount(): Flow<Int>
    suspend fun setDefaultRowCount(rowCount: Int, today: LocalDate): Boolean
    suspend fun commitTask(date: LocalDate, rowIndex: Int, rawText: String, today: LocalDate): Boolean
    suspend fun toggleTaskCompleted(date: LocalDate, rowIndex: Int, today: LocalDate): Boolean
    suspend fun addRow(date: LocalDate, today: LocalDate): Boolean
    /**
     * Removes the highest-index empty row on [date], shifting any locked tasks below it up by one
     * slot, and returns the removed row index (or null if no row could be removed).
     */
    suspend fun removeRow(date: LocalDate, today: LocalDate): Int?
    suspend fun exportBackup(): NotebookBackup
    suspend fun restoreBackup(backup: NotebookBackup)
    suspend fun clearAllHistory(today: LocalDate)
}
