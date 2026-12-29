package com.denis.dryink.ui.notebook

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.ui.components.DryInkIcons
import com.denis.dryink.ui.notebook.components.DateHeaderBar
import com.denis.dryink.ui.notebook.components.NotebookCalendarContent
import com.denis.dryink.ui.notebook.components.NotebookCalendarSheet
import com.denis.dryink.ui.notebook.components.NotebookTaskRow
import com.denis.dryink.ui.theme.DryInkTheme
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun NotebookRoute(
    viewModel: NotebookViewModel,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }

    NotebookScreen(
        state = uiState,
        onPreviousDay = viewModel::goToPreviousDay,
        onNextDay = viewModel::goToNextDay,
        onOpenCalendar = viewModel::openCalendar,
        onCloseCalendar = viewModel::closeCalendar,
        onJumpToToday = viewModel::goToToday,
        onSelectDate = viewModel::selectDate,
        onPreviousCalendarMonth = viewModel::previousCalendarMonth,
        onNextCalendarMonth = viewModel::nextCalendarMonth,
        onStartEditing = viewModel::startEditingRow,
        onDraftChange = viewModel::onDraftChange,
        onCommitRow = viewModel::commitRow,
        onToggleCompleted = viewModel::toggleTaskCompleted,
        onAddRow = viewModel::addRow,
        onRemoveRow = viewModel::removeRow,
        applySystemInsets = applySystemInsets,
        modifier = modifier,
    )
}

@Composable
fun NotebookScreen(
    state: NotebookUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit,
    onCloseCalendar: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousCalendarMonth: () -> Unit,
    onNextCalendarMonth: () -> Unit,
    onStartEditing: (Int) -> Unit,
    onDraftChange: (Int, String) -> Unit,
    onCommitRow: (Int) -> Unit,
    onToggleCompleted: (Int) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = true,
) {
    val colors = DryInkTheme.colors
    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val isAnyRowEditing = state.rows.any { it is NotebookRowUi.Empty && it.isEditing }
    val pageShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.coverDesk)
            .then(
                if (applySystemInsets) {
                    Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isAnyRowEditing, state.selectedDate) {
                    if (isAnyRowEditing) return@pointerInput
                    var dragDelta = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragDelta = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragDelta += dragAmount
                        },
                        onDragEnd = {
                            if (dragDelta > swipeThresholdPx) {
                                onPreviousDay()
                            } else if (dragDelta < -swipeThresholdPx) {
                                onNextDay()
                            }
                            dragDelta = 0f
                        },
                    )
                },
            shape = pageShape,
            color = colors.paperSurface,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, colors.paperBorder),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                DateHeaderBar(
                    selectedDate = state.selectedDate,
                    today = state.today,
                    isReadOnly = state.isReadOnly,
                    completedCount = state.completedCount,
                    totalWrittenCount = state.totalWrittenCount,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onOpenCalendar = onOpenCalendar,
                )

                AnimatedContent(
                    targetState = state,
                    contentKey = { it.selectedDate },
                    transitionSpec = {
                        val movingForward =
                            targetState.selectedDate.isAfter(initialState.selectedDate)
                        val inOffset: (Int) -> Int = { if (movingForward) it / 4 else -it / 4 }
                        val outOffset: (Int) -> Int = { if (movingForward) -it / 4 else it / 4 }
                        (slideInHorizontally(tween(180), inOffset) + fadeIn(tween(180)))
                            .togetherWith(
                                slideOutHorizontally(tween(150), outOffset) + fadeOut(tween(150)),
                            )
                    },
                    label = "notebook_page_flip",
                    modifier = Modifier.weight(1f),
                ) { pageState ->
                    val firstEmptyRowIndex = pageState.rows
                        .filterIsInstance<NotebookRowUi.Empty>()
                        .firstOrNull { !it.isEditing && it.draftText.isBlank() }
                        ?.rowIndex

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp),
                    ) {
                        pageState.rows.forEach { row ->
                            NotebookTaskRow(
                                row = row,
                                isReadOnly = pageState.isReadOnly,
                                showEmptyHint = row.rowIndex == firstEmptyRowIndex,
                                onStartEditing = onStartEditing,
                                onDraftChange = onDraftChange,
                                onCommitRow = onCommitRow,
                                onToggleCompleted = onToggleCompleted,
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        PageFooter(
                            isReadOnly = pageState.isReadOnly,
                            allRowsFilled = pageState.allRowsFilled,
                            canAddRow = pageState.canAddRow,
                            canRemoveRow = pageState.canRemoveRow,
                            rowCount = pageState.rowCount,
                            minRows = pageState.minRows,
                            maxRows = pageState.maxRows,
                            onAddRow = onAddRow,
                            onRemoveRow = onRemoveRow,
                        )
                    }
                }
            }
        }
    }

    if (state.isCalendarOpen) {
        NotebookCalendarSheet(
            calendarMonth = state.calendarMonth,
            selectedDate = state.selectedDate,
            today = state.today,
            monthSummaries = state.monthSummaries,
            onPreviousMonth = onPreviousCalendarMonth,
            onNextMonth = onNextCalendarMonth,
            onSelectDate = onSelectDate,
            onJumpToToday = onJumpToToday,
            onDismiss = onCloseCalendar,
        )
    }
}

@Composable
private fun PageFooter(
    isReadOnly: Boolean,
    allRowsFilled: Boolean,
    canAddRow: Boolean,
    canRemoveRow: Boolean,
    rowCount: Int,
    minRows: Int,
    maxRows: Int,
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
) {
    val colors = DryInkTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isReadOnly -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Ink has dried · Read-only archive",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontStyle = FontStyle.Italic,
                        ),
                        color = colors.inkMuted,
                    )
                }
            }

            canAddRow -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onAddRow)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Add line ($rowCount/$maxRows)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                    )
                }
            }

            canRemoveRow -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onRemoveRow)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = DryInkIcons.Remove,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Remove line ($rowCount/$maxRows)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                    )
                }
            }

            allRowsFilled && rowCount >= maxRows -> {
                Text(
                    text = "Page full · $rowCount/$maxRows lines",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontStyle = FontStyle.Italic,
                    ),
                    color = colors.inkMuted,
                )
            }

            else -> {
                Text(
                    text = "Minimum $minRows lines · Fill all to add more",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontStyle = FontStyle.Italic,
                    ),
                    color = colors.inkMuted,
                )
            }
        }
    }
}

private fun sampleTodayState(): NotebookUiState {
    val today = LocalDate.of(2026, 12, 25)
    return NotebookUiState(
        selectedDate = today,
        today = today,
        isReadOnly = false,
        rowCount = 8,
        rows = listOf(
            NotebookRowUi.Locked(0, "Finish DryInk Room database & rules", isCompleted = true),
            NotebookRowUi.Locked(1, "Test app directly on OnePlus 13R", isCompleted = false),
            NotebookRowUi.Locked(2, "Review spacing & typography", isCompleted = false),
            NotebookRowUi.Empty(3, draftText = "Push first commit to GitHub", isEditing = false),
            NotebookRowUi.Empty(4),
            NotebookRowUi.Empty(5),
            NotebookRowUi.Empty(6),
            NotebookRowUi.Empty(7),
        ),
        allRowsFilled = false,
        canAddRow = false,
        canRemoveRow = true,
        completedCount = 1,
        totalWrittenCount = 3,
    )
}

@Preview(name = "Classic Paper", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun NotebookTodayPreview() {
    DryInkTheme(appTheme = AppTheme.CLASSIC_PAPER) {
        NotebookScreen(
            state = sampleTodayState(),
            onPreviousDay = {},
            onNextDay = {},
            onOpenCalendar = {},
            onCloseCalendar = {},
            onJumpToToday = {},
            onSelectDate = {},
            onPreviousCalendarMonth = {},
            onNextCalendarMonth = {},
            onStartEditing = {},
            onDraftChange = { _, _ -> },
            onCommitRow = {},
            onToggleCompleted = {},
            onAddRow = {},
            onRemoveRow = {},
        )
    }
}

@Preview(name = "White Paper", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun NotebookWhitePaperPreview() {
    DryInkTheme(appTheme = AppTheme.WHITE_PAPER) {
        NotebookScreen(
            state = sampleTodayState(),
            onPreviousDay = {},
            onNextDay = {},
            onOpenCalendar = {},
            onCloseCalendar = {},
            onJumpToToday = {},
            onSelectDate = {},
            onPreviousCalendarMonth = {},
            onNextCalendarMonth = {},
            onStartEditing = {},
            onDraftChange = { _, _ -> },
            onCommitRow = {},
            onToggleCompleted = {},
            onAddRow = {},
            onRemoveRow = {},
        )
    }
}

@Preview(name = "OLED Dark", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun NotebookOledDarkPreview() {
    DryInkTheme(appTheme = AppTheme.OLED_DARK) {
        NotebookScreen(
            state = sampleTodayState(),
            onPreviousDay = {},
            onNextDay = {},
            onOpenCalendar = {},
            onCloseCalendar = {},
            onJumpToToday = {},
            onSelectDate = {},
            onPreviousCalendarMonth = {},
            onNextCalendarMonth = {},
            onStartEditing = {},
            onDraftChange = { _, _ -> },
            onCommitRow = {},
            onToggleCompleted = {},
            onAddRow = {},
            onRemoveRow = {},
        )
    }
}

@Preview(name = "Archive Empty", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun NotebookArchivePreview() {
    val today = LocalDate.of(2026, 12, 25)
    val yesterday = today.minusDays(1)
    DryInkTheme {
        NotebookScreen(
            state = NotebookUiState(
                selectedDate = yesterday,
                today = today,
                isReadOnly = true,
                rowCount = 8,
                rows = (0 until 8).map { NotebookRowUi.Empty(it) },
                allRowsFilled = false,
                canAddRow = false,
                canRemoveRow = false,
                completedCount = 0,
                totalWrittenCount = 0,
            ),
            onPreviousDay = {},
            onNextDay = {},
            onOpenCalendar = {},
            onCloseCalendar = {},
            onJumpToToday = {},
            onSelectDate = {},
            onPreviousCalendarMonth = {},
            onNextCalendarMonth = {},
            onStartEditing = {},
            onDraftChange = { _, _ -> },
            onCommitRow = {},
            onToggleCompleted = {},
            onAddRow = {},
            onRemoveRow = {},
        )
    }
}

@Preview(name = "Calendar OLED Dark", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
fun NotebookCalendarPreview() {
    val today = LocalDate.of(2026, 12, 25)
    DryInkTheme(appTheme = AppTheme.OLED_DARK) {
        Surface(color = DryInkTheme.colors.sheetSurface) {
            NotebookCalendarContent(
                calendarMonth = YearMonth.of(2026, 12),
                selectedDate = LocalDate.of(2026, 12, 24),
                today = today,
                monthSummaries = mapOf(
                    LocalDate.of(2026, 12, 20) to CalendarDaySummary(LocalDate.of(2026, 12, 20), 4, 4),
                    LocalDate.of(2026, 12, 22) to CalendarDaySummary(LocalDate.of(2026, 12, 22), 5, 3),
                    LocalDate.of(2026, 12, 24) to CalendarDaySummary(LocalDate.of(2026, 12, 24), 3, 2),
                    LocalDate.of(2026, 12, 25) to CalendarDaySummary(LocalDate.of(2026, 12, 25), 3, 1),
                ),
                onPreviousMonth = {},
                onNextMonth = {},
                onSelectDate = {},
                onJumpToToday = {},
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}
