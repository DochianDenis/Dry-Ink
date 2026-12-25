package com.denis.dryink.data.repository

import com.denis.dryink.data.local.DayPageEntity
import com.denis.dryink.data.local.NotebookDao
import com.denis.dryink.data.local.TaskRowEntity
import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.DayPageData
import com.denis.dryink.domain.NotebookRules
import com.denis.dryink.domain.TaskEntry
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomNotebookRepository(
    private val dao: NotebookDao,
    private val clockMillis: () -> Long = System::currentTimeMillis,
) : NotebookRepository {

    override fun observeDayPage(date: LocalDate): Flow<DayPageData> {
        val epochDay = date.toEpochDay()
        return combine(
            dao.observeDayPage(epochDay),
            dao.observeTasksForDay(epochDay),
        ) { dayPage, taskEntities ->
            val maxExistingRow = (taskEntities.maxOfOrNull { it.rowIndex } ?: -1) + 1
            val storedRowCount = dayPage?.rowCount ?: NotebookRules.DEFAULT_ROWS
            val effectiveRowCount = NotebookRules.clampRowCount(maxOf(storedRowCount, maxExistingRow))
            val tasksByRow = taskEntities.associate { entity ->
                entity.rowIndex to TaskEntry(
                    date = date,
                    rowIndex = entity.rowIndex,
                    text = entity.text,
                    isCompleted = entity.isCompleted,
                    createdAtMillis = entity.createdAtMillis,
                )
            }
            DayPageData(
                date = date,
                rowCount = effectiveRowCount,
                tasksByRow = tasksByRow,
            )
        }
    }

    override fun observeMonthSummaries(yearMonth: YearMonth): Flow<Map<LocalDate, CalendarDaySummary>> {
        val startEpoch = yearMonth.atDay(1).toEpochDay()
        val endEpoch = yearMonth.atEndOfMonth().toEpochDay()
        return dao.observeMonthSummaries(startEpoch, endEpoch).map { tuples ->
            tuples.associate { tuple ->
                val date = LocalDate.ofEpochDay(tuple.dateEpochDay)
                date to CalendarDaySummary(
                    date = date,
                    totalTasks = tuple.totalTasks,
                    completedTasks = tuple.completedTasks,
                )
            }
        }
    }

    override suspend fun commitTask(
        date: LocalDate,
        rowIndex: Int,
        rawText: String,
        today: LocalDate,
    ): Boolean {
        if (NotebookRules.isReadOnly(date, today)) return false
        val normalized = NotebookRules.normalizeTaskText(rawText) ?: return false

        val epochDay = date.toEpochDay()
        val currentRowCount = NotebookRules.clampRowCount(
            dao.getDayPage(epochDay)?.rowCount ?: NotebookRules.DEFAULT_ROWS,
        )
        if (rowIndex !in 0 until currentRowCount) return false

        val insertedId = dao.insertTaskIfEmpty(
            TaskRowEntity(
                dateEpochDay = epochDay,
                rowIndex = rowIndex,
                text = normalized,
                isCompleted = false,
                createdAtMillis = clockMillis(),
            ),
        )
        return insertedId != -1L
    }

    override suspend fun toggleTaskCompleted(
        date: LocalDate,
        rowIndex: Int,
        today: LocalDate,
    ): Boolean {
        if (NotebookRules.isReadOnly(date, today)) return false
        val epochDay = date.toEpochDay()
        val existing = dao.getTask(epochDay, rowIndex) ?: return false
        dao.updateTaskCompleted(
            dateEpochDay = epochDay,
            rowIndex = rowIndex,
            isCompleted = !existing.isCompleted,
        )
        return true
    }

    override suspend fun addRow(date: LocalDate, today: LocalDate): Boolean {
        if (NotebookRules.isReadOnly(date, today)) return false
        val epochDay = date.toEpochDay()
        val currentCount = NotebookRules.clampRowCount(
            dao.getDayPage(epochDay)?.rowCount ?: NotebookRules.DEFAULT_ROWS,
        )
        if (!NotebookRules.canAddRow(currentCount, date, today)) return false

        dao.upsertDayPage(
            DayPageEntity(
                dateEpochDay = epochDay,
                rowCount = currentCount + 1,
            ),
        )
        return true
    }
}
