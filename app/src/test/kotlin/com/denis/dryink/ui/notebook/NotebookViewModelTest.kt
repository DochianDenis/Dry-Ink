package com.denis.dryink.ui.notebook

import com.denis.dryink.data.repository.NotebookRepository
import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.domain.DayPageData
import com.denis.dryink.domain.NotebookRules
import com.denis.dryink.domain.TaskEntry
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotebookViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate.of(2026, 12, 25)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasEightEmptyRowsOnToday() = runTest {
        val repo = FakeNotebookRepository()
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(fixedToday, state.selectedDate)
        assertFalse(state.isReadOnly)
        assertEquals(8, state.rowCount)
        assertEquals(8, state.rows.size)
        assertTrue(state.rows.all { it is NotebookRowUi.Empty })
        assertTrue(state.canAddRow)
        job.cancel()
    }

    @Test
    fun commitRow_locksTextPermanentlyAndPreventsOverwrite() = runTest {
        val repo = FakeNotebookRepository()
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.startEditingRow(0)
        vm.onDraftChange(0, "Write DryInk MVP")
        vm.commitRow(0)
        advanceUntilIdle()

        val lockedRow = vm.uiState.value.rows[0] as NotebookRowUi.Locked
        assertEquals("Write DryInk MVP", lockedRow.text)
        assertFalse(lockedRow.isCompleted)

        // Attempting to commit again on the same row must NOT modify existing text
        val overwritten = repo.commitTask(fixedToday, 0, "Tampered text", fixedToday)
        advanceUntilIdle()
        assertFalse(overwritten)
        assertEquals("Write DryInk MVP", (vm.uiState.value.rows[0] as NotebookRowUi.Locked).text)
        job.cancel()
    }

    @Test
    fun commitBlankRow_leavesRowEmpty() = runTest {
        val repo = FakeNotebookRepository()
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.startEditingRow(1)
        vm.onDraftChange(1, "   ")
        vm.commitRow(1)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.rows[1] is NotebookRowUi.Empty)
        assertEquals(0, vm.uiState.value.totalWrittenCount)
        job.cancel()
    }

    @Test
    fun toggleCompleted_updatesTaskStateAndCounts() = runTest {
        val repo = FakeNotebookRepository()
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.onDraftChange(0, "Ship v1")
        vm.commitRow(0)
        advanceUntilIdle()

        vm.toggleTaskCompleted(0)
        advanceUntilIdle()

        val rowAfterToggle = vm.uiState.value.rows[0] as NotebookRowUi.Locked
        assertTrue(rowAfterToggle.isCompleted)
        assertEquals(1, vm.uiState.value.completedCount)
        assertEquals(1, vm.uiState.value.totalWrittenCount)
        job.cancel()
    }

    @Test
    fun addRow_expandsFromEightToTenAndStopsAtTen() = runTest {
        val repo = FakeNotebookRepository()
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.addRow()
        advanceUntilIdle()
        assertEquals(9, vm.uiState.value.rowCount)
        assertTrue(vm.uiState.value.canAddRow)

        vm.addRow()
        advanceUntilIdle()
        assertEquals(10, vm.uiState.value.rowCount)
        assertFalse(vm.uiState.value.canAddRow)

        // Trying to add beyond 10 stays capped at 10
        vm.addRow()
        advanceUntilIdle()
        assertEquals(10, vm.uiState.value.rowCount)
        job.cancel()
    }

    @Test
    fun pastDay_isStrictlyReadOnly() = runTest {
        val yesterday = fixedToday.minusDays(1)
        val repo = FakeNotebookRepository(
            initialTasks = listOf(
                TaskEntry(yesterday, 0, "Yesterday task", isCompleted = false, createdAtMillis = 1L),
            ),
        )
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.goToPreviousDay()
        advanceUntilIdle()

        assertEquals(yesterday, vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.isReadOnly)
        assertFalse(vm.uiState.value.canAddRow)

        // All mutating actions on past days are rejected
        vm.onDraftChange(1, "Late entry")
        vm.commitRow(1)
        vm.toggleTaskCompleted(0)
        vm.addRow()
        advanceUntilIdle()

        assertEquals(8, vm.uiState.value.rowCount)
        assertTrue(vm.uiState.value.rows[1] is NotebookRowUi.Empty)
        assertFalse((vm.uiState.value.rows[0] as NotebookRowUi.Locked).isCompleted)
        job.cancel()
    }

    @Test
    fun calendar_opensSelectsDateAndExposesMonthSummaries() = runTest {
        val dec20 = LocalDate.of(2026, 12, 20)
        val repo = FakeNotebookRepository(
            initialTasks = listOf(
                TaskEntry(dec20, 0, "Done task", isCompleted = true, createdAtMillis = 1L),
            ),
        )
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.openCalendar()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isCalendarOpen)
        assertTrue(vm.uiState.value.monthSummaries[dec20]?.allCompleted == true)

        vm.selectDate(dec20)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isCalendarOpen)
        assertEquals(dec20, vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.isReadOnly)
        job.cancel()
    }
}

private class FakeNotebookRepository(
    initialTasks: List<TaskEntry> = emptyList(),
) : NotebookRepository {

    private data class Store(
        val rowCounts: Map<LocalDate, Int> = emptyMap(),
        val tasks: Map<Pair<LocalDate, Int>, TaskEntry> = emptyMap(),
    )

    private val store = MutableStateFlow(
        Store(
            tasks = initialTasks.associateBy { it.date to it.rowIndex },
        ),
    )

    override fun observeDayPage(date: LocalDate): Flow<DayPageData> = store.map { s ->
        val dayTasks = s.tasks.filterKeys { it.first == date }.mapKeys { it.key.second }
        val rowCount = NotebookRules.clampRowCount(s.rowCounts[date] ?: NotebookRules.DEFAULT_ROWS)
        DayPageData(date = date, rowCount = rowCount, tasksByRow = dayTasks)
    }

    override fun observeMonthSummaries(yearMonth: YearMonth): Flow<Map<LocalDate, CalendarDaySummary>> =
        store.map { s ->
            s.tasks.values
                .filter { YearMonth.from(it.date) == yearMonth }
                .groupBy { it.date }
                .mapValues { (date, entries) ->
                    CalendarDaySummary(
                        date = date,
                        totalTasks = entries.size,
                        completedTasks = entries.count { it.isCompleted },
                    )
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
        val rowCount = NotebookRules.clampRowCount(store.value.rowCounts[date] ?: NotebookRules.DEFAULT_ROWS)
        if (rowIndex !in 0 until rowCount) return false
        if ((date to rowIndex) in store.value.tasks) return false

        store.update { s ->
            s.copy(
                tasks = s.tasks + ((date to rowIndex) to TaskEntry(date, rowIndex, normalized, false, 1L)),
            )
        }
        return true
    }

    override suspend fun toggleTaskCompleted(
        date: LocalDate,
        rowIndex: Int,
        today: LocalDate,
    ): Boolean {
        if (NotebookRules.isReadOnly(date, today)) return false
        val existing = store.value.tasks[date to rowIndex] ?: return false
        store.update { s ->
            s.copy(tasks = s.tasks + ((date to rowIndex) to existing.copy(isCompleted = !existing.isCompleted)))
        }
        return true
    }

    override suspend fun addRow(date: LocalDate, today: LocalDate): Boolean {
        val current = NotebookRules.clampRowCount(store.value.rowCounts[date] ?: NotebookRules.DEFAULT_ROWS)
        if (!NotebookRules.canAddRow(current, date, today)) return false
        store.update { s ->
            s.copy(rowCounts = s.rowCounts + (date to (current + 1)))
        }
        return true
    }
}
