package com.denis.dryink.ui.notebook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.denis.dryink.domain.CalendarDaySummary
import com.denis.dryink.ui.theme.DryInkTheme
import com.denis.dryink.ui.theme.SyncDialogSystemBars
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MonthTitleFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

private val WeekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookCalendarSheet(
    calendarMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    monthSummaries: Map<LocalDate, CalendarDaySummary>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DryInkTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheetSurface,
        contentColor = colors.inkPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colors.inkMuted.copy(alpha = 0.45f),
            )
        },
    ) {
        SyncDialogSystemBars(isDark = colors.isDark)
        NotebookCalendarContent(
            calendarMonth = calendarMonth,
            selectedDate = selectedDate,
            today = today,
            monthSummaries = monthSummaries,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onSelectDate = onSelectDate,
            onJumpToToday = onJumpToToday,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        )
    }
}

@Composable
fun NotebookCalendarContent(
    calendarMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    monthSummaries: Map<LocalDate, CalendarDaySummary>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors

    Column(
        modifier = modifier.padding(horizontal = 20.dp),
    ) {
        // Month Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = colors.inkPrimary,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = calendarMonth.format(MonthTitleFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                )
                if (calendarMonth != YearMonth.from(today) || selectedDate != today) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Jump to Today",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.accentSecondarySoft)
                            .clickable(role = Role.Button, onClick = onJumpToToday)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            IconButton(onClick = onNextMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = colors.inkPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(thickness = 1.dp, color = colors.headerDoubleRule)
        Spacer(modifier = Modifier.height(12.dp))

        // Weekday headings (Mon..Sun)
        Row(modifier = Modifier.fillMaxWidth()) {
            WeekdayLabels.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Month day cells
        val firstOfMonth = calendarMonth.atDay(1)
        val leadingEmptySlots = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        val totalDays = calendarMonth.lengthOfMonth()
        val totalCells = ((leadingEmptySlots + totalDays + 6) / 7) * 7
        val weeks = totalCells / 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = week * 7 + col
                        val dayNumber = cellIndex - leadingEmptySlots + 1
                        if (dayNumber in 1..totalDays) {
                            val date = calendarMonth.atDay(dayNumber)
                            CalendarDayCell(
                                date = date,
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                isPast = date.isBefore(today),
                                summary = monthSummaries[date],
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = colors.ruledLine)
        Spacer(modifier = Modifier.height(10.dp))

        // Subtle legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = colors.inkPrimary, label = "Tasks")
            LegendDot(color = colors.completedAccent, label = "All done")
            LegendRing(color = colors.accentSecondary, label = "Today")
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    isPast: Boolean,
    summary: CalendarDaySummary?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    val bgColor = when {
        isSelected -> colors.accentPrimary
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> colors.onAccentPrimary
        isToday -> colors.accentSecondary
        isPast -> colors.inkSecondary
        else -> colors.inkPrimary
    }

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(width = 1.25.dp, color = colors.accentSecondary, shape = CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = textColor,
        )

        Spacer(modifier = Modifier.height(2.dp))

        val dotColor = when {
            summary == null || !summary.hasTasks -> Color.Transparent
            isSelected -> colors.onAccentPrimary
            summary.allCompleted -> colors.completedAccent
            else -> colors.inkPrimary
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = DryInkTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkMuted,
        )
    }
}

@Composable
private fun LegendRing(color: Color, label: String) {
    val colors = DryInkTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .border(width = 1.25.dp, color = color, shape = CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkMuted,
        )
    }
}
