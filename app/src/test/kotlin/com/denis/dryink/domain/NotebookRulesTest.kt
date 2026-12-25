package com.denis.dryink.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotebookRulesTest {

    private val today = LocalDate.of(2026, 12, 25)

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
    fun canAddRow_respectsMaxRowsAndReadOnly() {
        assertTrue(NotebookRules.canAddRow(8, today, today))
        assertTrue(NotebookRules.canAddRow(9, today, today))
        assertFalse(NotebookRules.canAddRow(10, today, today))
        assertFalse(NotebookRules.canAddRow(8, today.minusDays(1), today))
        assertTrue(NotebookRules.canAddRow(8, today.plusDays(2), today))
    }

    @Test
    fun clampRowCount_boundsBetweenDefaultAndMax() {
        assertEquals(8, NotebookRules.clampRowCount(2))
        assertEquals(8, NotebookRules.clampRowCount(8))
        assertEquals(9, NotebookRules.clampRowCount(9))
        assertEquals(10, NotebookRules.clampRowCount(15))
    }

    @Test
    fun normalizeTaskText_trimsAndRejectsBlank() {
        assertNull(NotebookRules.normalizeTaskText(""))
        assertNull(NotebookRules.normalizeTaskText("    \t  "))
        assertEquals("Buy notebook", NotebookRules.normalizeTaskText("  Buy notebook  "))
    }
}
