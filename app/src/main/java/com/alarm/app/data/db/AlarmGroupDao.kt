package com.alarm.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for managing [AlarmGroupEntity] records.
 */
@Dao
interface AlarmGroupDao {

    @Query("SELECT * FROM alarm_groups ORDER BY sort_order ASC, id ASC")
    fun getAllGroups(): Flow<List<AlarmGroupEntity>>

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM alarm_groups")
    suspend fun getNextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: AlarmGroupEntity): Long

    @Query("UPDATE alarm_groups SET name = :name WHERE id = :id")
    suspend fun renameGroup(id: Int, name: String)

    @Query("UPDATE alarm_groups SET is_collapsed = :isCollapsed WHERE id = :id")
    suspend fun setCollapsed(id: Int, isCollapsed: Boolean)

    @Delete
    suspend fun deleteGroup(group: AlarmGroupEntity)
}
