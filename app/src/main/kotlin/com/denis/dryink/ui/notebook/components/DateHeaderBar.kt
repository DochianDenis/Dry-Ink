package com.denis.dryink.ui.notebook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.denis.dryink.ui.theme.ArchiveTint
import com.denis.dryink.ui.theme.BookmarkBurgundy
import com.denis.dryink.ui.theme.BookmarkBurgundySoft
import com.denis.dryink.ui.theme.HeaderDoubleRule
import com.denis.dryink.ui.theme.InkBlueAccent
import com.denis.dryink.ui.theme.InkBlueSoft
import com.denis.dryink.ui.theme.InkMuted
import com.denis.dryink.ui.theme.InkPrimary
import com.denis.dryink.ui.theme.InkSecondary
import com.denis.dryink.ui.theme.RuledLine
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateHeadlineFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@Composable
fun DateHeaderBar(
    selectedDate: LocalDate,
    today: LocalDate,
    isReadOnly: Boolean,
    completedCount: Int,
    totalWrittenCount: Int,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isToday = selectedDate == today
    val isFuture = selectedDate.isAfter(today)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left cell: Previous day
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clickable(
                        role = Role.Button,
                        onClick = onPreviousDay,
                    )
                    .semantics { contentDescription = "Previous day" }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = InkPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }

            VerticalDivider(
                thickness = 1.dp,
                color = RuledLine,
                modifier = Modifier.padding(vertical = 10.dp),
            )

            // Center cell: Date (tap to open calendar)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        role = Role.Button,
                        onClick = onOpenCalendar,
                    )
                    .semantics { contentDescription = "Open calendar" }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = selectedDate.format(DateHeadlineFormatter),
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = selectedDate.year.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                    )

                    when {
                        isToday -> StatusChip(
                            label = "Today",
                            background = BookmarkBurgundySoft,
                            contentColor = BookmarkBurgundy,
                        )
                        isReadOnly -> StatusChip(
                            label = "Archive",
                            background = ArchiveTint,
                            contentColor = InkSecondary,
                            showLock = true,
                        )
                        isFuture -> StatusChip(
                            label = "Planned",
                            background = InkBlueSoft,
                            contentColor = InkBlueAccent,
                        )
                    }
                }
            }

            VerticalDivider(
                thickness = 1.dp,
                color = RuledLine,
                modifier = Modifier.padding(vertical = 10.dp),
            )

            // Right cell: Next day
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clickable(
                        role = Role.Button,
                        onClick = onNextDay,
                    )
                    .semantics { contentDescription = "Next day" }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = InkPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Classic double ruled header separator
        HorizontalDivider(thickness = 1.dp, color = HeaderDoubleRule)
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(thickness = 0.75.dp, color = RuledLine)

        // Quiet sub-header bar: task progress + quick Jump to Today
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val summaryText = when {
                totalWrittenCount == 0 && isReadOnly -> "Empty page"
                totalWrittenCount == 0 -> "DryInk"
                else -> "$completedCount / $totalWrittenCount done"
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontStyle = if (totalWrittenCount == 0) FontStyle.Italic else FontStyle.Normal,
                ),
                color = InkMuted,
            )

            if (!isToday) {
                Text(
                    text = "Back to Today",
                    style = MaterialTheme.typography.labelMedium,
                    color = BookmarkBurgundy,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BookmarkBurgundySoft)
                        .clickable(role = Role.Button, onClick = onJumpToToday)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = RuledLine)
    }
}

@Composable
private fun StatusChip(
    label: String,
    background: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    showLock: Boolean = false,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (showLock) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(10.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}
