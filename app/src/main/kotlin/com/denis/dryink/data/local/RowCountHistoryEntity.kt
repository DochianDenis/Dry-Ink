package com.denis.dryink.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Records when the user changed the default daily row count.
 * A setting entry at [effectiveFromEpochDay] applies to that day and all subsequent days
 * until a newer entry takes effect, leaving all past days completely untouched.
 */
@Entity(tableName = "row_count_history")
data class RowCountHistoryEntity(
    @PrimaryKey val effectiveFromEpochDay: Long,
    val rowCount: Int,
)
