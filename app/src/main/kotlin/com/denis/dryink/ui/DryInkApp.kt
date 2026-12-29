package com.denis.dryink.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.ui.components.DryInkIcons
import com.denis.dryink.ui.notebook.NotebookRoute
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.settings.SettingsRoute
import com.denis.dryink.ui.settings.SettingsViewModel
import com.denis.dryink.ui.statistics.StatisticsRoute
import com.denis.dryink.ui.statistics.StatisticsViewModel
import com.denis.dryink.ui.theme.DryInkTheme

enum class AppTab(val label: String) {
    NOTEBOOK("Notebook"),
    STATISTICS("Statistics"),
    SETTINGS("Settings"),
}

@Composable
fun DryInkApp(
    notebookViewModel: NotebookViewModel,
    statisticsViewModel: StatisticsViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    onThemeChanged: (AppTheme) -> Unit = {},
) {
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(AppTab.NOTEBOOK) }
    val context = LocalContext.current

    LaunchedEffect(settingsState.selectedTheme) {
        onThemeChanged(settingsState.selectedTheme)
    }

    // Keep date-dependent screens in sync when midnight passes or system date/timezone changes.
    DisposableEffect(context, notebookViewModel, statisticsViewModel) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                notebookViewModel.refreshToday()
                statisticsViewModel.refreshToday()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    DryInkTheme(appTheme = settingsState.selectedTheme) {
        val colors = DryInkTheme.colors
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = colors.coverDesk,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                DryInkBottomTabBar(
                    activeTab = activeTab,
                    onSelectTab = { newTab ->
                        if (newTab != activeTab) {
                            if (activeTab == AppTab.NOTEBOOK) {
                                notebookViewModel.stopEditing()
                            }
                            when (newTab) {
                                AppTab.NOTEBOOK -> notebookViewModel.refreshToday()
                                AppTab.STATISTICS -> statisticsViewModel.refreshToday()
                                AppTab.SETTINGS -> Unit
                            }
                            activeTab = newTab
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            ) {
                when (activeTab) {
                    AppTab.NOTEBOOK -> NotebookRoute(
                        viewModel = notebookViewModel,
                        applySystemInsets = false,
                    )

                    AppTab.STATISTICS -> StatisticsRoute(
                        viewModel = statisticsViewModel,
                        applySystemInsets = false,
                    )

                    AppTab.SETTINGS -> SettingsRoute(
                        viewModel = settingsViewModel,
                        onDefaultRowCountChanged = notebookViewModel::onDefaultRowCountChanged,
                        onHistoryMutated = notebookViewModel::clearTransientState,
                        applySystemInsets = false,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DryInkBottomTabBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.coverDesk)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 8.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.bottomBarSurface,
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            border = BorderStroke(1.dp, colors.paperBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TabItem(
                    label = AppTab.NOTEBOOK.label,
                    icon = DryInkIcons.Notebook,
                    isSelected = activeTab == AppTab.NOTEBOOK,
                    onClick = { onSelectTab(AppTab.NOTEBOOK) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    label = AppTab.STATISTICS.label,
                    icon = DryInkIcons.Statistics,
                    isSelected = activeTab == AppTab.STATISTICS,
                    onClick = { onSelectTab(AppTab.STATISTICS) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    label = AppTab.SETTINGS.label,
                    icon = Icons.Rounded.Settings,
                    isSelected = activeTab == AppTab.SETTINGS,
                    onClick = { onSelectTab(AppTab.SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    val bgColor = if (isSelected) colors.accentPrimarySoft else Color.Transparent
    val contentColor = if (isSelected) colors.accentPrimary else colors.inkMuted

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
