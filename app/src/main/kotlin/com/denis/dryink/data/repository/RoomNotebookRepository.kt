package com.denis.dryink.data.repository

import com.denis.dryink.data.local.DayPageEntity
import com.denis.dryink.data.local.NotebookDao
import com.denis.dryink.data.local.RowCountHistoryEntity
import com.denis.dryink.data.local.TaskRowEntity
import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.DayPageData
import com.denis.dryink.domain.DayPageRecord
import com.denis.dryink.domain.NotebookBackup
import com.denis.dryink.domain.NotebookRules
import com.denis.dryink.domain.RowCountSettingEntry
import com.denis.dryink.domain.TaskEntry
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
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
            dao.observeEffectiveDefaultRowCount(epochDay),
        ) { dayPage, taskEntities, effectiveDefault ->
            val maxExistingRow = (taskEntities.maxOfOrNull { it.rowIndex } ?: -1) + 1
            val baseRowCount = dayPage?.rowCount ?: effectiveDefault ?: NotebookRules.DEFAULT_ROWS
            val effectiveRowCount = NotebookRules.clampRowCount(maxOf(baseRowCount, maxExistingRow))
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

    override fun observeDaySummaries(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<Map<LocalDate, CalendarDaySummary>> {
        if (startDate.isAfter(endDate)) return flowOf(emptyMap())
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()
        return dao.observeDaySummaries(startEpoch, endEpoch).map { tuples ->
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

    override fun observeMonthSummaries(yearMonth: YearMonth): Flow<Map<LocalDate, CalendarDaySummary>> =
        observeDaySummaries(
            startDate = yearMonth.atDay(1),
            endDate = yearMonth.atEndOfMonth(),
        )

    override fun observeDefaultRowCount(): Flow<Int> =
        dao.observeLatestDefaultRowCount().map { stored ->
            NotebookRules.clampRowCount(stored ?: NotebookRules.DEFAULT_ROWS)
        }

    override suspend fun setDefaultRowCount(rowCount: Int, today: LocalDate): Boolean {
        if (!NotebookRules.isValidRowCount(rowCount)) return false
        dao.applyDefaultRowCount(
            newRowCount = rowCount,
            todayEpochDay = today.toEpochDay(),
        )
        return true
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
        val tasks = dao.getTasksForDay(epochDay)
        val currentRowCount = resolveEffectiveRowCount(epochDay, tasks)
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
        val tasks = dao.getTasksForDay(epochDay)
        val filledRowIndices = tasks.map { it.rowIndex }.toSet()
        val currentCount = resolveEffectiveRowCount(epochDay, tasks)
        if (!NotebookRules.canAddRow(currentCount, filledRowIndices, date, today)) return false

        dao.upsertDayPage(
            DayPageEntity(
                dateEpochDay = epochDay,
                rowCount = currentCount + 1,
            ),
        )
        return true
    }

    override suspend fun removeRow(date: LocalDate, today: LocalDate): Int? {
        if (NotebookRules.isReadOnly(date, today)) return null
        val epochDay = date.toEpochDay()
        val tasks = dao.getTasksForDay(epochDay)
        val filledRowIndices = tasks.map { it.rowIndex }.toSet()
        val currentCount = resolveEffectiveRowCount(epochDay, tasks)
        if (!NotebookRules.canRemoveRow(currentCount, filledRowIndices, date, today)) return null

        val removedRowIndex = NotebookRules.findLastEmptyRowIndex(currentCount, filledRowIndices)
            ?: return null
        val newCount = currentCount - 1
        dao.removeEmptyRowAndCompact(
            dateEpochDay = epochDay,
            removedRowIndex = removedRowIndex,
            newRowCount = newCount,
        )
        return removedRowIndex
    }

    override suspend fun exportBackup(): NotebookBackup {
        val tasks = dao.getAllTasks().map { entity ->
            TaskEntry(
                date = LocalDate.ofEpochDay(entity.dateEpochDay),
                rowIndex = entity.rowIndex,
                text = entity.text,
                isCompleted = entity.isCompleted,
                createdAtMillis = entity.createdAtMillis,
            )
        }
        val dayPages = dao.getAllDayPages().map { entity ->
            DayPageRecord(
                date = LocalDate.ofEpochDay(entity.dateEpochDay),
                rowCount = NotebookRules.clampRowCount(entity.rowCount),
            )
        }
        val history = dao.getAllRowCountHistory().map { entity ->
            RowCountSettingEntry(
                effectiveFromDate = LocalDate.ofEpochDay(entity.effectiveFromEpochDay),
                rowCount = NotebookRules.clampRowCount(entity.rowCount),
            )
        }
        return NotebookBackup(
            tasks = tasks,
            dayPages = dayPages,
            rowCountHistory = history,
        )
    }

    override suspend fun restoreBackup(backup: NotebookBackup) {
        val taskEntities = backup.tasks.map { task ->
            TaskRowEntity(
                dateEpochDay = task.date.toEpochDay(),
                rowIndex = task.rowIndex,
                text = task.text,
                isCompleted = task.isCompleted,
                createdAtMillis = task.createdAtMillis,
            )
        }
        val dayPageEntities = backup.dayPages.map { page ->
            DayPageEntity(
                dateEpochDay = page.date.toEpochDay(),
                rowCount = NotebookRules.clampRowCount(page.rowCount),
            )
        }
        val historyEntities = backup.rowCountHistory.map { entry ->
            RowCountHistoryEntity(
                effectiveFromEpochDay = entry.effectiveFromDate.toEpochDay(),
                rowCount = NotebookRules.clampRowCount(entry.rowCount),
            )
        }
        dao.replaceAllData(
            tasks = taskEntities,
            dayPages = dayPageEntities,
            history = historyEntities,
        )
    }

    override suspend fun clearAllHistory(today: LocalDate) {
        val preservedDefault = NotebookRules.clampRowCount(
            dao.getLatestDefaultRowCount() ?: NotebookRules.DEFAULT_ROWS,
        )
        dao.clearAllHistory(
            preservedDefaultRowCount = preservedDefault,
            todayEpochDay = today.toEpochDay(),
        )
    }

    private suspend fun resolveEffectiveRowCount(
        epochDay: Long,
        tasks: List<TaskRowEntity>,
    ): Int {
        val baseCount = dao.getDayPage(epochDay)?.rowCount
            ?: dao.getEffectiveDefaultRowCount(epochDay)
            ?: NotebookRules.DEFAULT_ROWS
        val maxExistingRow = (tasks.maxOfOrNull { it.rowIndex } ?: -1) + 1
        return NotebookRules.clampRowCount(maxOf(baseCount, maxExistingRow))
    }
}
