package com.denis.dryink.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Pure date-range and aggregation rules for DryInk completion statistics.
 *
 * Every period includes [today] and strictly excludes dates after [today].
 */
object StatisticsCalculator {

    /**
     * Returns the inclusive `[startDate, today]` range for [period] anchored at [today].
     */
    fun dateRangeFor(period: StatisticsPeriod, today: LocalDate): Pair<LocalDate, LocalDate> {
        val startDate = when (period) {
            StatisticsPeriod.LAST_100_DAYS -> today.minusDays(99)
            StatisticsPeriod.THIS_WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            StatisticsPeriod.LAST_7_DAYS -> today.minusDays(6)
            StatisticsPeriod.THIS_MONTH -> today.withDayOfMonth(1)
            StatisticsPeriod.LAST_30_DAYS -> today.minusDays(29)
            StatisticsPeriod.THIS_YEAR -> today.withDayOfYear(1)
            StatisticsPeriod.LAST_365_DAYS -> today.minusDays(364)
        }
        return startDate to today
    }

    /**
     * Earliest inclusive start date needed across all 7 periods (handles leap-year Dec 31 where
     * Jan 1 is 365 days before today, one day earlier than today minus 364 days).
     */
    fun earliestStartDate(today: LocalDate): LocalDate =
        StatisticsPeriod.entries.minOf { dateRangeFor(it, today).first }

    /**
     * Aggregates committed-task completion counts across all 7 periods for [today].
     * Any entries dated after [today] are ignored.
     */
    fun calculate(
        today: LocalDate,
        dailySummaries: Map<LocalDate, CalendarDaySummary>,
    ): List<PeriodStatistics> {
        val eligibleSummaries = dailySummaries.filterKeys { !it.isAfter(today) }

        return StatisticsPeriod.entries.map { period ->
            val (startDate, endDate) = dateRangeFor(period, today)
            var completed = 0
            var total = 0
            for ((date, summary) in eligibleSummaries) {
                if (!date.isBefore(startDate) && !date.isAfter(endDate)) {
                    completed += summary.completedTasks
                    total += summary.totalTasks
                }
            }
            PeriodStatistics(
                period = period,
                startDate = startDate,
                endDate = endDate,
                completedTasks = completed,
                totalTasks = total,
            )
        }
    }
}
