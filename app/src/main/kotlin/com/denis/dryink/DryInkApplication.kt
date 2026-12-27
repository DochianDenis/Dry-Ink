package com.denis.dryink

import android.app.Application
import com.denis.dryink.data.local.NotebookDatabase
import com.denis.dryink.data.local.SharedPreferencesThemePreferences
import com.denis.dryink.data.local.ThemePreferences
import com.denis.dryink.data.repository.NotebookRepository
import com.denis.dryink.data.repository.RoomNotebookRepository

class DryInkApplication : Application() {
    val database: NotebookDatabase by lazy {
        NotebookDatabase.getInstance(this)
    }

    val repository: NotebookRepository by lazy {
        RoomNotebookRepository(database.notebookDao())
    }

    val themePreferences: ThemePreferences by lazy {
        SharedPreferencesThemePreferences(this)
    }
}
