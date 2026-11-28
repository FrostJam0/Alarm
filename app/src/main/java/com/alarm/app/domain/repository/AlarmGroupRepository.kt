package com.alarm.app.domain.repository

import com.alarm.app.domain.model.AlarmGroup
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for managing [AlarmGroup] entities.
 */
interface AlarmGroupRepository {
    fun getAllGroups(): Flow<List<AlarmGroup>>

    suspend fun createGroup(name: String): Long

    suspend fun renameGroup(id: Int, name: String)

    suspend fun setCollapsed(id: Int, isCollapsed: Boolean)

    suspend fun deleteGroup(group: AlarmGroup)
}
