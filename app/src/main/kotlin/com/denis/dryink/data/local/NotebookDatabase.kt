package com.denis.dryink.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DayPageEntity::class, TaskRowEntity::class, RowCountHistoryEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class NotebookDatabase : RoomDatabase() {
    abstract fun notebookDao(): NotebookDao

    companion object {
        @Volatile
        private var instance: NotebookDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `row_count_history` (
                        `effectiveFromEpochDay` INTEGER NOT NULL,
                        `rowCount` INTEGER NOT NULL,
                        PRIMARY KEY(`effectiveFromEpochDay`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): NotebookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotebookDatabase::class.java,
                    "dryink_notebook.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
