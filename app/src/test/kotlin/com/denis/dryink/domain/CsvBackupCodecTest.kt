package com.denis.dryink.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvBackupCodecTest {

    @Test
    fun encodeAndDecode_roundTripsTasksPagesAndSettingsWithSpecialChars() {
        val original = NotebookBackup(
            tasks = listOf(
                TaskEntry(
                    date = LocalDate.of(2026, 12, 24),
                    rowIndex = 0,
                    text = "Cumpără pâine, lapte și \"cafea\" proaspătă",
                    isCompleted = true,
                    createdAtMillis = 1_700_000_001_000L,
                ),
                TaskEntry(
                    date = LocalDate.of(2026, 12, 24),
                    rowIndex = 1,
                    text = "Plan sprint review",
                    isCompleted = false,
                    createdAtMillis = 1_700_000_002_000L,
                ),
                TaskEntry(
                    date = LocalDate.of(2026, 12, 27),
                    rowIndex = 0,
                    text = "Ship DryInk Settings",
                    isCompleted = true,
                    createdAtMillis = 1_700_000_003_000L,
                ),
            ),
            dayPages = listOf(
                DayPageRecord(LocalDate.of(2026, 12, 24), 6),
                DayPageRecord(LocalDate.of(2026, 12, 25), 4), // taskless custom page
            ),
            rowCountHistory = listOf(
                RowCountSettingEntry(LocalDate.of(2026, 12, 26), 10),
                RowCountSettingEntry(LocalDate.of(2026, 12, 27), 5),
            ),
        )

        val csv = CsvBackupCodec.encode(original)
        val decoded = CsvBackupCodec.decode(csv).getOrThrow()

        assertEquals(original, decoded)
    }

    @Test
    fun encodeAndDecode_emptyNotebook_succeeds() {
        val empty = NotebookBackup(emptyList(), emptyList(), emptyList())
        val csv = CsvBackupCodec.encode(empty)
        assertEquals("${CsvBackupCodec.HEADER}\n", csv)

        val decoded = CsvBackupCodec.decode(csv).getOrThrow()
        assertEquals(empty, decoded)
    }

    @Test
    fun decode_handlesUtf8BomCrlfAndSimpleCsvWithoutRecordType() {
        val simpleCsv = "\uFEFFdate,row_number,text,completed\r\n" +
            "2026-12-27,1,\"Write, test, repeat\",yes\r\n" +
            "2026-12-27,2,Read chapter 4,0\r\n"

        val decoded = CsvBackupCodec.decode(simpleCsv, defaultCreatedAtMillis = { 999L }).getOrThrow()
        assertEquals(2, decoded.tasks.size)
        assertEquals("Write, test, repeat", decoded.tasks[0].text)
        assertEquals(true, decoded.tasks[0].isCompleted)
        assertEquals(0, decoded.tasks[0].rowIndex)
        assertEquals(999L, decoded.tasks[0].createdAtMillis)
        assertEquals("Read chapter 4", decoded.tasks[1].text)
        assertEquals(false, decoded.tasks[1].isCompleted)
        assertEquals(1, decoded.tasks[1].rowIndex)
    }

    @Test
    fun decode_handlesQuotedMultilineTextAndDeduplicatesSameRow() {
        val csv = buildString {
            appendLine(CsvBackupCodec.HEADER)
            appendLine("task,2026-12-27,1,\"First line")
            appendLine("second line\",false,100,8")
            appendLine("task,2026-12-27,1,\"Updated task\",true,200,8")
        }

        val decoded = CsvBackupCodec.decode(csv).getOrThrow()
        assertEquals(1, decoded.tasks.size)
        assertEquals("Updated task", decoded.tasks[0].text)
        assertTrue(decoded.tasks[0].isCompleted)
    }

    @Test
    fun decode_rejectsMalformedAndInvalidInputsCleanly() {
        assertTrue(CsvBackupCodec.decode("").isFailure)
        assertTrue(CsvBackupCodec.decode("foo,bar\n1,2").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,not-a-date,1,Hi,false,1,8").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,2026-12-27,13,Hi,false,1,12").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,2026-12-27,0,Hi,false,1,8").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,2026-12-27,1,   ,false,1,8").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,2026-12-27,1,Hi,maybe,1,8").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\nunknown,2026-12-27,1,Hi,false,1,8").isFailure)
        assertTrue(CsvBackupCodec.decode("${CsvBackupCodec.HEADER}\ntask,2026-12-27,1,\"Unclosed quote,false,1,8").isFailure)
    }
}
