package com.denis.dryink.ui.notebook.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.denis.dryink.ui.notebook.NotebookRowUi
import com.denis.dryink.ui.theme.DryInkTheme

@Composable
fun NotebookTaskRow(
    row: NotebookRowUi,
    isReadOnly: Boolean,
    showEmptyHint: Boolean,
    onStartEditing: (Int) -> Unit,
    onDraftChange: (Int, String) -> Unit,
    onCommitRow: (Int) -> Unit,
    onToggleCompleted: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxWidth()) {
        when (row) {
            is NotebookRowUi.Locked -> {
                val textColor by animateColorAsState(
                    targetValue = if (row.isCompleted) colors.inkCompleted else colors.inkPrimary,
                    animationSpec = tween(durationMillis = 200),
                    label = "locked_row_ink_color",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .then(
                            if (!isReadOnly) {
                                Modifier.clickable(role = Role.Checkbox) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleCompleted(row.rowIndex)
                                }
                            } else {
                                Modifier
                            },
                        )
                        .semantics {
                            toggleableState = ToggleableState(row.isCompleted)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${row.rowIndex + 1}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        modifier = Modifier.width(24.dp),
                    )

                    Text(
                        text = row.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (row.isCompleted) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            },
                        ),
                        color = textColor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            is NotebookRowUi.Empty -> {
                val focusRequester = remember { FocusRequester() }
                val hasNonBlankDraft = row.draftText.trim().isNotEmpty()

                LaunchedEffect(row.isEditing) {
                    if (row.isEditing) {
                        focusRequester.requestFocus()
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .then(
                            if (!isReadOnly && !row.isEditing) {
                                Modifier.clickable { onStartEditing(row.rowIndex) }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${row.rowIndex + 1}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isEditing) colors.accentPrimary else colors.inkMuted.copy(alpha = 0.75f),
                        modifier = Modifier.width(24.dp),
                    )

                    if (!isReadOnly && row.isEditing) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (row.draftText.isEmpty()) {
                                Text(
                                    text = "Write & tap ✓ to dry ink…",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontStyle = FontStyle.Italic,
                                    ),
                                    color = colors.inkMuted.copy(alpha = 0.75f),
                                )
                            }
                            BasicTextField(
                                value = row.draftText,
                                onValueChange = { onDraftChange(row.rowIndex, it) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = colors.inkPrimary,
                                ),
                                cursorBrush = SolidColor(colors.accentPrimary),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (hasNonBlankDraft) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onCommitRow(row.rowIndex)
                                    },
                                ),
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }

                        if (hasNonBlankDraft) {
                            Spacer(modifier = Modifier.width(8.dp))
                            ConfirmInkButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCommitRow(row.rowIndex)
                                },
                            )
                        }
                    } else if (!isReadOnly && hasNonBlankDraft) {
                        // Unconfirmed draft preserved so user never loses text or locks accidentally
                        Text(
                            text = row.draftText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic,
                            ),
                            color = colors.accentPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ConfirmInkButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCommitRow(row.rowIndex)
                            },
                        )
                    } else {
                        // Clean empty ruled line
                        if (!isReadOnly && showEmptyHint) {
                            Text(
                                text = "Tap to write a task…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = colors.inkMuted.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colors.ruledLine,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp),
        )
    }
}

@Composable
private fun ConfirmInkButton(
    onClick: () -> Unit,
) {
    val colors = DryInkTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.accentPrimarySoft)
            .border(width = 1.dp, color = colors.accentPrimary.copy(alpha = 0.35f), shape = CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Confirm and lock task" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = colors.accentPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}
