package com.denis.dryink.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.denis.dryink.domain.NotebookRules
import kotlinx.coroutines.flow.Flow

data class CalendarDaySummaryTuple(
    val dateEpochDay: Long,
    val totalTasks: Int,
    val completedTasks: Int,
)

/**
 * Intentionally exposes NO individual task text update and NO single-task delete queries
 * so locked rows stay immutable. Bulk reset/restore transactions are reserved strictly for
 * Settings backup restore and Delete All History.
 */
@Dao
interface NotebookDao {

    @Query("SELECT * FROM day_pages WHERE dateEpochDay = :dateEpochDay")
    fun observeDayPage(dateEpochDay: Long): Flow<DayPageEntity?>

    @Query("SELECT * FROM day_pages WHERE dateEpochDay = :dateEpochDay")
    suspend fun getDayPage(dateEpochDay: Long): DayPageEntity?

    @Upsert
    suspend fun upsertDayPage(dayPage: DayPageEntity)

    @Query("SELECT * FROM task_rows WHERE dateEpochDay = :dateEpochDay ORDER BY rowIndex ASC")
    fun observeTasksForDay(dateEpochDay: Long): Flow<List<TaskRowEntity>>

    @Query("SELECT * FROM task_rows WHERE dateEpochDay = :dateEpochDay ORDER BY rowIndex ASC")
    suspend fun getTasksForDay(dateEpochDay: Long): List<TaskRowEntity>

    @Query("SELECT * FROM task_rows WHERE dateEpochDay = :dateEpochDay AND rowIndex = :rowIndex LIMIT 1")
    suspend fun getTask(dateEpochDay: Long, rowIndex: Int): TaskRowEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskIfEmpty(task: TaskRowEntity): Long

    @Query(
        """
        UPDATE task_rows
        SET isCompleted = :isCompleted
        WHERE dateEpochDay = :dateEpochDay AND rowIndex = :rowIndex
        """,
    )
    suspend fun updateTaskCompleted(dateEpochDay: Long, rowIndex: Int, isCompleted: Boolean)

    @Query("UPDATE task_rows SET rowIndex = :newRowIndex WHERE id = :id")
    suspend fun updateTaskRowIndex(id: Long, newRowIndex: Int)

    @Query(
        """
        SELECT
            dateEpochDay,
            COUNT(*) AS totalTasks,
            SUM(CASE WHEN isCompleted = 1 THEN 1 ELSE 0 END) AS completedTasks
        FROM task_rows
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY dateEpochDay
        """,
    )
    fun observeMonthSummaries(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CalendarDaySummaryTuple>>

    @Query(
        """
        SELECT rowCount FROM row_count_history
        WHERE effectiveFromEpochDay <= :dateEpochDay
        ORDER BY effectiveFromEpochDay DESC
        LIMIT 1
        """,
    )
    fun observeEffectiveDefaultRowCount(dateEpochDay: Long): Flow<Int?>

    @Query(
        """
        SELECT rowCount FROM row_count_history
        WHERE effectiveFromEpochDay <= :dateEpochDay
        ORDER BY effectiveFromEpochDay DESC
        LIMIT 1
        """,
    )
    suspend fun getEffectiveDefaultRowCount(dateEpochDay: Long): Int?

    @Query("SELECT rowCount FROM row_count_history ORDER BY effectiveFromEpochDay DESC LIMIT 1")
    fun observeLatestDefaultRowCount(): Flow<Int?>

    @Query("SELECT rowCount FROM row_count_history ORDER BY effectiveFromEpochDay DESC LIMIT 1")
    suspend fun getLatestDefaultRowCount(): Int?

    @Upsert
    suspend fun upsertRowCountHistory(entry: RowCountHistoryEntity)

    @Query("DELETE FROM row_count_history WHERE effectiveFromEpochDay >= :fromEpochDay")
    suspend fun deleteRowCountHistoryFrom(fromEpochDay: Long)

    @Query("DELETE FROM day_pages WHERE dateEpochDay >= :fromEpochDay")
    suspend fun deleteDayPagesFrom(fromEpochDay: Long)

    @Query("SELECT * FROM task_rows ORDER BY dateEpochDay ASC, rowIndex ASC")
    suspend fun getAllTasks(): List<TaskRowEntity>

    @Query("SELECT * FROM day_pages ORDER BY dateEpochDay ASC")
    suspend fun getAllDayPages(): List<DayPageEntity>

    @Query("SELECT * FROM row_count_history ORDER BY effectiveFromEpochDay ASC")
    suspend fun getAllRowCountHistory(): List<RowCountHistoryEntity>

    @Query("DELETE FROM task_rows")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM day_pages")
    suspend fun deleteAllDayPages()

    @Query("DELETE FROM row_count_history")
    suspend fun deleteAllRowCountHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskRowEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDayPages(pages: List<DayPageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRowCountHistory(entries: List<RowCountHistoryEntity>)

    @Transaction
    suspend fun removeEmptyRowAndCompact(
        dateEpochDay: Long,
        removedRowIndex: Int,
        newRowCount: Int,
    ) {
        val tasksToShift = getTasksForDay(dateEpochDay)
            .filter { it.rowIndex > removedRowIndex }
            .sortedBy { it.rowIndex }
        for (task in tasksToShift) {
            updateTaskRowIndex(id = task.id, newRowIndex = task.rowIndex - 1)
        }
        upsertDayPage(
            DayPageEntity(
                dateEpochDay = dateEpochDay,
                rowCount = newRowCount,
            ),
        )
    }

    @Transaction
    suspend fun applyDefaultRowCount(newRowCount: Int, todayEpochDay: Long) {
        deleteRowCountHistoryFrom(todayEpochDay)
        upsertRowCountHistory(
            RowCountHistoryEntity(
                effectiveFromEpochDay = todayEpochDay,
                rowCount = newRowCount,
            ),
        )
        deleteDayPagesFrom(todayEpochDay)
    }

    @Transaction
    suspend fun replaceAllData(
        tasks: List<TaskRowEntity>,
        dayPages: List<DayPageEntity>,
        history: List<RowCountHistoryEntity>,
    ) {
        deleteAllTasks()
        deleteAllDayPages()
        deleteAllRowCountHistory()
        if (dayPages.isNotEmpty()) insertDayPages(dayPages)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        if (history.isNotEmpty()) insertRowCountHistory(history)
    }

    @Transaction
    suspend fun clearAllHistory(
        preservedDefaultRowCount: Int,
        todayEpochDay: Long,
    ) {
        deleteAllTasks()
        deleteAllDayPages()
        deleteAllRowCountHistory()
        if (preservedDefaultRowCount != NotebookRules.DEFAULT_ROWS) {
            upsertRowCountHistory(
                RowCountHistoryEntity(
                    effectiveFromEpochDay = todayEpochDay,
                    rowCount = preservedDefaultRowCount,
                ),
            )
        }
    }
}
