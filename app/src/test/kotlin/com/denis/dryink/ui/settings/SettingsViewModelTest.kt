package com.denis.dryink.ui.settings

import com.denis.dryink.data.local.ThemePreferences
import com.denis.dryink.data.repository.InMemoryNotebookDao
import com.denis.dryink.data.repository.RoomNotebookRepository
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.ui.notebook.NotebookRowUi
import com.denis.dryink.ui.notebook.NotebookViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun initialState_defaultsToEightRowsAndClassicPaperTheme() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val themePrefs = FakeThemePreferences()
        val vm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(8, state.defaultRowCount)
        assertEquals(3, state.minRows)
        assertEquals(12, state.maxRows)
        assertEquals(AppTheme.CLASSIC_PAPER, state.selectedTheme)
        assertEquals(
            listOf(AppTheme.CLASSIC_PAPER, AppTheme.WHITE_PAPER, AppTheme.OLED_DARK),
            state.availableThemes,
        )
        assertNull(state.feedback)
        assertNull(state.pendingImportBackup)
        assertFalse(state.isDeleteHistoryDialogOpen)
        assertEquals("dryink-backup-2026-12-27.csv", vm.suggestedBackupFileName())
        job.cancel()
    }

    @Test
    fun selectTheme_updatesStateAndPersistsAcrossNewViewModelInstance() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val themePrefs = FakeThemePreferences()
        val vm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.selectTheme(AppTheme.WHITE_PAPER)
        advanceUntilIdle()
        assertEquals(AppTheme.WHITE_PAPER, vm.uiState.value.selectedTheme)
        assertEquals(AppTheme.WHITE_PAPER, themePrefs.getTheme())

        vm.selectTheme(AppTheme.OLED_DARK)
        advanceUntilIdle()
        assertEquals(AppTheme.OLED_DARK, vm.uiState.value.selectedTheme)
        assertEquals(AppTheme.OLED_DARK, themePrefs.getTheme())

        // Simulate app restart with a fresh ViewModel reading persisted preference
        val restartedVm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        assertEquals(AppTheme.OLED_DARK, restartedVm.uiState.value.selectedTheme)
        assertEquals(AppTheme.CLASSIC_PAPER, AppTheme.fromId("classic_paper"))
        assertEquals(AppTheme.WHITE_PAPER, AppTheme.fromId("white_paper"))
        assertEquals(AppTheme.OLED_DARK, AppTheme.fromId("oled_dark"))
        assertEquals(AppTheme.CLASSIC_PAPER, AppTheme.fromId("unknown_theme"))
        assertEquals(AppTheme.CLASSIC_PAPER, AppTheme.fromId(null))
        assertFalse(AppTheme.CLASSIC_PAPER.isDark)
        assertFalse(AppTheme.WHITE_PAPER.isDark)
        assertTrue(AppTheme.OLED_DARK.isDark)
        job.cancel()
    }

    @Test
    fun setDefaultRowCount_validatesRangeAndUpdatesTodayAndFutureOnly() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val themePrefs = FakeThemePreferences()
        val settingsVm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        val notebookVm = NotebookViewModel(repo) { fixedToday }

        val sJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settingsVm.uiState.collect()
        }
        val nJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            notebookVm.uiState.collect()
        }
        advanceUntilIdle()

        // Invalid values ignored
        settingsVm.setDefaultRowCount(2)
        settingsVm.setDefaultRowCount(13)
        advanceUntilIdle()
        assertEquals(8, settingsVm.uiState.value.defaultRowCount)

        // Valid change to 5 updates today & tomorrow, leaves yesterday at 8
        settingsVm.setDefaultRowCount(5)
        advanceUntilIdle()
        assertEquals(5, settingsVm.uiState.value.defaultRowCount)
        assertEquals(5, notebookVm.uiState.value.rowCount)

        notebookVm.goToNextDay()
        advanceUntilIdle()
        assertEquals(5, notebookVm.uiState.value.rowCount)

        notebookVm.goToToday()
        notebookVm.goToPreviousDay()
        advanceUntilIdle()
        assertEquals(8, notebookVm.uiState.value.rowCount)

        sJob.cancel()
        nJob.cancel()
    }

    @Test
    fun fullBackupExportDeleteAndRestoreFlow_worksEndToEnd() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao(), clockMillis = { 1234L })
        val themePrefs = FakeThemePreferences()
        val settingsVm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        val notebookVm = NotebookViewModel(repo) { fixedToday }

        val sJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settingsVm.uiState.collect()
        }
        val nJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            notebookVm.uiState.collect()
        }
        advanceUntilIdle()

        // Seed past and today tasks + custom default row count
        val yesterday = fixedToday.minusDays(1)
        repo.commitTask(yesterday, 0, "Yesterday done", today = yesterday)
        repo.toggleTaskCompleted(yesterday, 0, today = yesterday)
        settingsVm.setDefaultRowCount(6)
        advanceUntilIdle()
        notebookVm.onDraftChange(0, "Today focus, \"high priority\"")
        notebookVm.commitRow(0)
        notebookVm.onDraftChange(1, "Unsaved draft")
        advanceUntilIdle()

        // 1. Export CSV
        var exportedCsv = ""
        settingsVm.exportCsv { csv -> exportedCsv = csv }
        advanceUntilIdle()
        assertTrue(exportedCsv.contains("Yesterday done"))
        assertTrue(exportedCsv.contains("Today focus"))
        assertEquals("Exported 2 tasks across 2 days.", settingsVm.uiState.value.feedback?.message)
        assertFalse(settingsVm.uiState.value.feedback!!.isError)

        // 2. Delete all history (with confirmation)
        settingsVm.requestDeleteAllHistory()
        advanceUntilIdle()
        assertTrue(settingsVm.uiState.value.isDeleteHistoryDialogOpen)

        var historyMutatedCalls = 0
        settingsVm.confirmDeleteAllHistory {
            historyMutatedCalls++
            notebookVm.clearTransientState()
        }
        advanceUntilIdle()

        assertFalse(settingsVm.uiState.value.isDeleteHistoryDialogOpen)
        assertEquals(1, historyMutatedCalls)
        assertEquals("All notebook history deleted.", settingsVm.uiState.value.feedback?.message)
        assertEquals(0, notebookVm.uiState.value.totalWrittenCount)
        // Draft was cleared & default row count (6) preserved
        assertEquals("", (notebookVm.uiState.value.rows[1] as NotebookRowUi.Empty).draftText)
        assertEquals(6, settingsVm.uiState.value.defaultRowCount)
        assertEquals(6, notebookVm.uiState.value.rowCount)

        // 3. Import invalid CSV shows error and leaves dialog closed
        settingsVm.prepareImportCsv { "not,a,valid,csv" }
        advanceUntilIdle()
        assertNull(settingsVm.uiState.value.pendingImportBackup)
        assertTrue(settingsVm.uiState.value.feedback?.isError == true)

        // 4. Import exported CSV -> confirmation dialog -> restore
        settingsVm.prepareImportCsv { exportedCsv }
        advanceUntilIdle()
        val pending = settingsVm.uiState.value.pendingImportBackup
        assertNotNull(pending)
        assertEquals(2, pending!!.taskCount)
        assertEquals(2, pending.dayCount)

        settingsVm.confirmImportBackup {
            historyMutatedCalls++
            notebookVm.clearTransientState()
        }
        advanceUntilIdle()

        assertNull(settingsVm.uiState.value.pendingImportBackup)
        assertEquals(2, historyMutatedCalls)
        assertEquals("Restored 2 tasks across 2 days.", settingsVm.uiState.value.feedback?.message)
        assertEquals("Today focus, \"high priority\"", (notebookVm.uiState.value.rows[0] as NotebookRowUi.Locked).text)
        assertEquals(6, notebookVm.uiState.value.rowCount)

        notebookVm.goToPreviousDay()
        advanceUntilIdle()
        val pastRow = notebookVm.uiState.value.rows[0] as NotebookRowUi.Locked
        assertEquals("Yesterday done", pastRow.text)
        assertTrue(pastRow.isCompleted)
        assertEquals(8, notebookVm.uiState.value.rowCount)

        sJob.cancel()
        nJob.cancel()
    }

    @Test
    fun exportAndImportIoErrors_surfaceCleanErrorFeedback() = runTest {
        val repo = RoomNotebookRepository(InMemoryNotebookDao())
        val themePrefs = FakeThemePreferences()
        val vm = SettingsViewModel(repo, themePrefs, { fixedToday }, testDispatcher)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        vm.exportCsv { error("Disk full") }
        advanceUntilIdle()
        assertTrue(vm.uiState.value.feedback?.isError == true)
        assertTrue(vm.uiState.value.feedback!!.message.contains("Disk full"))

        vm.dismissFeedback()
        advanceUntilIdle()
        assertNull(vm.uiState.value.feedback)

        vm.prepareImportCsv { error("Permission denied") }
        advanceUntilIdle()
        assertTrue(vm.uiState.value.feedback?.isError == true)
        assertTrue(vm.uiState.value.feedback!!.message.contains("Permission denied"))
        job.cancel()
    }
}

private class FakeThemePreferences(
    initial: AppTheme = AppTheme.CLASSIC_PAPER,
) : ThemePreferences {
    private val flow = MutableStateFlow(initial)
    override fun observeTheme(): Flow<AppTheme> = flow.asStateFlow()
    override fun getTheme(): AppTheme = flow.value
    override fun setTheme(theme: AppTheme) {
        flow.value = theme
    }
}
