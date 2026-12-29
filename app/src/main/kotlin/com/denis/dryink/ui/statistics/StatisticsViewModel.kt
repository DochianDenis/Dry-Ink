package com.denis.dryink.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.denis.dryink.data.repository.NotebookRepository
import com.denis.dryink.domain.StatisticsCalculator
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val repository: NotebookRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val todayFlow = MutableStateFlow(todayProvider())

    val uiState: StateFlow<StatisticsUiState> = todayFlow
        .flatMapLatest { today ->
            val earliestStart = StatisticsCalculator.earliestStartDate(today)
            repository.observeDaySummaries(
                startDate = earliestStart,
                endDate = today,
            ).map { dailySummaries ->
                StatisticsUiState(
                    today = today,
                    periods = StatisticsCalculator.calculate(
                        today = today,
                        dailySummaries = dailySummaries,
                    ),
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = buildInitialState(todayFlow.value),
        )

    fun refreshToday() {
        val freshToday = todayProvider()
        if (freshToday != todayFlow.value) {
            todayFlow.value = freshToday
        }
    }

    companion object {
        private fun buildInitialState(today: LocalDate): StatisticsUiState =
            StatisticsUiState(
                today = today,
                periods = StatisticsCalculator.calculate(
                    today = today,
                    dailySummaries = emptyMap(),
                ),
            )

        fun factory(repository: NotebookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StatisticsViewModel(repository = repository) as T
            }
    }
}
