package com.denis.dryink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DryInkColorScheme = lightColorScheme(
    primary = InkBlueAccent,
    onPrimary = PaperCream,
    primaryContainer = InkBlueSoft,
    onPrimaryContainer = InkBlueAccent,
    secondary = BookmarkBurgundy,
    onSecondary = PaperCream,
    secondaryContainer = BookmarkBurgundySoft,
    onSecondaryContainer = BookmarkBurgundy,
    background = CoverDesk,
    onBackground = InkPrimary,
    surface = PaperCream,
    onSurface = InkPrimary,
    surfaceVariant = ArchiveTint,
    onSurfaceVariant = InkSecondary,
    outline = PaperBorder,
    outlineVariant = RuledLine,
)

@Composable
fun DryInkTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DryInkColorScheme,
        typography = DryInkTypography,
        content = content,
    )
}
