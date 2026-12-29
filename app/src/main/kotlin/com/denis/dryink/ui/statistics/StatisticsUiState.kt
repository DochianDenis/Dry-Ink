package com.denis.dryink.ui.statistics

import com.denis.dryink.domain.PeriodStatistics
import com.denis.dryink.domain.StatisticsPeriod
import java.time.LocalDate

data class StatisticsUiState(
    val today: LocalDate,
    val periods: List<PeriodStatistics>,
) {
    fun period(period: StatisticsPeriod): PeriodStatistics =
        periods.first { it.period == period }
}
