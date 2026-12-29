package com.denis.dryink.ui.statistics

import com.denis.dryink.data.local.ThemePreferences
import com.denis.dryink.data.repository.InMemoryNotebookDao
import com.denis.dryink.data.repository.RoomNotebookRepository
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.CsvBackupCodec
import com.denis.dryink.domain.DayPageRecord
import com.denis.dryink.domain.NotebookBackup
import com.denis.dryink.domain.StatisticsPeriod
import com.denis.dryink.domain.TaskEntry
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.settings.SettingsViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emptyDatabase_displaysZeroOutOfZeroAndZeroPercentForAllSevenPeriods() = runTest {
        val today = LocalDate.of(2026, 12, 29)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val vm = StatisticsViewModel(repo) { today }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(today, state.today)
        assertEquals(7, state.periods.size)
        for (period in StatisticsPeriod.entries) {
            val stat = state.period(period)
            assertEquals("0 / 0", stat.ratioText)
            assertEquals("0%", stat.percentText)
        }
        job.cancel()
    }

    @Test
    fun updatesReactivelyWhenTasksCommittedAndToggled_andIgnoresUnwrittenEmptyLinesAndDrafts() = runTest {
        val today = LocalDate.of(2026, 12, 29)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val notebookVm = NotebookViewModel(repo) { today }
        val statsVm = StatisticsViewModel(repo) { today }

        val nJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            notebookVm.uiState.collect()
        }
        val sJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            statsVm.uiState.collect()
        }
        advanceUntilIdle()

        // Default page has 8 unwritten empty lines; draft on row 0 is NOT committed yet
        notebookVm.startEditingRow(0)
        notebookVm.onDraftChange(0, "Uncommitted draft")
        advanceUntilIdle()
        assertEquals("0 / 0", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).ratioText)

        // Commit 2 tasks (leaving 6 unwritten empty lines)
        notebookVm.commitRow(0)
        notebookVm.onDraftChange(1, "Second task")
        notebookVm.commitRow(1)
        advanceUntilIdle()

        for (period in StatisticsPeriod.entries) {
            assertEquals("0 / 2", statsVm.uiState.value.period(period).ratioText)
            assertEquals("0%", statsVm.uiState.value.period(period).percentText)
        }

        // Toggle first task completed -> 1 / 2 (50%)
        notebookVm.toggleTaskCompleted(0)
        advanceUntilIdle()

        for (period in StatisticsPeriod.entries) {
            assertEquals("1 / 2", statsVm.uiState.value.period(period).ratioText)
            assertEquals("50%", statsVm.uiState.value.period(period).percentText)
        }

        // Toggle second task completed -> 2 / 2 (100%)
        notebookVm.toggleTaskCompleted(1)
        advanceUntilIdle()

        for (period in StatisticsPeriod.entries) {
            assertEquals("2 / 2", statsVm.uiState.value.period(period).ratioText)
            assertEquals("100%", statsVm.uiState.value.period(period).percentText)
        }

        // Toggle first task back to incomplete -> 1 / 2 (50%)
        notebookVm.toggleTaskCompleted(0)
        advanceUntilIdle()

        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).ratioText)
        assertEquals("50%", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).percentText)

        nJob.cancel()
        sJob.cancel()
    }

    @Test
    fun dateRollover_includesNewlyArrivedTodayAndDropsExpiredWindowEntries() = runTest {
        // Start on Sunday Dec 27, 2026
        var currentToday = LocalDate.of(2026, 12, 27)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())

        // Dec 21 is Monday of Dec 27's week AND exact start of Last 7 days on Dec 27
        val dec21 = LocalDate.of(2026, 12, 21)
        repo.commitTask(dec21, 0, "Old Monday task", today = dec21)
        repo.toggleTaskCompleted(dec21, 0, today = dec21)

        // Dec 27 task (incomplete)
        repo.commitTask(currentToday, 0, "Sunday task", today = currentToday)

        // Dec 28 is Monday of next week — planned in advance while today is Dec 27
        val dec28 = LocalDate.of(2026, 12, 28)
        repo.commitTask(dec28, 0, "Monday planned task", today = currentToday)
        repo.toggleTaskCompleted(dec28, 0, today = currentToday)

        val statsVm = StatisticsViewModel(repo) { currentToday }
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            statsVm.uiState.collect()
        }
        advanceUntilIdle()

        // On Sunday Dec 27: future Dec 28 task is excluded; Dec 21 & Dec 27 are in both This week and Last 7 days
        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).ratioText)
        assertEquals("50%", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).percentText)
        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.LAST_7_DAYS).ratioText)
        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).ratioText)

        // Midnight passes -> Monday Dec 28
        currentToday = dec28
        statsVm.refreshToday()
        advanceUntilIdle()

        assertEquals(dec28, statsVm.uiState.value.today)
        // This week resets to Mon Dec 28 only -> Dec 28 task (1/1, 100%)
        assertEquals("1 / 1", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).ratioText)
        assertEquals("100%", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).percentText)
        // Last 7 days is Dec 22..Dec 28 -> Dec 21 dropped out! Includes Dec 27 (0/1) + Dec 28 (1/1) = 1/2 (50%)
        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.LAST_7_DAYS).ratioText)
        // Last 100 days now includes Dec 21 (1/1) + Dec 27 (0/1) + Dec 28 (1/1) = 2/3 (67%)
        assertEquals("2 / 3", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).ratioText)
        assertEquals("67%", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).percentText)

        job.cancel()
    }

    @Test
    fun updatesReactivelyWhenHistoryIsImportedOrDeletedInSettings() = runTest {
        val today = LocalDate.of(2026, 12, 29)
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val themePrefs = FakeStatsThemePreferences()
        val settingsVm = SettingsViewModel(repo, themePrefs, { today }, testDispatcher)
        val statsVm = StatisticsViewModel(repo) { today }

        val setJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settingsVm.uiState.collect()
        }
        val statJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            statsVm.uiState.collect()
        }
        advanceUntilIdle()

        // Build backup containing tasks across periods + a taskless page + a future task
        val backup = NotebookBackup(
            tasks = listOf(
                TaskEntry(today, 0, "Today done", isCompleted = true, createdAtMillis = 100L),
                TaskEntry(today, 1, "Today open", isCompleted = false, createdAtMillis = 101L),
                TaskEntry(today.minusDays(10), 0, "Earlier this month", isCompleted = true, createdAtMillis = 102L),
                TaskEntry(today.minusDays(80), 0, "Within 100 days", isCompleted = false, createdAtMillis = 103L),
                TaskEntry(today.plusDays(1), 0, "Future task excluded", isCompleted = true, createdAtMillis = 104L),
            ),
            dayPages = listOf(
                DayPageRecord(today.minusDays(2), rowCount = 10), // empty page must not count
            ),
            rowCountHistory = emptyList(),
        )
        val csv = CsvBackupCodec.encode(backup)

        // Import via SettingsViewModel
        settingsVm.prepareImportCsv { csv }
        advanceUntilIdle()
        settingsVm.confirmImportBackup()
        advanceUntilIdle()

        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.THIS_WEEK).ratioText)
        assertEquals("1 / 2", statsVm.uiState.value.period(StatisticsPeriod.LAST_7_DAYS).ratioText)
        assertEquals("2 / 3", statsVm.uiState.value.period(StatisticsPeriod.THIS_MONTH).ratioText)
        assertEquals("67%", statsVm.uiState.value.period(StatisticsPeriod.THIS_MONTH).percentText)
        assertEquals("2 / 4", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).ratioText)
        assertEquals("50%", statsVm.uiState.value.period(StatisticsPeriod.LAST_100_DAYS).percentText)

        // Delete all history via SettingsViewModel -> all periods immediately reset to 0 / 0 and 0%
        settingsVm.requestDeleteAllHistory()
        advanceUntilIdle()
        settingsVm.confirmDeleteAllHistory()
        advanceUntilIdle()

        for (period in StatisticsPeriod.entries) {
            assertEquals("0 / 0", statsVm.uiState.value.period(period).ratioText)
            assertEquals("0%", statsVm.uiState.value.period(period).percentText)
        }

        setJob.cancel()
        statJob.cancel()
    }
}

private class FakeStatsThemePreferences(
    initial: AppTheme = AppTheme.CLASSIC_PAPER,
) : ThemePreferences {
    private val flow = MutableStateFlow(initial)
    override fun observeTheme(): Flow<AppTheme> = flow.asStateFlow()
    override fun getTheme(): AppTheme = flow.value
    override fun setTheme(theme: AppTheme) {
        flow.value = theme
    }
}
