package com.denis.dryink.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.NotebookBackup
import com.denis.dryink.domain.NotebookRules
import com.denis.dryink.ui.components.DryInkIcons
import com.denis.dryink.ui.theme.ArchiveTint
import com.denis.dryink.ui.theme.BookmarkBurgundy
import com.denis.dryink.ui.theme.BookmarkBurgundySoft
import com.denis.dryink.ui.theme.CompletedSage
import com.denis.dryink.ui.theme.CoverDesk
import com.denis.dryink.ui.theme.DryInkTheme
import com.denis.dryink.ui.theme.HeaderDoubleRule
import com.denis.dryink.ui.theme.InkBlueAccent
import com.denis.dryink.ui.theme.InkBlueSoft
import com.denis.dryink.ui.theme.InkMuted
import com.denis.dryink.ui.theme.InkPrimary
import com.denis.dryink.ui.theme.InkSecondary
import com.denis.dryink.ui.theme.PaperBorder
import com.denis.dryink.ui.theme.PaperCream
import com.denis.dryink.ui.theme.PaperSpineShadow
import com.denis.dryink.ui.theme.RuledLine
import kotlin.math.roundToInt

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onDefaultRowCountChanged: (Int) -> Unit,
    onHistoryMutated: () -> Unit,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv { csvContent ->
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(csvContent)
                    }
                } ?: error("Unable to open destination file.")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.prepareImportCsv {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read selected file.")
            }
        }
    }

    SettingsScreen(
        state = uiState,
        onDefaultRowCountChange = { newCount ->
            viewModel.setDefaultRowCount(newCount)
            onDefaultRowCountChanged(newCount)
        },
        onSelectTheme = viewModel::selectTheme,
        onExportCsvClick = {
            exportCsvLauncher.launch(viewModel.suggestedBackupFileName())
        },
        onImportCsvClick = {
            importCsvLauncher.launch(arrayOf("*/*"))
        },
        onConfirmImport = { viewModel.confirmImportBackup(onHistoryMutated) },
        onDismissImport = viewModel::dismissPendingImport,
        onRequestDeleteAllHistory = viewModel::requestDeleteAllHistory,
        onConfirmDeleteAllHistory = { viewModel.confirmDeleteAllHistory(onHistoryMutated) },
        onDismissDeleteAllHistory = viewModel::dismissDeleteAllHistory,
        onDismissFeedback = viewModel::dismissFeedback,
        applySystemInsets = applySystemInsets,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onDefaultRowCountChange: (Int) -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onExportCsvClick: () -> Unit,
    onImportCsvClick: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    onRequestDeleteAllHistory: () -> Unit,
    onConfirmDeleteAllHistory: () -> Unit,
    onDismissDeleteAllHistory: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = false,
) {
    val pageShape = RoundedCornerShape(
        topStart = 4.dp,
        bottomStart = 4.dp,
        topEnd = 16.dp,
        bottomEnd = 16.dp,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CoverDesk)
            .then(
                if (applySystemInsets) {
                    Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = pageShape,
            color = PaperCream,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, PaperBorder),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Subtle left notebook spine shadow strip
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(PaperSpineShadow),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(PaperBorder.copy(alpha = 0.7f)),
                )

                Column(modifier = Modifier.weight(1f)) {
                    // Header matching notebook typography & double rule
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                    ) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPrimary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Notebook layout, theme & backup",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontStyle = FontStyle.Italic,
                            ),
                            color = InkMuted,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = HeaderDoubleRule)
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(thickness = 0.75.dp, color = RuledLine)

                    if (state.isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = InkBlueAccent,
                            trackColor = InkBlueSoft,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (state.feedback != null) {
                            FeedbackBanner(
                                feedback = state.feedback,
                                onDismiss = onDismissFeedback,
                            )
                        }

                        // 1. Default Row Count section
                        SettingsSectionHeader(title = "PAGE LAYOUT")
                        RowCountSettingCard(
                            rowCount = state.defaultRowCount,
                            minRows = state.minRows,
                            maxRows = state.maxRows,
                            onRowCountChange = onDefaultRowCountChange,
                        )

                        HorizontalDivider(thickness = 1.dp, color = RuledLine)

                        // 2. Theme section (current theme only)
                        SettingsSectionHeader(title = "APPEARANCE")
                        ThemeSettingCard(
                            selectedTheme = state.selectedTheme,
                            availableThemes = state.availableThemes,
                            onSelectTheme = onSelectTheme,
                        )

                        HorizontalDivider(thickness = 1.dp, color = RuledLine)

                        // 3. CSV Backup section
                        SettingsSectionHeader(title = "BACKUP")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsActionRow(
                                icon = DryInkIcons.ExportCsv,
                                title = "Export CSV",
                                subtitle = "Save all tasks and page layouts to a backup file",
                                accentColor = InkBlueAccent,
                                iconContainerColor = InkBlueSoft,
                                enabled = !state.isBusy,
                                onClick = onExportCsvClick,
                            )
                            SettingsActionRow(
                                icon = DryInkIcons.ImportCsv,
                                title = "Import CSV",
                                subtitle = "Restore your notebook from a previous CSV backup",
                                accentColor = InkBlueAccent,
                                iconContainerColor = InkBlueSoft,
                                enabled = !state.isBusy,
                                onClick = onImportCsvClick,
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = RuledLine)

                        // 4. Delete all history section
                        SettingsSectionHeader(title = "HISTORY")
                        SettingsActionRow(
                            icon = Icons.Rounded.Delete,
                            title = "Delete all history",
                            subtitle = "Permanently erase all tasks and past pages",
                            accentColor = BookmarkBurgundy,
                            iconContainerColor = BookmarkBurgundySoft,
                            borderColor = BookmarkBurgundy.copy(alpha = 0.25f),
                            enabled = !state.isBusy,
                            onClick = onRequestDeleteAllHistory,
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (state.pendingImportBackup != null) {
        ImportBackupConfirmationDialog(
            backup = state.pendingImportBackup,
            onConfirm = onConfirmImport,
            onDismiss = onDismissImport,
        )
    }

    if (state.isDeleteHistoryDialogOpen) {
        DeleteHistoryConfirmationDialog(
            onConfirm = onConfirmDeleteAllHistory,
            onDismiss = onDismissDeleteAllHistory,
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
        ),
        color = InkMuted,
    )
}

@Composable
private fun RowCountSettingCard(
    rowCount: Int,
    minRows: Int,
    maxRows: Int,
    onRowCountChange: (Int) -> Unit,
) {
    var sliderPosition by remember(rowCount) { mutableFloatStateOf(rowCount.toFloat()) }
    val displayedCount = sliderPosition.roundToInt().coerceIn(minRows, maxRows)
    val canDecrease = displayedCount > minRows
    val canIncrease = displayedCount < maxRows

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ArchiveTint.copy(alpha = 0.55f))
            .border(1.dp, PaperBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lines per day",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Default ${NotebookRules.DEFAULT_ROWS} · Range $minRows–$maxRows",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StepperButton(
                    icon = DryInkIcons.Remove,
                    contentDescription = "Decrease lines per day",
                    enabled = canDecrease,
                    onClick = {
                        val next = (displayedCount - 1).coerceIn(minRows, maxRows)
                        sliderPosition = next.toFloat()
                        onRowCountChange(next)
                    },
                )
                Text(
                    text = displayedCount.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlueAccent,
                )
                StepperButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase lines per day",
                    enabled = canIncrease,
                    onClick = {
                        val next = (displayedCount + 1).coerceIn(minRows, maxRows)
                        sliderPosition = next.toFloat()
                        onRowCountChange(next)
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Slider(
            value = sliderPosition,
            onValueChange = { value ->
                sliderPosition = value.roundToInt().coerceIn(minRows, maxRows).toFloat()
            },
            onValueChangeFinished = {
                val snapped = sliderPosition.roundToInt().coerceIn(minRows, maxRows)
                if (snapped != rowCount) {
                    onRowCountChange(snapped)
                }
            },
            valueRange = minRows.toFloat()..maxRows.toFloat(),
            steps = (maxRows - minRows - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = InkBlueAccent,
                activeTrackColor = InkBlueAccent,
                inactiveTrackColor = PaperBorder,
                activeTickColor = PaperCream,
                inactiveTickColor = InkMuted.copy(alpha = 0.45f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$minRows lines",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
            )
            Text(
                text = "$maxRows lines",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Applies to today and future days only. Past archive pages stay unchanged.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontStyle = FontStyle.Italic,
            ),
            color = InkSecondary,
        )
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .background(PaperCream)
            .border(1.dp, PaperBorder, CircleShape)
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = InkPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ThemeSettingCard(
    selectedTheme: AppTheme,
    availableThemes: List<AppTheme>,
    onSelectTheme: (AppTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        availableThemes.forEach { theme ->
            val isSelected = theme == selectedTheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) InkBlueSoft.copy(alpha = 0.6f) else ArchiveTint.copy(alpha = 0.45f))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) InkBlueAccent else PaperBorder,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable(role = Role.RadioButton) { onSelectTheme(theme) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Archival theme palette swatch
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    SwatchDot(PaperCream)
                    SwatchDot(CoverDesk)
                    SwatchDot(InkBlueAccent)
                    SwatchDot(BookmarkBurgundy)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                    Text(
                        text = theme.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(InkBlueAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected theme",
                            tint = PaperCream,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = "More themes coming in a future update.",
            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
            color = InkMuted,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun SwatchDot(color: Color) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, PaperBorder, CircleShape),
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    iconContainerColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    borderColor: Color = PaperBorder,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(14.dp))
            .background(PaperCream)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (accentColor == BookmarkBurgundy) BookmarkBurgundy else InkPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
            )
        }
    }
}

@Composable
private fun FeedbackBanner(
    feedback: SettingsFeedback,
    onDismiss: () -> Unit,
) {
    val bgColor = if (feedback.isError) BookmarkBurgundySoft else CompletedSage.copy(alpha = 0.14f)
    val textColor = if (feedback.isError) BookmarkBurgundy else CompletedSage
    val borderColor = textColor.copy(alpha = 0.35f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = feedback.message,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss message",
                tint = textColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ImportBackupConfirmationDialog(
    backup: NotebookBackup,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val taskLabel = if (backup.taskCount == 1) "task" else "tasks"
    val dayLabel = if (backup.dayCount == 1) "day" else "days"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperCream,
        titleContentColor = InkPrimary,
        textContentColor = InkSecondary,
        title = {
            Text(
                text = "Import CSV backup?",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = "Found ${backup.taskCount} $taskLabel across ${backup.dayCount} $dayLabel.\n\n" +
                    "Restoring this backup will replace your current notebook history.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "Restore",
                    color = InkBlueAccent,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = InkSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
    )
}

@Composable
private fun DeleteHistoryConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperCream,
        titleContentColor = InkPrimary,
        textContentColor = InkSecondary,
        title = {
            Text(
                text = "Delete all history?",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = "This will permanently erase every written task and page across all dates. " +
                    "Consider exporting a CSV backup first — this action cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "Delete all",
                    color = BookmarkBurgundy,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = InkSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun SettingsScreenPreview() {
    DryInkTheme {
        SettingsScreen(
            state = SettingsUiState(
                defaultRowCount = 8,
                feedback = SettingsFeedback("Exported 14 tasks across 5 days."),
            ),
            onDefaultRowCountChange = {},
            onSelectTheme = {},
            onExportCsvClick = {},
            onImportCsvClick = {},
            onConfirmImport = {},
            onDismissImport = {},
            onRequestDeleteAllHistory = {},
            onConfirmDeleteAllHistory = {},
            onDismissDeleteAllHistory = {},
            onDismissFeedback = {},
            applySystemInsets = true,
        )
    }
}
