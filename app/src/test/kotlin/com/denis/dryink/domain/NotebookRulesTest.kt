package com.denis.dryink.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotebookRulesTest {

    private val today = LocalDate.of(2026, 12, 27)

    @Test
    fun constants_matchSpec() {
        assertEquals(3, NotebookRules.MIN_ROWS)
        assertEquals(8, NotebookRules.DEFAULT_ROWS)
        assertEquals(12, NotebookRules.MAX_ROWS)
    }

    @Test
    fun pastDate_isReadOnly() {
        assertTrue(NotebookRules.isReadOnly(today.minusDays(1), today))
        assertTrue(NotebookRules.isReadOnly(today.minusYears(1), today))
    }

    @Test
    fun todayAndFutureDates_areEditable() {
        assertFalse(NotebookRules.isReadOnly(today, today))
        assertFalse(NotebookRules.isReadOnly(today.plusDays(1), today))
    }

    @Test
    fun areAllRowsFilled_requiresEverySlotFilled() {
        assertFalse(NotebookRules.areAllRowsFilled(3, emptySet()))
        assertFalse(NotebookRules.areAllRowsFilled(3, setOf(0, 1)))
        assertFalse(NotebookRules.areAllRowsFilled(3, setOf(0, 2)))
        assertTrue(NotebookRules.areAllRowsFilled(3, setOf(0, 1, 2)))
        assertTrue(NotebookRules.areAllRowsFilled(8, (0 until 8).toSet()))
    }

    @Test
    fun canAddRow_requiresAllRowsFilledBelowMaxAndEditable() {
        val eightFilled = (0 until 8).toSet()
        val elevenFilled = (0 until 11).toSet()
        val twelveFilled = (0 until 12).toSet()

        // Unfilled lines cannot add
        assertFalse(NotebookRules.canAddRow(8, emptySet(), today, today))
        assertFalse(NotebookRules.canAddRow(8, (0 until 7).toSet(), today, today))

        // Filled lines below 12 can add on today and future
        assertTrue(NotebookRules.canAddRow(8, eightFilled, today, today))
        assertTrue(NotebookRules.canAddRow(11, elevenFilled, today, today))
        assertTrue(NotebookRules.canAddRow(8, eightFilled, today.plusDays(2), today))

        // At max (12) cannot add
        assertFalse(NotebookRules.canAddRow(12, twelveFilled, today, today))

        // Past day cannot add even if all rows are filled
        assertFalse(NotebookRules.canAddRow(8, eightFilled, today.minusDays(1), today))
    }

    @Test
    fun findLastEmptyRowIndex_returnsHighestEmptySlotOrNull() {
        assertEquals(7, NotebookRules.findLastEmptyRowIndex(8, emptySet()))
        assertEquals(6, NotebookRules.findLastEmptyRowIndex(8, setOf(0, 2, 7)))
        assertEquals(1, NotebookRules.findLastEmptyRowIndex(4, setOf(0, 2, 3)))
        assertNull(NotebookRules.findLastEmptyRowIndex(3, setOf(0, 1, 2)))
    }

    @Test
    fun canRemoveRow_allowsRemovingAnyEmptyLineAboveMinAndEditable() {
        // Empty or partially filled page on today/future can remove
        assertTrue(NotebookRules.canRemoveRow(8, emptySet(), today, today))
        assertTrue(NotebookRules.canRemoveRow(8, setOf(0, 1, 2), today, today))
        assertTrue(NotebookRules.canRemoveRow(4, setOf(0, 1, 2), today.plusDays(1), today))

        // Even when the trailing row is filled, earlier empty lines can still be removed
        assertTrue(NotebookRules.canRemoveRow(8, setOf(7), today, today))
        assertTrue(NotebookRules.canRemoveRow(8, setOf(0, 2, 7), today, today))
        assertTrue(NotebookRules.canRemoveRow(5, setOf(0, 4), today, today))

        // Minimum 3 rows cannot remove further
        assertFalse(NotebookRules.canRemoveRow(3, emptySet(), today, today))
        assertFalse(NotebookRules.canRemoveRow(3, setOf(0, 1), today, today))

        // All rows filled cannot remove (switches to Add line)
        assertFalse(NotebookRules.canRemoveRow(8, (0 until 8).toSet(), today, today))
        assertFalse(NotebookRules.canRemoveRow(12, (0 until 12).toSet(), today, today))

        // Past day cannot remove
        assertFalse(NotebookRules.canRemoveRow(8, emptySet(), today.minusDays(1), today))
    }

    @Test
    fun clampRowCount_boundsBetweenMinAndMax() {
        assertEquals(3, NotebookRules.clampRowCount(0))
        assertEquals(3, NotebookRules.clampRowCount(2))
        assertEquals(3, NotebookRules.clampRowCount(3))
        assertEquals(8, NotebookRules.clampRowCount(8))
        assertEquals(12, NotebookRules.clampRowCount(12))
        assertEquals(12, NotebookRules.clampRowCount(20))
    }

    @Test
    fun isValidRowCount_checksThreeToTwelve() {
        assertFalse(NotebookRules.isValidRowCount(2))
        assertTrue(NotebookRules.isValidRowCount(3))
        assertTrue(NotebookRules.isValidRowCount(8))
        assertTrue(NotebookRules.isValidRowCount(12))
        assertFalse(NotebookRules.isValidRowCount(13))
    }

    @Test
    fun normalizeTaskText_trimsAndRejectsBlank() {
        assertNull(NotebookRules.normalizeTaskText(""))
        assertNull(NotebookRules.normalizeTaskText("    \t  "))
        assertEquals("Buy notebook", NotebookRules.normalizeTaskText("  Buy notebook  "))
    }
}
