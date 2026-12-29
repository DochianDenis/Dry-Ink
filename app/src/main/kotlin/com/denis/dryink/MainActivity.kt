package com.denis.dryink

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.ui.DryInkApp
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.settings.SettingsViewModel
import com.denis.dryink.ui.statistics.StatisticsViewModel
import com.denis.dryink.ui.theme.dryInkColorsFor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as DryInkApplication
        applySystemBars(app.themePreferences.getTheme())

        setContent {
            val notebookViewModel: NotebookViewModel = viewModel(
                factory = NotebookViewModel.factory(app.repository),
            )
            val statisticsViewModel: StatisticsViewModel = viewModel(
                factory = StatisticsViewModel.factory(app.repository),
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    repository = app.repository,
                    themePreferences = app.themePreferences,
                ),
            )
            DryInkApp(
                notebookViewModel = notebookViewModel,
                statisticsViewModel = statisticsViewModel,
                settingsViewModel = settingsViewModel,
                onThemeChanged = ::applySystemBars,
            )
        }
    }

    private fun applySystemBars(theme: AppTheme) {
        val palette = dryInkColorsFor(theme)
        val systemBarStyle = if (palette.isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle,
            navigationBarStyle = systemBarStyle,
        )
        window.setBackgroundDrawable(ColorDrawable(palette.coverDesk.toArgb()))
    }
}
