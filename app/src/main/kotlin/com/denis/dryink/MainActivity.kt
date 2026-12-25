package com.denis.dryink

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denis.dryink.ui.notebook.NotebookRoute
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.theme.DryInkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        val app = application as DryInkApplication

        setContent {
            DryInkTheme {
                val viewModel: NotebookViewModel = viewModel(
                    factory = NotebookViewModel.factory(app.repository),
                )
                NotebookRoute(viewModel = viewModel)
            }
        }
    }
}
