package com.denis.dryink.data.repository

import com.denis.dryink.data.local.CalendarDaySummaryTuple
import com.denis.dryink.data.local.DayPageEntity
import com.denis.dryink.data.local.NotebookDao
import com.denis.dryink.data.local.RowCountHistoryEntity
import com.denis.dryink.data.local.TaskRowEntity
import com.denis.dryink.domain.NotebookRules
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomNotebookRepositoryTest {

    private val dec25 = LocalDate.of(2026, 12, 25)
    private val dec26 = LocalDate.of(2026, 12, 26)
    private val dec27 = LocalDate.of(2026, 12, 27)
    private val dec28 = LocalDate.of(2026, 12, 28)
    private val dec29 = LocalDate.of(2026, 12, 29)

    @Test
    fun setDefaultRowCount_affectsOnlyTodayAndFuture_neverPast() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 1000L })

        // Past day dec26 has 2 tasks written while default was 8 (no explicit day_pages entry)
        assertTrue(repo.commitTask(dec26, 0, "Yesterday 1", today = dec26))
        assertTrue(repo.commitTask(dec26, 1, "Yesterday 2", today = dec26))

        // On dec27, change default row count from 8 to 5
        assertTrue(repo.setDefaultRowCount(5, today = dec27))

        // Past days (both empty dec25 and used dec26) stay at 8
        assertEquals(8, repo.observeDayPage(dec25).first().rowCount)
        assertEquals(8, repo.observeDayPage(dec26).first().rowCount)

        // Today (dec27) and future (dec28) switch to 5
        assertEquals(5, repo.observeDayPage(dec27).first().rowCount)
        assertEquals(5, repo.observeDayPage(dec28).first().rowCount)
        assertEquals(5, repo.observeDefaultRowCount().first())

        // On dec28, change default again to 11
        assertTrue(repo.setDefaultRowCount(11, today = dec28))

        // Historical timeline preserved cleanly
        assertEquals(8, repo.observeDayPage(dec26).first().rowCount)
        assertEquals(5, repo.observeDayPage(dec27).first().rowCount)
        assertEquals(11, repo.observeDayPage(dec28).first().rowCount)
        assertEquals(11, repo.observeDayPage(dec29).first().rowCount)
    }

    @Test
    fun setDefaultRowCount_lowerThanExistingTodayTasks_preservesAllLockedTasks() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 1000L })

        // Write 6 tasks on today (dec27)
        for (i in 0 until 6) {
            assertTrue(repo.commitTask(dec27, i, "Task ${i + 1}", today = dec27))
        }

        // Lower setting to 4
        assertTrue(repo.setDefaultRowCount(4, today = dec27))

        // Today must still show all 6 locked tasks, while tomorrow has 4 rows
        val todayPage = repo.observeDayPage(dec27).first()
        assertEquals(6, todayPage.rowCount)
        assertEquals(6, todayPage.tasksByRow.size)
        assertEquals(4, repo.observeDayPage(dec28).first().rowCount)
    }

    @Test
    fun setDefaultRowCount_rejectsOutOfRangeValues() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao)

        assertFalse(repo.setDefaultRowCount(2, today = dec27))
        assertFalse(repo.setDefaultRowCount(13, today = dec27))
        assertEquals(NotebookRules.DEFAULT_ROWS, repo.observeDefaultRowCount().first())
    }

    @Test
    fun removeRowAndAddRow_followFilledAndBoundaryRulesAndAffectOnlyTargetDay() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 1000L })

        // Cannot add while unfilled
        assertFalse(repo.addRow(dec27, today = dec27))

        // Remove lines from 8 down to 3 on today (returns removed row index: 7, 6, 5, 4, 3)
        for (expectedRemovedIdx in 7 downTo 3) {
            assertEquals(expectedRemovedIdx, repo.removeRow(dec27, today = dec27))
        }
        assertEquals(3, repo.observeDayPage(dec27).first().rowCount)
        // Cannot remove below 3
        assertNull(repo.removeRow(dec27, today = dec27))

        // Tomorrow is still untouched at 8
        assertEquals(8, repo.observeDayPage(dec28).first().rowCount)

        // Fill all 3 lines on today
        for (i in 0 until 3) {
            assertTrue(repo.commitTask(dec27, i, "Task ${i + 1}", today = dec27))
        }
        // Now cannot remove, CAN add
        assertNull(repo.removeRow(dec27, today = dec27))
        assertTrue(repo.addRow(dec27, today = dec27))
        assertEquals(4, repo.observeDayPage(dec27).first().rowCount)

        // New 4th line (index 3) is empty -> cannot add again yet, CAN remove back to 3
        assertFalse(repo.addRow(dec27, today = dec27))
        assertEquals(3, repo.removeRow(dec27, today = dec27))
        assertEquals(3, repo.observeDayPage(dec27).first().rowCount)

        // Fill & expand all the way to 12
        for (row in 3 until 12) {
            assertTrue(repo.addRow(dec27, today = dec27))
            assertTrue(repo.commitTask(dec27, row, "Task ${row + 1}", today = dec27))
        }
        assertEquals(12, repo.observeDayPage(dec27).first().rowCount)
        assertFalse(repo.addRow(dec27, today = dec27))
    }

    @Test
    fun removeRow_compactsEmptyLinesWhenTrailingRowIsLockedPreservingOrderAndCompletion() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 1000L })

        // Fill lines 1, 3, and 8 (indices 0, 2, 7) on an 8-row page
        assertTrue(repo.commitTask(dec27, 0, "First task", today = dec27))
        assertTrue(repo.commitTask(dec27, 2, "Second task", today = dec27))
        assertTrue(repo.toggleTaskCompleted(dec27, 2, today = dec27))
        assertTrue(repo.commitTask(dec27, 7, "Third task", today = dec27))

        // Removing 5 empty lines compacts [0, 2, 7] -> [0, 1, 2] without losing any task
        assertEquals(6, repo.removeRow(dec27, today = dec27))
        assertEquals(5, repo.removeRow(dec27, today = dec27))
        assertEquals(4, repo.removeRow(dec27, today = dec27))
        assertEquals(3, repo.removeRow(dec27, today = dec27))
        assertEquals(1, repo.removeRow(dec27, today = dec27))

        val page = repo.observeDayPage(dec27).first()
        assertEquals(3, page.rowCount)
        assertEquals("First task", page.tasksByRow[0]?.text)
        assertFalse(page.tasksByRow[0]!!.isCompleted)
        assertEquals("Second task", page.tasksByRow[1]?.text)
        assertTrue(page.tasksByRow[1]!!.isCompleted)
        assertEquals("Third task", page.tasksByRow[2]?.text)
        assertFalse(page.tasksByRow[2]!!.isCompleted)

        // All 3 lines are now filled -> cannot remove further, CAN add line 4
        assertNull(repo.removeRow(dec27, today = dec27))
        assertTrue(repo.addRow(dec27, today = dec27))
        assertEquals(4, repo.observeDayPage(dec27).first().rowCount)
    }

    @Test
    fun backupExportRestoreAndClearAllHistory_workAtomically() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 5000L })

        assertTrue(repo.commitTask(dec26, 0, "Past task", today = dec26))
        assertTrue(repo.toggleTaskCompleted(dec26, 0, today = dec26))
        assertTrue(repo.setDefaultRowCount(6, today = dec27))
        assertTrue(repo.commitTask(dec27, 0, "Today task", today = dec27))
        assertEquals(5, repo.removeRow(dec27, today = dec27))
        assertEquals(5, repo.observeDayPage(dec27).first().rowCount)

        val backup = repo.exportBackup()
        assertEquals(2, backup.tasks.size)
        assertEquals(1, backup.dayPages.size)
        assertEquals(1, backup.rowCountHistory.size)

        // Clear all history -> tasks & day pages gone, default row count (6) preserved for today+future
        repo.clearAllHistory(today = dec27)
        assertTrue(repo.observeDayPage(dec26).first().tasksByRow.isEmpty())
        assertTrue(repo.observeDayPage(dec27).first().tasksByRow.isEmpty())
        assertEquals(6, repo.observeDefaultRowCount().first())
        assertEquals(6, repo.observeDayPage(dec27).first().rowCount)
        assertEquals(8, repo.observeDayPage(dec26).first().rowCount)

        // Restore backup -> everything returns identically
        repo.restoreBackup(backup)
        val restoredPast = repo.observeDayPage(dec26).first()
        val restoredToday = repo.observeDayPage(dec27).first()
        assertEquals("Past task", restoredPast.tasksByRow[0]?.text)
        assertTrue(restoredPast.tasksByRow[0]?.isCompleted == true)
        assertEquals(8, restoredPast.rowCount)
        assertEquals("Today task", restoredToday.tasksByRow[0]?.text)
        assertEquals(5, restoredToday.rowCount)
        assertEquals(6, repo.observeDefaultRowCount().first())
    }

    @Test
    fun observeDaySummaries_returnsInclusiveRangeOnlyAndExcludesEmptyPages() = runTest {
        val dao = InMemoryNotebookDao()
        val repo = RoomNotebookRepository(dao, clockMillis = { 1000L })

        // Task before range (dec25)
        assertTrue(repo.commitTask(dec25, 0, "Before range", today = dec25))
        // Tasks inside range (dec26..dec28)
        assertTrue(repo.commitTask(dec26, 0, "In range 1", today = dec26))
        assertTrue(repo.toggleTaskCompleted(dec26, 0, today = dec26))
        assertTrue(repo.commitTask(dec26, 1, "In range 2", today = dec26))
        // Empty customized page on dec27 (must not appear in task summaries)
        assertEquals(7, repo.removeRow(dec27, today = dec27))
        // Task at upper bound (dec28)
        assertTrue(repo.commitTask(dec28, 0, "At end bound", today = dec28))
        // Task after range (dec29)
        assertTrue(repo.commitTask(dec29, 0, "After range", today = dec29))

        val summaries = repo.observeDaySummaries(dec26, dec28).first()
        assertEquals(setOf(dec26, dec28), summaries.keys)
        assertEquals(2, summaries.getValue(dec26).totalTasks)
        assertEquals(1, summaries.getValue(dec26).completedTasks)
        assertEquals(1, summaries.getValue(dec28).totalTasks)
        assertEquals(0, summaries.getValue(dec28).completedTasks)

        // Inverted range returns empty cleanly
        assertTrue(repo.observeDaySummaries(dec29, dec26).first().isEmpty())
    }
}

/**
 * Faithful in-memory implementation of [NotebookDao] mirroring the exact SQL queries
 * so [RoomNotebookRepository] can be tested thoroughly on the JVM.
 */
internal class InMemoryNotebookDao : NotebookDao {

    private data class DbState(
        val dayPages: Map<Long, DayPageEntity> = emptyMap(),
        val tasks: Map<Pair<Long, Int>, TaskRowEntity> = emptyMap(),
        val history: Map<Long, RowCountHistoryEntity> = emptyMap(),
        val nextTaskId: Long = 1L,
    )

    private val state = MutableStateFlow(DbState())

    override fun observeDayPage(dateEpochDay: Long): Flow<DayPageEntity?> =
        state.map { it.dayPages[dateEpochDay] }

    override suspend fun getDayPage(dateEpochDay: Long): DayPageEntity? =
        state.value.dayPages[dateEpochDay]

    override suspend fun upsertDayPage(dayPage: DayPageEntity) {
        state.update { it.copy(dayPages = it.dayPages + (dayPage.dateEpochDay to dayPage)) }
    }

    override fun observeTasksForDay(dateEpochDay: Long): Flow<List<TaskRowEntity>> =
        state.map { s ->
            s.tasks.values
                .filter { it.dateEpochDay == dateEpochDay }
                .sortedBy { it.rowIndex }
        }

    override suspend fun getTasksForDay(dateEpochDay: Long): List<TaskRowEntity> =
        state.value.tasks.values
            .filter { it.dateEpochDay == dateEpochDay }
            .sortedBy { it.rowIndex }

    override suspend fun getTask(dateEpochDay: Long, rowIndex: Int): TaskRowEntity? =
        state.value.tasks[dateEpochDay to rowIndex]

    override suspend fun insertTaskIfEmpty(task: TaskRowEntity): Long {
        val key = task.dateEpochDay to task.rowIndex
        if (key in state.value.tasks) return -1L
        val assignedId = state.value.nextTaskId
        state.update { s ->
            s.copy(
                tasks = s.tasks + (key to task.copy(id = assignedId)),
                nextTaskId = assignedId + 1,
            )
        }
        return assignedId
    }

    override suspend fun updateTaskCompleted(dateEpochDay: Long, rowIndex: Int, isCompleted: Boolean) {
        val key = dateEpochDay to rowIndex
        state.update { s ->
            val existing = s.tasks[key] ?: return@update s
            s.copy(tasks = s.tasks + (key to existing.copy(isCompleted = isCompleted)))
        }
    }

    override suspend fun updateTaskRowIndex(id: Long, newRowIndex: Int) {
        state.update { s ->
            val existingEntry = s.tasks.entries.firstOrNull { it.value.id == id } ?: return@update s
            val oldKey = existingEntry.key
            val newKey = existingEntry.value.dateEpochDay to newRowIndex
            check(newKey !in s.tasks || newKey == oldKey) {
                "UNIQUE constraint failed: ($newKey) already occupied"
            }
            val updated = s.tasks.toMutableMap()
            updated.remove(oldKey)
            updated[newKey] = existingEntry.value.copy(rowIndex = newRowIndex)
            s.copy(tasks = updated)
        }
    }

    override fun observeDaySummaries(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CalendarDaySummaryTuple>> = state.map { s ->
        s.tasks.values
            .filter { it.dateEpochDay in startEpochDay..endEpochDay }
            .groupBy { it.dateEpochDay }
            .map { (epochDay, list) ->
                CalendarDaySummaryTuple(
                    dateEpochDay = epochDay,
                    totalTasks = list.size,
                    completedTasks = list.count { it.isCompleted },
                )
            }
    }

    override fun observeEffectiveDefaultRowCount(dateEpochDay: Long): Flow<Int?> =
        state.map { s ->
            s.history.values
                .filter { it.effectiveFromEpochDay <= dateEpochDay }
                .maxByOrNull { it.effectiveFromEpochDay }
                ?.rowCount
        }

    override suspend fun getEffectiveDefaultRowCount(dateEpochDay: Long): Int? =
        state.value.history.values
            .filter { it.effectiveFromEpochDay <= dateEpochDay }
            .maxByOrNull { it.effectiveFromEpochDay }
            ?.rowCount

    override fun observeLatestDefaultRowCount(): Flow<Int?> =
        state.map { s ->
            s.history.values.maxByOrNull { it.effectiveFromEpochDay }?.rowCount
        }

    override suspend fun getLatestDefaultRowCount(): Int? =
        state.value.history.values.maxByOrNull { it.effectiveFromEpochDay }?.rowCount

    override suspend fun upsertRowCountHistory(entry: RowCountHistoryEntity) {
        state.update { it.copy(history = it.history + (entry.effectiveFromEpochDay to entry)) }
    }

    override suspend fun deleteRowCountHistoryFrom(fromEpochDay: Long) {
        state.update { s ->
            s.copy(history = s.history.filterKeys { it < fromEpochDay })
        }
    }

    override suspend fun deleteDayPagesFrom(fromEpochDay: Long) {
        state.update { s ->
            s.copy(dayPages = s.dayPages.filterKeys { it < fromEpochDay })
        }
    }

    override suspend fun getAllTasks(): List<TaskRowEntity> =
        state.value.tasks.values.sortedWith(compareBy<TaskRowEntity> { it.dateEpochDay }.thenBy { it.rowIndex })

    override suspend fun getAllDayPages(): List<DayPageEntity> =
        state.value.dayPages.values.sortedBy { it.dateEpochDay }

    override suspend fun getAllRowCountHistory(): List<RowCountHistoryEntity> =
        state.value.history.values.sortedBy { it.effectiveFromEpochDay }

    override suspend fun deleteAllTasks() {
        state.update { it.copy(tasks = emptyMap()) }
    }

    override suspend fun deleteAllDayPages() {
        state.update { it.copy(dayPages = emptyMap()) }
    }

    override suspend fun deleteAllRowCountHistory() {
        state.update { it.copy(history = emptyMap()) }
    }

    override suspend fun insertTasks(tasks: List<TaskRowEntity>) {
        state.update { s ->
            var nextId = s.nextTaskId
            val updated = s.tasks.toMutableMap()
            for (task in tasks) {
                updated[task.dateEpochDay to task.rowIndex] = task.copy(id = nextId++)
            }
            s.copy(tasks = updated, nextTaskId = nextId)
        }
    }

    override suspend fun insertDayPages(pages: List<DayPageEntity>) {
        state.update { s ->
            s.copy(dayPages = s.dayPages + pages.associateBy { it.dateEpochDay })
        }
    }

    override suspend fun insertRowCountHistory(entries: List<RowCountHistoryEntity>) {
        state.update { s ->
            s.copy(history = s.history + entries.associateBy { it.effectiveFromEpochDay })
        }
    }
}
