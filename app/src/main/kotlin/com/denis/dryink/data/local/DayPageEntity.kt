package com.denis.dryink.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_pages")
data class DayPageEntity(
    @PrimaryKey val dateEpochDay: Long,
    val rowCount: Int,
)
