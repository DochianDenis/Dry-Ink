package com.denis.dryink.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class CalendarDaySummaryTuple(
    val dateEpochDay: Long,
    val totalTasks: Int,
    val completedTasks: Int,
)

/**
 * Intentionally exposes NO text update and NO delete queries so locked rows stay immutable.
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
}
