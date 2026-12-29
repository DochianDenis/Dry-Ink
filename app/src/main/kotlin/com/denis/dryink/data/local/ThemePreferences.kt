package com.denis.dryink.data.local

import android.content.Context
import androidx.core.content.edit
import com.denis.dryink.domain.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ThemePreferences {
    fun observeTheme(): Flow<AppTheme>
    fun getTheme(): AppTheme
    fun setTheme(theme: AppTheme)
}

class SharedPreferencesThemePreferences(
    context: Context,
) : ThemePreferences {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val themeFlow = MutableStateFlow(readStoredTheme())

    override fun observeTheme(): Flow<AppTheme> = themeFlow.asStateFlow()

    override fun getTheme(): AppTheme = themeFlow.value

    override fun setTheme(theme: AppTheme) {
        prefs.edit { putString(KEY_THEME_ID, theme.id) }
        themeFlow.value = theme
    }

    private fun readStoredTheme(): AppTheme =
        AppTheme.fromId(prefs.getString(KEY_THEME_ID, null))

    private companion object {
        const val PREFS_NAME = "dryink_settings"
        const val KEY_THEME_ID = "selected_theme_id"
    }
}
