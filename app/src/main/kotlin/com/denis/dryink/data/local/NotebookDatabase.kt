package com.denis.dryink.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DayPageEntity::class, TaskRowEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NotebookDatabase : RoomDatabase() {
    abstract fun notebookDao(): NotebookDao

    companion object {
        @Volatile
        private var instance: NotebookDatabase? = null

        fun getInstance(context: Context): NotebookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotebookDatabase::class.java,
                    "dryink_notebook.db",
                ).build().also { instance = it }
            }
    }
}
