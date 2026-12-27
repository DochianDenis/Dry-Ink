package com.denis.dryink.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * RFC 4180 CSV encoder and decoder for DryInk notebook backups.
 *
 * Full schema:
 * `record_type,date,row_number,text,completed,created_at,page_rows`
 *
 * Supported `record_type` values:
 * - `task`: a locked task row (1-based `row_number` in 1..12)
 * - `page`: an explicit per-day row count without tasks
 * - `setting`: a date-effective default row count history entry
 *
 * Also accepts simplified CSV files omitting `record_type` (treated as `task` rows).
 */
object CsvBackupCodec {

    private const val COL_RECORD_TYPE = "record_type"
    private const val COL_DATE = "date"
    private const val COL_ROW_NUMBER = "row_number"
    private const val COL_TEXT = "text"
    private const val COL_COMPLETED = "completed"
    private const val COL_CREATED_AT = "created_at"
    private const val COL_PAGE_ROWS = "page_rows"

    private const val TYPE_TASK = "task"
    private const val TYPE_PAGE = "page"
    private const val TYPE_SETTING = "setting"

    val HEADER: String = listOf(
        COL_RECORD_TYPE,
        COL_DATE,
        COL_ROW_NUMBER,
        COL_TEXT,
        COL_COMPLETED,
        COL_CREATED_AT,
        COL_PAGE_ROWS,
    ).joinToString(",")

    fun encode(backup: NotebookBackup): String {
        val sb = StringBuilder()
        sb.append(HEADER).append('\n')

        val dayPagesByDate = backup.dayPages.associate { it.date to NotebookRules.clampRowCount(it.rowCount) }
        val sortedTasks = backup.tasks.sortedWith(compareBy<TaskEntry> { it.date }.thenBy { it.rowIndex })
        val datesWithTasks = mutableSetOf<LocalDate>()

        for (task in sortedTasks) {
            datesWithTasks += task.date
            val pageRows = dayPagesByDate[task.date]?.toString().orEmpty()
            sb.append(
                listOf(
                    TYPE_TASK,
                    task.date.toString(),
                    (task.rowIndex + 1).toString(),
                    escapeField(task.text),
                    task.isCompleted.toString(),
                    task.createdAtMillis.toString(),
                    pageRows,
                ).joinToString(","),
            ).append('\n')
        }

        val tasklessPages = backup.dayPages
            .filter { it.date !in datesWithTasks }
            .sortedBy { it.date }
        for (page in tasklessPages) {
            sb.append(
                listOf(
                    TYPE_PAGE,
                    page.date.toString(),
                    "",
                    "",
                    "",
                    "",
                    NotebookRules.clampRowCount(page.rowCount).toString(),
                ).joinToString(","),
            ).append('\n')
        }

        val sortedSettings = backup.rowCountHistory.sortedBy { it.effectiveFromDate }
        for (entry in sortedSettings) {
            sb.append(
                listOf(
                    TYPE_SETTING,
                    entry.effectiveFromDate.toString(),
                    "",
                    "",
                    "",
                    "",
                    NotebookRules.clampRowCount(entry.rowCount).toString(),
                ).joinToString(","),
            ).append('\n')
        }

        return sb.toString()
    }

    fun decode(
        rawCsv: String,
        defaultCreatedAtMillis: () -> Long = System::currentTimeMillis,
    ): Result<NotebookBackup> {
        val cleaned = rawCsv.removePrefix("\uFEFF")
        val parsedRows = parseRecords(cleaned).getOrElse { return Result.failure(it) }
            .filter { row -> row.any { it.isNotBlank() } }

        if (parsedRows.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected CSV file is empty."))
        }

        val headerRow = parsedRows.first()
        val columnIndex = headerRow
            .mapIndexed { idx, name -> name.trim().lowercase() to idx }
            .toMap()

        val dateCol = columnIndex[COL_DATE]
            ?: return Result.failure(
                IllegalArgumentException("Invalid backup format: missing required 'date' column."),
            )
        val typeCol = columnIndex[COL_RECORD_TYPE]
        val rowNumCol = columnIndex[COL_ROW_NUMBER]
        val textCol = columnIndex[COL_TEXT]
        val completedCol = columnIndex[COL_COMPLETED]
        val createdAtCol = columnIndex[COL_CREATED_AT]
        val pageRowsCol = columnIndex[COL_PAGE_ROWS]

        if (typeCol == null && (rowNumCol == null || textCol == null)) {
            return Result.failure(
                IllegalArgumentException(
                    "Invalid backup format: expected DryInk CSV columns (date, row_number, text).",
                ),
            )
        }

        val tasksByKey = LinkedHashMap<Pair<LocalDate, Int>, TaskEntry>()
        val dayPagesByDate = LinkedHashMap<LocalDate, Int>()
        val settingsByDate = LinkedHashMap<LocalDate, Int>()

        for (i in 1 until parsedRows.size) {
            val lineNumber = i + 1
            val fields = parsedRows[i]

            fun fieldAt(col: Int?): String =
                if (col != null && col in fields.indices) fields[col] else ""

            val recordType = fieldAt(typeCol).trim().lowercase().ifEmpty { TYPE_TASK }
            val dateStr = fieldAt(dateCol).trim()
            val date = try {
                LocalDate.parse(dateStr)
            } catch (_: DateTimeParseException) {
                return Result.failure(
                    IllegalArgumentException("Line $lineNumber: invalid date '$dateStr' (expected YYYY-MM-DD)."),
                )
            }

            when (recordType) {
                TYPE_TASK -> {
                    val rowNumRaw = fieldAt(rowNumCol).trim()
                    val rowNumber = rowNumRaw.toIntOrNull()
                        ?: return Result.failure(
                            IllegalArgumentException("Line $lineNumber: invalid row_number '$rowNumRaw'."),
                        )
                    if (rowNumber !in 1..NotebookRules.MAX_ROWS) {
                        return Result.failure(
                            IllegalArgumentException(
                                "Line $lineNumber: row_number $rowNumber must be between 1 and ${NotebookRules.MAX_ROWS}.",
                            ),
                        )
                    }
                    val rowIndex = rowNumber - 1

                    val normalizedText = NotebookRules.normalizeTaskText(fieldAt(textCol).replace("\n", " "))
                        ?: return Result.failure(
                            IllegalArgumentException("Line $lineNumber: task text cannot be empty."),
                        )

                    val completedRaw = fieldAt(completedCol).trim().lowercase()
                    val isCompleted = when (completedRaw) {
                        "", "false", "0", "no" -> false
                        "true", "1", "yes" -> true
                        else -> return Result.failure(
                            IllegalArgumentException("Line $lineNumber: invalid completed value '$completedRaw'."),
                        )
                    }

                    val createdAtRaw = fieldAt(createdAtCol).trim()
                    val createdAt = if (createdAtRaw.isEmpty()) {
                        defaultCreatedAtMillis()
                    } else {
                        createdAtRaw.toLongOrNull() ?: return Result.failure(
                            IllegalArgumentException("Line $lineNumber: invalid created_at value '$createdAtRaw'."),
                        )
                    }

                    val pageRowsRaw = fieldAt(pageRowsCol).trim()
                    if (pageRowsRaw.isNotEmpty()) {
                        val pageRows = pageRowsRaw.toIntOrNull()
                            ?: return Result.failure(
                                IllegalArgumentException("Line $lineNumber: invalid page_rows '$pageRowsRaw'."),
                            )
                        val clamped = NotebookRules.clampRowCount(pageRows)
                        dayPagesByDate[date] = maxOf(dayPagesByDate[date] ?: clamped, clamped)
                    }

                    tasksByKey[date to rowIndex] = TaskEntry(
                        date = date,
                        rowIndex = rowIndex,
                        text = normalizedText,
                        isCompleted = isCompleted,
                        createdAtMillis = createdAt,
                    )
                }

                TYPE_PAGE -> {
                    val pageRowsRaw = fieldAt(pageRowsCol).trim()
                    val pageRows = pageRowsRaw.toIntOrNull()
                        ?: return Result.failure(
                            IllegalArgumentException("Line $lineNumber: invalid page_rows '$pageRowsRaw'."),
                        )
                    val clamped = NotebookRules.clampRowCount(pageRows)
                    dayPagesByDate[date] = maxOf(dayPagesByDate[date] ?: clamped, clamped)
                }

                TYPE_SETTING -> {
                    val pageRowsRaw = fieldAt(pageRowsCol).trim()
                    val pageRows = pageRowsRaw.toIntOrNull()
                        ?: return Result.failure(
                            IllegalArgumentException("Line $lineNumber: invalid setting page_rows '$pageRowsRaw'."),
                        )
                    settingsByDate[date] = NotebookRules.clampRowCount(pageRows)
                }

                else -> {
                    return Result.failure(
                        IllegalArgumentException("Line $lineNumber: unknown record_type '$recordType'."),
                    )
                }
            }
        }

        // Ensure any explicit dayPage rowCount is large enough for all tasks on that day
        val maxTaskRowByDate = tasksByKey.values
            .groupBy { it.date }
            .mapValues { (_, list) -> (list.maxOfOrNull { it.rowIndex } ?: -1) + 1 }

        for ((date, requiredRows) in maxTaskRowByDate) {
            val existing = dayPagesByDate[date]
            if (existing != null) {
                dayPagesByDate[date] = NotebookRules.clampRowCount(maxOf(existing, requiredRows))
            }
        }

        return Result.success(
            NotebookBackup(
                tasks = tasksByKey.values.sortedWith(compareBy<TaskEntry> { it.date }.thenBy { it.rowIndex }),
                dayPages = dayPagesByDate.entries
                    .sortedBy { it.key }
                    .map { DayPageRecord(date = it.key, rowCount = it.value) },
                rowCountHistory = settingsByDate.entries
                    .sortedBy { it.key }
                    .map { RowCountSettingEntry(effectiveFromDate = it.key, rowCount = it.value) },
            ),
        )
    }

    private fun escapeField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun parseRecords(input: String): Result<List<List<String>>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()

        var inQuotes = false
        var fieldStart = true
        var closedQuote = false
        var i = 0
        val n = input.length

        while (i < n) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < n && input[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        closedQuote = true
                        i++
                    }
                } else {
                    field.append(c)
                    i++
                }
            } else {
                when (c) {
                    '"' -> {
                        if (fieldStart) {
                            inQuotes = true
                            fieldStart = false
                            closedQuote = false
                            i++
                        } else {
                            return Result.failure(
                                IllegalArgumentException("Malformed CSV: unexpected quote inside unquoted field."),
                            )
                        }
                    }

                    ',' -> {
                        currentRow += field.toString()
                        field.clear()
                        fieldStart = true
                        closedQuote = false
                        i++
                    }

                    '\r' -> {
                        currentRow += field.toString()
                        field.clear()
                        records += currentRow.toList()
                        currentRow.clear()
                        fieldStart = true
                        closedQuote = false
                        i += if (i + 1 < n && input[i + 1] == '\n') 2 else 1
                    }

                    '\n' -> {
                        currentRow += field.toString()
                        field.clear()
                        records += currentRow.toList()
                        currentRow.clear()
                        fieldStart = true
                        closedQuote = false
                        i++
                    }

                    else -> {
                        if (closedQuote) {
                            if (c == ' ' || c == '\t') {
                                i++
                            } else {
                                return Result.failure(
                                    IllegalArgumentException("Malformed CSV: unexpected character after closing quote."),
                                )
                            }
                        } else {
                            field.append(c)
                            fieldStart = false
                            i++
                        }
                    }
                }
            }
        }

        if (inQuotes) {
            return Result.failure(IllegalArgumentException("Malformed CSV: unclosed quoted field."))
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            records += currentRow.toList()
        }

        return Result.success(records)
    }
}
