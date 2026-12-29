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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.denis.dryink.ui.theme.DryInkTheme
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
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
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
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }

            VerticalDivider(
                thickness = 1.dp,
                color = colors.ruledLine,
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
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = colors.inkMuted,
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
                        color = colors.inkMuted,
                    )

                    when {
                        isToday -> StatusChip(
                            label = "Today",
                            background = colors.accentSecondarySoft,
                            contentColor = colors.accentSecondary,
                        )
                        isReadOnly -> StatusChip(
                            label = "Archive",
                            background = colors.cardTint,
                            contentColor = colors.inkSecondary,
                            showLock = true,
                        )
                        isFuture -> StatusChip(
                            label = "Planned",
                            background = colors.accentPrimarySoft,
                            contentColor = colors.accentPrimary,
                        )
                    }
                }
            }

            VerticalDivider(
                thickness = 1.dp,
                color = colors.ruledLine,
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
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Classic double ruled header separator
        HorizontalDivider(thickness = 1.dp, color = colors.headerDoubleRule)
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(thickness = 0.75.dp, color = colors.ruledLine)

        // Quiet sub-header bar: task progress or Empty Page
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val summaryText = if (totalWrittenCount == 0) {
                "Empty Page"
            } else {
                "$completedCount / $totalWrittenCount done"
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontStyle = if (totalWrittenCount == 0) FontStyle.Italic else FontStyle.Normal,
                ),
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.ruledLine)
    }
}

@Composable
private fun StatusChip(
    label: String,
    background: Color,
    contentColor: Color,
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
