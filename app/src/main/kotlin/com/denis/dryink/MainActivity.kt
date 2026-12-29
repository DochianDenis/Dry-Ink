package com.denis.dryink

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denis.dryink.ui.DryInkApp
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.settings.SettingsViewModel
import com.denis.dryink.ui.statistics.StatisticsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        val app = application as DryInkApplication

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
            )
        }
    }
}
