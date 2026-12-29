package com.denis.dryink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.denis.dryink.domain.AppTheme

val LocalDryInkColors = staticCompositionLocalOf { ClassicPaperColors }

object DryInkTheme {
    val colors: DryInkColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDryInkColors.current
}

private fun DryInkColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accentPrimary,
        onPrimary = onAccentPrimary,
        primaryContainer = accentPrimarySoft,
        onPrimaryContainer = accentPrimary,
        secondary = accentSecondary,
        onSecondary = onAccentPrimary,
        secondaryContainer = accentSecondarySoft,
        onSecondaryContainer = accentSecondary,
        background = coverDesk,
        onBackground = inkPrimary,
        surface = paperSurface,
        onSurface = inkPrimary,
        surfaceVariant = cardTint,
        onSurfaceVariant = inkSecondary,
        outline = paperBorder,
        outlineVariant = ruledLine,
    )
} else {
    lightColorScheme(
        primary = accentPrimary,
        onPrimary = onAccentPrimary,
        primaryContainer = accentPrimarySoft,
        onPrimaryContainer = accentPrimary,
        secondary = accentSecondary,
        onSecondary = onAccentPrimary,
        secondaryContainer = accentSecondarySoft,
        onSecondaryContainer = accentSecondary,
        background = coverDesk,
        onBackground = inkPrimary,
        surface = paperSurface,
        onSurface = inkPrimary,
        surfaceVariant = cardTint,
        onSurfaceVariant = inkSecondary,
        outline = paperBorder,
        outlineVariant = ruledLine,
    )
}

@Composable
fun DryInkTheme(
    appTheme: AppTheme = AppTheme.CLASSIC_PAPER,
    content: @Composable () -> Unit,
) {
    val palette = dryInkColorsFor(appTheme)
    val colorScheme = palette.toMaterialColorScheme()

    CompositionLocalProvider(LocalDryInkColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DryInkTypography,
            content = content,
        )
    }
}

@Composable
fun SyncDialogSystemBars(isDark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }
}
