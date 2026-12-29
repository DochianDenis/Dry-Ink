package com.denis.dryink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.denis.dryink.domain.AppTheme

private val ClassicPaperColorScheme = lightColorScheme(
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
    appTheme: AppTheme = AppTheme.CLASSIC_PAPER,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (appTheme) {
        AppTheme.CLASSIC_PAPER -> ClassicPaperColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DryInkTypography,
        content = content,
    )
}
