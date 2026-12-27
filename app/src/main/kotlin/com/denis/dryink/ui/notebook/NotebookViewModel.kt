package com.denis.dryink.ui.notebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.denis.dryink.data.repository.NotebookRepository
import com.denis.dryink.domain.DayPageData
import com.denis.dryink.domain.NotebookRules
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotebookViewModel(
    private val repository: NotebookRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val todayFlow = MutableStateFlow(todayProvider())
    private val selectedDateFlow = MutableStateFlow(todayFlow.value)
    private val isCalendarOpenFlow = MutableStateFlow(false)
    private val calendarMonthFlow = MutableStateFlow(YearMonth.from(todayFlow.value))
    private val draftsFlow = MutableStateFlow<Map<Pair<LocalDate, Int>, String>>(emptyMap())
    private val editingRowFlow = MutableStateFlow<Int?>(null)

    private val dayPageFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDayPage(date)
    }

    private val monthSummariesFlow = calendarMonthFlow.flatMapLatest { month ->
        repository.observeMonthSummaries(month)
    }

    private val pageMetaFlow = combine(
        selectedDateFlow,
        todayFlow,
        dayPageFlow,
        draftsFlow,
        editingRowFlow,
    ) { selectedDate, today, dayPage, drafts, editingRow ->
        PageMeta(
            selectedDate = selectedDate,
            today = today,
            dayPage = dayPage,
            drafts = drafts,
            editingRow = editingRow,
        )
    }

    val uiState: StateFlow<NotebookUiState> = combine(
        pageMetaFlow,
        isCalendarOpenFlow,
        calendarMonthFlow,
        monthSummariesFlow,
    ) { meta, isCalendarOpen, calendarMonth, monthSummaries ->
        val readOnly = NotebookRules.isReadOnly(meta.selectedDate, meta.today)
        val rowCount = NotebookRules.clampRowCount(meta.dayPage.rowCount)

        val rows = (0 until rowCount).map { index ->
            val lockedTask = meta.dayPage.tasksByRow[index]
            if (lockedTask != null) {
                NotebookRowUi.Locked(
                    rowIndex = index,
                    text = lockedTask.text,
                    isCompleted = lockedTask.isCompleted,
                )
            } else {
                NotebookRowUi.Empty(
                    rowIndex = index,
                    draftText = if (readOnly) "" else meta.drafts[meta.selectedDate to index].orEmpty(),
                    isEditing = !readOnly && meta.editingRow == index,
                )
            }
        }

        val writtenTasks = meta.dayPage.tasksByRow.values
        val filledRowIndices = meta.dayPage.tasksByRow.keys
        val allRowsFilled = NotebookRules.areAllRowsFilled(rowCount, filledRowIndices)

        NotebookUiState(
            selectedDate = meta.selectedDate,
            today = meta.today,
            isReadOnly = readOnly,
            rowCount = rowCount,
            minRows = NotebookRules.MIN_ROWS,
            maxRows = NotebookRules.MAX_ROWS,
            rows = rows,
            allRowsFilled = allRowsFilled,
            canAddRow = NotebookRules.canAddRow(rowCount, filledRowIndices, meta.selectedDate, meta.today),
            canRemoveRow = NotebookRules.canRemoveRow(rowCount, filledRowIndices, meta.selectedDate, meta.today),
            completedCount = writtenTasks.count { it.isCompleted },
            totalWrittenCount = writtenTasks.size,
            isCalendarOpen = isCalendarOpen,
            calendarMonth = calendarMonth,
            monthSummaries = monthSummaries,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildInitialState(todayFlow.value),
    )

    fun refreshToday() {
        val freshToday = todayProvider()
        if (freshToday != todayFlow.value) {
            todayFlow.value = freshToday
            if (NotebookRules.isReadOnly(selectedDateFlow.value, freshToday)) {
                editingRowFlow.value = null
            }
        }
    }

    fun goToPreviousDay() {
        navigateToDate(selectedDateFlow.value.minusDays(1))
    }

    fun goToNextDay() {
        navigateToDate(selectedDateFlow.value.plusDays(1))
    }

    fun goToToday() {
        refreshToday()
        navigateToDate(todayFlow.value)
        isCalendarOpenFlow.value = false
    }

    fun selectDate(date: LocalDate) {
        navigateToDate(date)
        isCalendarOpenFlow.value = false
    }

    fun openCalendar() {
        calendarMonthFlow.value = YearMonth.from(selectedDateFlow.value)
        isCalendarOpenFlow.value = true
    }

    fun closeCalendar() {
        isCalendarOpenFlow.value = false
    }

    fun previousCalendarMonth() {
        calendarMonthFlow.update { it.minusMonths(1) }
    }

    fun nextCalendarMonth() {
        calendarMonthFlow.update { it.plusMonths(1) }
    }

    fun startEditingRow(rowIndex: Int) {
        if (NotebookRules.isReadOnly(selectedDateFlow.value, todayFlow.value)) return
        editingRowFlow.value = rowIndex
    }

    fun stopEditingRow(rowIndex: Int) {
        if (editingRowFlow.value == rowIndex) {
            editingRowFlow.value = null
        }
    }

    fun onDraftChange(rowIndex: Int, value: String) {
        val date = selectedDateFlow.value
        if (NotebookRules.isReadOnly(date, todayFlow.value)) return
        val sanitized = value.replace("\n", " ").take(NotebookRules.MAX_TASK_LENGTH)
        draftsFlow.update { current ->
            if (sanitized.isEmpty()) current - (date to rowIndex)
            else current + ((date to rowIndex) to sanitized)
        }
    }

    fun commitRow(rowIndex: Int) {
        val date = selectedDateFlow.value
        val today = todayFlow.value
        if (NotebookRules.isReadOnly(date, today)) return

        val rawDraft = draftsFlow.value[date to rowIndex].orEmpty()
        if (NotebookRules.normalizeTaskText(rawDraft) == null) {
            draftsFlow.update { it - (date to rowIndex) }
            if (editingRowFlow.value == rowIndex) editingRowFlow.value = null
            return
        }

        viewModelScope.launch {
            val committed = repository.commitTask(
                date = date,
                rowIndex = rowIndex,
                rawText = rawDraft,
                today = today,
            )
            if (committed) {
                draftsFlow.update { it - (date to rowIndex) }
                if (editingRowFlow.value == rowIndex) editingRowFlow.value = null
            }
        }
    }

    fun toggleTaskCompleted(rowIndex: Int) {
        val date = selectedDateFlow.value
        val today = todayFlow.value
        if (NotebookRules.isReadOnly(date, today)) return

        viewModelScope.launch {
            repository.toggleTaskCompleted(
                date = date,
                rowIndex = rowIndex,
                today = today,
            )
        }
    }

    fun stopEditing() {
        editingRowFlow.value = null
    }

    fun clearTransientState() {
        editingRowFlow.value = null
        draftsFlow.value = emptyMap()
        isCalendarOpenFlow.value = false
    }

    fun onDefaultRowCountChanged(newRowCount: Int) {
        val today = todayFlow.value
        draftsFlow.update { current ->
            current.filterKeys { (draftDate, rowIdx) ->
                draftDate.isBefore(today) || rowIdx < newRowCount
            }
        }
        if (!selectedDateFlow.value.isBefore(today)) {
            val editing = editingRowFlow.value
            if (editing != null && editing >= newRowCount) {
                editingRowFlow.value = null
            }
        }
    }

    fun addRow() {
        val date = selectedDateFlow.value
        val today = todayFlow.value
        if (NotebookRules.isReadOnly(date, today)) return

        viewModelScope.launch {
            repository.addRow(date = date, today = today)
        }
    }

    fun removeRow() {
        val date = selectedDateFlow.value
        val today = todayFlow.value
        if (NotebookRules.isReadOnly(date, today)) return

        viewModelScope.launch {
            val removedIndex = repository.removeRow(date = date, today = today)
            if (removedIndex != null) {
                draftsFlow.update { current ->
                    buildMap {
                        for ((key, value) in current) {
                            val (draftDate, rowIdx) = key
                            when {
                                draftDate != date -> put(key, value)
                                rowIdx < removedIndex -> put(key, value)
                                rowIdx > removedIndex -> put(draftDate to (rowIdx - 1), value)
                            }
                        }
                    }
                }
                editingRowFlow.update { editing ->
                    when {
                        editing == null -> null
                        editing == removedIndex -> null
                        editing > removedIndex -> editing - 1
                        else -> editing
                    }
                }
            }
        }
    }

    private fun navigateToDate(date: LocalDate) {
        editingRowFlow.value = null
        selectedDateFlow.value = date
        calendarMonthFlow.value = YearMonth.from(date)
    }

    private data class PageMeta(
        val selectedDate: LocalDate,
        val today: LocalDate,
        val dayPage: DayPageData,
        val drafts: Map<Pair<LocalDate, Int>, String>,
        val editingRow: Int?,
    )

    companion object {
        private fun buildInitialState(today: LocalDate): NotebookUiState = NotebookUiState(
            selectedDate = today,
            today = today,
            isReadOnly = false,
            rowCount = NotebookRules.DEFAULT_ROWS,
            minRows = NotebookRules.MIN_ROWS,
            maxRows = NotebookRules.MAX_ROWS,
            rows = (0 until NotebookRules.DEFAULT_ROWS).map { NotebookRowUi.Empty(rowIndex = it) },
            allRowsFilled = false,
            canAddRow = false,
            canRemoveRow = true,
            calendarMonth = YearMonth.from(today),
        )

        fun factory(repository: NotebookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    NotebookViewModel(repository = repository) as T
            }
    }
}
