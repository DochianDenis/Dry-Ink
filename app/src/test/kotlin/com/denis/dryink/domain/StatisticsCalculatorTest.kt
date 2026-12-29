package com.denis.dryink.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsCalculatorTest {

    // Tuesday, December 29, 2026
    private val tueDec29 = LocalDate.of(2026, 12, 29)

    @Test
    fun dateRanges_matchSpecificationForAllSevenPeriods() {
        assertEquals(
            LocalDate.of(2026, 9, 21) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.LAST_100_DAYS, tueDec29),
        )
        assertEquals(
            LocalDate.of(2026, 12, 28) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_WEEK, tueDec29),
        )
        assertEquals(
            LocalDate.of(2026, 12, 23) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.LAST_7_DAYS, tueDec29),
        )
        assertEquals(
            LocalDate.of(2026, 12, 1) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_MONTH, tueDec29),
        )
        assertEquals(
            LocalDate.of(2026, 11, 30) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.LAST_30_DAYS, tueDec29),
        )
        assertEquals(
            LocalDate.of(2026, 1, 1) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_YEAR, tueDec29),
        )
        assertEquals(
            LocalDate.of(2025, 12, 30) to tueDec29,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.LAST_365_DAYS, tueDec29),
        )
    }

    @Test
    fun thisWeek_usesMondayStartAcrossAllDaysOfWeekAndYearBoundary() {
        // Monday: 1 day (Mon..Mon)
        val mon = LocalDate.of(2026, 12, 28)
        assertEquals(mon to mon, StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_WEEK, mon))

        // Sunday: 7 days (Mon..Sun)
        val sun = LocalDate.of(2026, 12, 27)
        assertEquals(
            LocalDate.of(2026, 12, 21) to sun,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_WEEK, sun),
        )

        // Year boundary: Thursday Jan 1, 2026 -> Monday Dec 29, 2025 through Jan 1, 2026
        val jan1 = LocalDate.of(2026, 1, 1)
        assertEquals(
            LocalDate.of(2025, 12, 29) to jan1,
            StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_WEEK, jan1),
        )
    }

    @Test
    fun leapYearDec31_handlesThisYear366DaysAndLast365DaysSeparately() {
        val leapDec31 = LocalDate.of(2028, 12, 31)
        val jan1 = LocalDate.of(2028, 1, 1)
        val jan2 = LocalDate.of(2028, 1, 2)

        assertEquals(jan1 to leapDec31, StatisticsCalculator.dateRangeFor(StatisticsPeriod.THIS_YEAR, leapDec31))
        assertEquals(jan2 to leapDec31, StatisticsCalculator.dateRangeFor(StatisticsPeriod.LAST_365_DAYS, leapDec31))
        assertEquals(jan1, StatisticsCalculator.earliestStartDate(leapDec31))

        val summaries = mapOf(
            jan1 to CalendarDaySummary(jan1, totalTasks = 4, completedTasks = 4),
            jan2 to CalendarDaySummary(jan2, totalTasks = 2, completedTasks = 1),
        )
        val stats = StatisticsCalculator.calculate(leapDec31, summaries).associateBy { it.period }

        // Jan 1 is inside This year, but outside Last 365 days
        assertEquals("5 / 6", stats.getValue(StatisticsPeriod.THIS_YEAR).ratioText)
        assertEquals("1 / 2", stats.getValue(StatisticsPeriod.LAST_365_DAYS).ratioText)
    }

    @Test
    fun calculate_excludesFutureDatesAndIncludesExactStartAndTodayBoundaries() {
        val tomorrow = tueDec29.plusDays(1)
        val nextWeek = tueDec29.plusDays(5)

        val summaries = mapOf(
            // Future dates (must NEVER be included)
            tomorrow to CalendarDaySummary(tomorrow, totalTasks = 10, completedTasks = 10),
            nextWeek to CalendarDaySummary(nextWeek, totalTasks = 5, completedTasks = 0),
            // Today (included in all 7 periods)
            tueDec29 to CalendarDaySummary(tueDec29, totalTasks = 4, completedTasks = 3),
            // Monday of this week (included in This week + all wider periods)
            LocalDate.of(2026, 12, 28) to CalendarDaySummary(LocalDate.of(2026, 12, 28), totalTasks = 2, completedTasks = 1),
            // Sunday before this week (excluded from This week, included in Last 7 days+)
            LocalDate.of(2026, 12, 27) to CalendarDaySummary(LocalDate.of(2026, 12, 27), totalTasks = 3, completedTasks = 3),
            // Exact start of Last 7 days (Dec 23) and 1 day before (Dec 22)
            LocalDate.of(2026, 12, 23) to CalendarDaySummary(LocalDate.of(2026, 12, 23), totalTasks = 1, completedTasks = 0),
            LocalDate.of(2026, 12, 22) to CalendarDaySummary(LocalDate.of(2026, 12, 22), totalTasks = 2, completedTasks = 2),
            // Exact start of This month (Dec 1)
            LocalDate.of(2026, 12, 1) to CalendarDaySummary(LocalDate.of(2026, 12, 1), totalTasks = 3, completedTasks = 1),
            // Exact start of Last 30 days (Nov 30) and 1 day before (Nov 29)
            LocalDate.of(2026, 11, 30) to CalendarDaySummary(LocalDate.of(2026, 11, 30), totalTasks = 5, completedTasks = 5),
            LocalDate.of(2026, 11, 29) to CalendarDaySummary(LocalDate.of(2026, 11, 29), totalTasks = 2, completedTasks = 0),
            // Exact start of Last 100 days (Sep 21) and 1 day before (Sep 20)
            LocalDate.of(2026, 9, 21) to CalendarDaySummary(LocalDate.of(2026, 9, 21), totalTasks = 4, completedTasks = 2),
            LocalDate.of(2026, 9, 20) to CalendarDaySummary(LocalDate.of(2026, 9, 20), totalTasks = 3, completedTasks = 3),
            // Exact start of This year (Jan 1, 2026)
            LocalDate.of(2026, 1, 1) to CalendarDaySummary(LocalDate.of(2026, 1, 1), totalTasks = 6, completedTasks = 6),
            // Exact start of Last 365 days (Dec 30, 2025) and 1 day before (Dec 29, 2025)
            LocalDate.of(2025, 12, 30) to CalendarDaySummary(LocalDate.of(2025, 12, 30), totalTasks = 2, completedTasks = 1),
            LocalDate.of(2025, 12, 29) to CalendarDaySummary(LocalDate.of(2025, 12, 29), totalTasks = 8, completedTasks = 8),
        )

        val results = StatisticsCalculator.calculate(tueDec29, summaries)
        assertEquals(StatisticsPeriod.entries, results.map { it.period })
        val byPeriod = results.associateBy { it.period }

        // This week: Dec 28 (1/2) + Dec 29 (3/4) = 4 / 6 -> 67%
        assertEquals("4 / 6", byPeriod.getValue(StatisticsPeriod.THIS_WEEK).ratioText)
        assertEquals("67%", byPeriod.getValue(StatisticsPeriod.THIS_WEEK).percentText)

        // Last 7 days: Dec 23 (0/1) + Dec 27 (3/3) + Dec 28 (1/2) + Dec 29 (3/4) = 7 / 10 -> 70%
        assertEquals("7 / 10", byPeriod.getValue(StatisticsPeriod.LAST_7_DAYS).ratioText)
        assertEquals("70%", byPeriod.getValue(StatisticsPeriod.LAST_7_DAYS).percentText)

        // This month: Dec 1 (1/3) + Dec 22 (2/2) + Last 7 days (7/10) = 10 / 15 -> 67%
        assertEquals("10 / 15", byPeriod.getValue(StatisticsPeriod.THIS_MONTH).ratioText)
        assertEquals("67%", byPeriod.getValue(StatisticsPeriod.THIS_MONTH).percentText)

        // Last 30 days: Nov 30 (5/5) + This month (10/15) = 15 / 20 -> 75%
        assertEquals("15 / 20", byPeriod.getValue(StatisticsPeriod.LAST_30_DAYS).ratioText)
        assertEquals("75%", byPeriod.getValue(StatisticsPeriod.LAST_30_DAYS).percentText)

        // Last 100 days: Sep 21 (2/4) + Nov 29 (0/2) + Last 30 days (15/20) = 17 / 26 -> 65%
        assertEquals("17 / 26", byPeriod.getValue(StatisticsPeriod.LAST_100_DAYS).ratioText)
        assertEquals("65%", byPeriod.getValue(StatisticsPeriod.LAST_100_DAYS).percentText)

        // This year: Jan 1 (6/6) + Sep 20 (3/3) + Last 100 days (17/26) = 26 / 35 -> 74%
        assertEquals("26 / 35", byPeriod.getValue(StatisticsPeriod.THIS_YEAR).ratioText)
        assertEquals("74%", byPeriod.getValue(StatisticsPeriod.THIS_YEAR).percentText)

        // Last 365 days: Dec 30 2025 (1/2) + This year (26/35) = 27 / 37 -> 73%
        // Dec 29 2025 (8/8) is excluded!
        assertEquals("27 / 37", byPeriod.getValue(StatisticsPeriod.LAST_365_DAYS).ratioText)
        assertEquals("73%", byPeriod.getValue(StatisticsPeriod.LAST_365_DAYS).percentText)
    }

    @Test
    fun formattingAndRounding_matchSpecification() {
        val empty = PeriodStatistics(StatisticsPeriod.THIS_WEEK, tueDec29, tueDec29, completedTasks = 0, totalTasks = 0)
        assertEquals("0 / 0", empty.ratioText)
        assertEquals("0%", empty.percentText)
        assertEquals(0f, empty.completionFraction, 0.0001f)
        assertFalse(empty.hasTasks)
        assertFalse(empty.allCompleted)

        val promptExample = PeriodStatistics(StatisticsPeriod.LAST_7_DAYS, tueDec29.minusDays(6), tueDec29, 30, 35)
        assertEquals("30 / 35", promptExample.ratioText)
        assertEquals("86%", promptExample.percentText)
        assertTrue(promptExample.hasTasks)
        assertFalse(promptExample.allCompleted)

        val perfect = PeriodStatistics(StatisticsPeriod.THIS_MONTH, tueDec29.withDayOfMonth(1), tueDec29, 12, 12)
        assertEquals("12 / 12", perfect.ratioText)
        assertEquals("100%", perfect.percentText)
        assertTrue(perfect.allCompleted)

        val zeroCompleted = PeriodStatistics(StatisticsPeriod.THIS_YEAR, tueDec29.withDayOfYear(1), tueDec29, 0, 5)
        assertEquals("0 / 5", zeroCompleted.ratioText)
        assertEquals("0%", zeroCompleted.percentText)
        assertTrue(zeroCompleted.hasTasks)
        assertFalse(zeroCompleted.allCompleted)
    }
}
