package com.denis.dryink.data.repository

import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.DayPageData
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

interface NotebookRepository {
    fun observeDayPage(date: LocalDate): Flow<DayPageData>
    fun observeMonthSummaries(yearMonth: YearMonth): Flow<Map<LocalDate, CalendarDaySummary>>
    suspend fun commitTask(date: LocalDate, rowIndex: Int, rawText: String, today: LocalDate): Boolean
    suspend fun toggleTaskCompleted(date: LocalDate, rowIndex: Int, today: LocalDate): Boolean
    suspend fun addRow(date: LocalDate, today: LocalDate): Boolean
}
