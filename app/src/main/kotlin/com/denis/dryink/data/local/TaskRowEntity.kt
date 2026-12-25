package com.denis.dryink.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_rows",
    indices = [Index(value = ["dateEpochDay", "rowIndex"], unique = true)],
)
data class TaskRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val rowIndex: Int,
    val text: String,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long,
)
