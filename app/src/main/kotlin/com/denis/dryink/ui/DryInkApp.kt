package com.denis.dryink.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denis.dryink.ui.components.DryInkIcons
import com.denis.dryink.ui.notebook.NotebookRoute
import com.denis.dryink.ui.notebook.NotebookViewModel
import com.denis.dryink.ui.settings.SettingsRoute
import com.denis.dryink.ui.settings.SettingsViewModel
import com.denis.dryink.ui.theme.CoverDesk
import com.denis.dryink.ui.theme.DryInkTheme
import com.denis.dryink.ui.theme.InkBlueAccent
import com.denis.dryink.ui.theme.InkBlueSoft
import com.denis.dryink.ui.theme.InkMuted
import com.denis.dryink.ui.theme.PaperBorder
import com.denis.dryink.ui.theme.PaperCream

enum class AppTab(val label: String) {
    NOTEBOOK("Notebook"),
    SETTINGS("Settings"),
}

@Composable
fun DryInkApp(
    notebookViewModel: NotebookViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(AppTab.NOTEBOOK) }

    DryInkTheme(appTheme = settingsState.selectedTheme) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = CoverDesk,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                DryInkBottomTabBar(
                    activeTab = activeTab,
                    onSelectTab = { newTab ->
                        if (newTab != activeTab) {
                            if (activeTab == AppTab.NOTEBOOK) {
                                notebookViewModel.stopEditing()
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
private fun DryInkBottomTabBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CoverDesk)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = PaperCream,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, PaperBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
    val bgColor = if (isSelected) InkBlueSoft else Color.Transparent
    val contentColor = if (isSelected) InkBlueAccent else InkMuted

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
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
        )
    }
}
