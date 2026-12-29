package com.denis.dryink.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.denis.dryink.data.local.ThemePreferences
import com.denis.dryink.data.repository.NotebookRepository
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.CsvBackupCodec
import com.denis.dryink.domain.NotebookBackup
import com.denis.dryink.domain.NotebookRules
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val repository: NotebookRepository,
    private val themePreferences: ThemePreferences,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val isBusyFlow = MutableStateFlow(false)
    private val pendingImportBackupFlow = MutableStateFlow<NotebookBackup?>(null)
    private val isDeleteDialogOpenFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<SettingsFeedback?>(null)

    private val dialogStateFlow = combine(
        isBusyFlow,
        pendingImportBackupFlow,
        isDeleteDialogOpenFlow,
        feedbackFlow,
    ) { isBusy, pendingImport, isDeleteOpen, feedback ->
        DialogMeta(
            isBusy = isBusy,
            pendingImportBackup = pendingImport,
            isDeleteHistoryDialogOpen = isDeleteOpen,
            feedback = feedback,
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeDefaultRowCount(),
        themePreferences.observeTheme(),
        dialogStateFlow,
    ) { defaultRowCount, selectedTheme, dialogMeta ->
        SettingsUiState(
            defaultRowCount = defaultRowCount,
            minRows = NotebookRules.MIN_ROWS,
            maxRows = NotebookRules.MAX_ROWS,
            selectedTheme = selectedTheme,
            availableThemes = AppTheme.entries,
            isBusy = dialogMeta.isBusy,
            pendingImportBackup = dialogMeta.pendingImportBackup,
            isDeleteHistoryDialogOpen = dialogMeta.isDeleteHistoryDialogOpen,
            feedback = dialogMeta.feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            selectedTheme = themePreferences.getTheme(),
        ),
    )

    fun setDefaultRowCount(rowCount: Int) {
        if (!NotebookRules.isValidRowCount(rowCount)) return
        viewModelScope.launch {
            repository.setDefaultRowCount(
                rowCount = rowCount,
                today = todayProvider(),
            )
        }
    }

    fun selectTheme(theme: AppTheme) {
        themePreferences.setTheme(theme)
    }

    fun suggestedBackupFileName(): String = "dryink-backup-${todayProvider()}.csv"

    fun exportCsv(writeCsv: suspend (String) -> Unit) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            feedbackFlow.value = null
            try {
                val backup = withContext(ioDispatcher) { repository.exportBackup() }
                val csv = CsvBackupCodec.encode(backup)
                withContext(ioDispatcher) { writeCsv(csv) }
                feedbackFlow.value = SettingsFeedback(
                    message = if (backup.taskCount == 0) {
                        "CSV backup saved (no tasks yet)."
                    } else {
                        "Exported ${backup.taskCount} ${pluralize(backup.taskCount, "task")} across " +
                            "${backup.dayCount} ${pluralize(backup.dayCount, "day")}."
                    },
                    isError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedbackFlow.value = SettingsFeedback(
                    message = "Export failed: ${e.message ?: "Unable to write CSV file."}",
                    isError = true,
                )
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun prepareImportCsv(readCsv: suspend () -> String) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            feedbackFlow.value = null
            try {
                val rawCsv = withContext(ioDispatcher) { readCsv() }
                val decoded = CsvBackupCodec.decode(rawCsv)
                decoded.fold(
                    onSuccess = { backup ->
                        pendingImportBackupFlow.value = backup
                    },
                    onFailure = { error ->
                        feedbackFlow.value = SettingsFeedback(
                            message = error.message ?: "Invalid CSV backup file.",
                            isError = true,
                        )
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedbackFlow.value = SettingsFeedback(
                    message = "Import failed: ${e.message ?: "Unable to read CSV file."}",
                    isError = true,
                )
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun dismissPendingImport() {
        pendingImportBackupFlow.value = null
    }

    fun confirmImportBackup(onHistoryMutated: () -> Unit = {}) {
        val backup = pendingImportBackupFlow.value ?: return
        if (isBusyFlow.value) return
        pendingImportBackupFlow.value = null
        viewModelScope.launch {
            isBusyFlow.value = true
            feedbackFlow.value = null
            try {
                withContext(ioDispatcher) {
                    repository.restoreBackup(backup)
                }
                onHistoryMutated()
                feedbackFlow.value = SettingsFeedback(
                    message = if (backup.taskCount == 0) {
                        "Backup restored (0 tasks)."
                    } else {
                        "Restored ${backup.taskCount} ${pluralize(backup.taskCount, "task")} across " +
                            "${backup.dayCount} ${pluralize(backup.dayCount, "day")}."
                    },
                    isError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedbackFlow.value = SettingsFeedback(
                    message = "Restore failed: ${e.message ?: "Unable to import backup."}",
                    isError = true,
                )
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun requestDeleteAllHistory() {
        if (isBusyFlow.value) return
        isDeleteDialogOpenFlow.value = true
    }

    fun dismissDeleteAllHistory() {
        isDeleteDialogOpenFlow.value = false
    }

    fun confirmDeleteAllHistory(onHistoryMutated: () -> Unit = {}) {
        if (isBusyFlow.value) return
        isDeleteDialogOpenFlow.value = false
        viewModelScope.launch {
            isBusyFlow.value = true
            feedbackFlow.value = null
            try {
                withContext(ioDispatcher) {
                    repository.clearAllHistory(todayProvider())
                }
                onHistoryMutated()
                feedbackFlow.value = SettingsFeedback(
                    message = "All notebook history deleted.",
                    isError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedbackFlow.value = SettingsFeedback(
                    message = "Delete failed: ${e.message ?: "Unable to clear history."}",
                    isError = true,
                )
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun dismissFeedback() {
        feedbackFlow.value = null
    }

    private fun pluralize(count: Int, singular: String): String =
        if (count == 1) singular else "${singular}s"

    private data class DialogMeta(
        val isBusy: Boolean,
        val pendingImportBackup: NotebookBackup?,
        val isDeleteHistoryDialogOpen: Boolean,
        val feedback: SettingsFeedback?,
    )

    companion object {
        fun factory(
            repository: NotebookRepository,
            themePreferences: ThemePreferences,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(
                    repository = repository,
                    themePreferences = themePreferences,
                ) as T
        }
    }
}
