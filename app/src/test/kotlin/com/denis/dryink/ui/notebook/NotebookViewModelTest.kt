package com.denis.dryink.ui.notebook

import com.denis.dryink.data.repository.InMemoryNotebookDao
import com.denis.dryink.data.repository.RoomNotebookRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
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
    private val fixedToday = LocalDate.of(2026, 12, 27)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasEightEmptyRowsWithRemoveLineActiveAndAddLineHidden() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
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
        assertFalse(state.allRowsFilled)
        assertFalse(state.canAddRow)
        assertTrue(state.canRemoveRow)
        job.cancel()
    }

    @Test
    fun commitRow_locksTextPermanentlyAndPreventsOverwrite() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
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
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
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
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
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
    fun removeLineAndAddLine_switchDynamicallyBasedOnAllRowsFilled() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        // Put an uncommitted draft on row 7; removing row 7 must clear that draft
        vm.startEditingRow(7)
        vm.onDraftChange(7, "Temporary draft")
        advanceUntilIdle()

        vm.removeRow()
        advanceUntilIdle()
        assertEquals(7, vm.uiState.value.rowCount)
        assertTrue(vm.uiState.value.canRemoveRow)
        assertFalse(vm.uiState.value.canAddRow)

        // Remove down to minimum (3)
        repeat(4) {
            vm.removeRow()
            advanceUntilIdle()
        }
        assertEquals(3, vm.uiState.value.rowCount)
        assertFalse(vm.uiState.value.canRemoveRow)
        assertFalse(vm.uiState.value.canAddRow)

        // Fill all 3 lines -> switches to Add line
        for (i in 0 until 3) {
            vm.onDraftChange(i, "Task ${i + 1}")
            vm.commitRow(i)
            advanceUntilIdle()
        }
        assertTrue(vm.uiState.value.allRowsFilled)
        assertTrue(vm.uiState.value.canAddRow)
        assertFalse(vm.uiState.value.canRemoveRow)

        // Add line -> 4th line is empty -> switches back to Remove line
        vm.addRow()
        advanceUntilIdle()
        assertEquals(4, vm.uiState.value.rowCount)
        assertFalse(vm.uiState.value.allRowsFilled)
        assertFalse(vm.uiState.value.canAddRow)
        assertTrue(vm.uiState.value.canRemoveRow)

        // Fill and expand up to max (12)
        for (i in 3 until 12) {
            vm.onDraftChange(i, "Task ${i + 1}")
            vm.commitRow(i)
            advanceUntilIdle()
            if (i < 11) {
                assertTrue(vm.uiState.value.canAddRow)
                vm.addRow()
                advanceUntilIdle()
            }
        }
        assertEquals(12, vm.uiState.value.rowCount)
        assertTrue(vm.uiState.value.allRowsFilled)
        assertFalse(vm.uiState.value.canAddRow)
        assertFalse(vm.uiState.value.canRemoveRow)

        // Old draft from index 7 did not reappear
        assertEquals("Task 8", (vm.uiState.value.rows[7] as NotebookRowUi.Locked).text)
        job.cancel()
    }

    @Test
    fun removeLine_withNonContiguousTasksIncludingLastRow_compactsDownToFilledCountAndSwitchesToAdd() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val vm = NotebookViewModel(repo) { fixedToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        // Fill lines 1, 3, and 8 (indices 0, 2, 7) + leave a draft on empty line 2 (index 1)
        vm.onDraftChange(0, "Task A")
        vm.commitRow(0)
        vm.onDraftChange(2, "Task B")
        vm.commitRow(2)
        vm.onDraftChange(7, "Task C")
        vm.commitRow(7)
        vm.onDraftChange(1, "Draft on row 2")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.canRemoveRow)
        assertFalse(vm.uiState.value.canAddRow)

        // Remove 5 empty lines -> compacts down to 3 filled lines [Task A, Task B, Task C]
        repeat(5) {
            assertTrue(vm.uiState.value.canRemoveRow)
            vm.removeRow()
            advanceUntilIdle()
        }

        val state = vm.uiState.value
        assertEquals(3, state.rowCount)
        assertTrue(state.allRowsFilled)
        assertTrue(state.canAddRow)
        assertFalse(state.canRemoveRow)
        assertEquals("Task A", (state.rows[0] as NotebookRowUi.Locked).text)
        assertEquals("Task B", (state.rows[1] as NotebookRowUi.Locked).text)
        assertEquals("Task C", (state.rows[2] as NotebookRowUi.Locked).text)

        // Adding a 4th line works cleanly and does not resurrect the dropped draft
        vm.addRow()
        advanceUntilIdle()
        assertEquals(4, vm.uiState.value.rowCount)
        assertEquals("", (vm.uiState.value.rows[3] as NotebookRowUi.Empty).draftText)
        job.cancel()
    }

    @Test
    fun pastDay_isStrictlyReadOnly() = runTest {
        val yesterday = fixedToday.minusDays(1)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        repo.commitTask(yesterday, 0, "Yesterday task", today = yesterday)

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
        assertFalse(vm.uiState.value.canRemoveRow)

        // All mutating actions on past days are rejected
        vm.onDraftChange(1, "Late entry")
        vm.commitRow(1)
        vm.toggleTaskCompleted(0)
        vm.addRow()
        vm.removeRow()
        advanceUntilIdle()

        assertEquals(8, vm.uiState.value.rowCount)
        assertTrue(vm.uiState.value.rows[1] is NotebookRowUi.Empty)
        assertFalse((vm.uiState.value.rows[0] as NotebookRowUi.Locked).isCompleted)
        job.cancel()
    }

    @Test
    fun calendar_opensSelectsDateAndExposesMonthSummaries() = runTest {
        val dec20 = LocalDate.of(2026, 12, 20)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        repo.commitTask(dec20, 0, "Done task", today = dec20)
        repo.toggleTaskCompleted(dec20, 0, today = dec20)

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
