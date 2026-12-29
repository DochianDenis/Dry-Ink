package com.denis.dryink.domain

import java.time.LocalDate
import kotlin.math.roundToInt

enum class StatisticsPeriod(val label: String) {
    LAST_100_DAYS("Last 100 days"),
    THIS_WEEK("This week"),
    LAST_7_DAYS("Last 7 days"),
    THIS_MONTH("This month"),
    LAST_30_DAYS("Last 30 days"),
    THIS_YEAR("This year"),
    LAST_365_DAYS("Last 365 days"),
}

data class PeriodStatistics(
    val period: StatisticsPeriod,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val completedTasks: Int,
    val totalTasks: Int,
) {
    val hasTasks: Boolean
        get() = totalTasks > 0

    val allCompleted: Boolean
        get() = totalTasks > 0 && completedTasks >= totalTasks

    val completionPercent: Int
        get() = if (totalTasks <= 0) {
            0
        } else {
            ((completedTasks * 100.0) / totalTasks).roundToInt().coerceIn(0, 100)
        }

    val completionFraction: Float
        get() = if (totalTasks <= 0) {
            0f
        } else {
            (completedTasks.toFloat() / totalTasks.toFloat()).coerceIn(0f, 1f)
        }

    val ratioText: String
        get() = "$completedTasks / $totalTasks"

    val percentText: String
        get() = "$completionPercent%"
}
