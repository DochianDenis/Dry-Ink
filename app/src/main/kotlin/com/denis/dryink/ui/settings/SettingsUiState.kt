package com.denis.dryink.ui.settings

import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.NotebookBackup
import com.denis.dryink.domain.NotebookRules

data class SettingsFeedback(
    val message: String,
    val isError: Boolean = false,
)

data class SettingsUiState(
    val defaultRowCount: Int = NotebookRules.DEFAULT_ROWS,
    val minRows: Int = NotebookRules.MIN_ROWS,
    val maxRows: Int = NotebookRules.MAX_ROWS,
    val selectedTheme: AppTheme = AppTheme.CLASSIC_PAPER,
    val availableThemes: List<AppTheme> = AppTheme.entries,
    val isBusy: Boolean = false,
    val pendingImportBackup: NotebookBackup? = null,
    val isDeleteHistoryDialogOpen: Boolean = false,
    val feedback: SettingsFeedback? = null,
)
