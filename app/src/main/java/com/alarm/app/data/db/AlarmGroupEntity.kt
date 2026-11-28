package com.alarm.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing an alarm group in the `alarm_groups` table.
 */
@Entity(
    tableName = "alarm_groups",
    indices = [
        Index(value = ["sort_order"])
    ]
)
data class AlarmGroupEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,

    @ColumnInfo(name = "is_collapsed")
    val isCollapsed: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
