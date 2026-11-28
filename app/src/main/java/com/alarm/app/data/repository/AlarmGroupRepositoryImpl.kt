package com.alarm.app.data.repository

import androidx.room.withTransaction
import com.alarm.app.data.db.AlarmDatabase
import com.alarm.app.data.db.AlarmGroupDao
import com.alarm.app.data.db.AlarmGroupEntity
import com.alarm.app.data.mapper.toDomain
import com.alarm.app.data.mapper.toEntity
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.domain.repository.AlarmGroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * [AlarmGroupRepository] implementation backed by Room.
 */
class AlarmGroupRepositoryImpl @Inject constructor(
    private val database: AlarmDatabase,
    private val alarmGroupDao: AlarmGroupDao
) : AlarmGroupRepository {

    override fun getAllGroups(): Flow<List<AlarmGroup>> {
        return alarmGroupDao.getAllGroups().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun createGroup(name: String): Long {
        val nextOrder = alarmGroupDao.getNextSortOrder()
        val entity = AlarmGroupEntity(
            name = name.trim(),
            sortOrder = nextOrder,
            isCollapsed = false,
            createdAt = System.currentTimeMillis()
        )
        return alarmGroupDao.insertGroup(entity)
    }

    override suspend fun renameGroup(id: Int, name: String) {
        alarmGroupDao.renameGroup(id, name.trim())
    }

    override suspend fun setCollapsed(id: Int, isCollapsed: Boolean) {
        alarmGroupDao.setCollapsed(id, isCollapsed)
    }

    override suspend fun deleteGroup(group: AlarmGroup) {
        database.withTransaction {
            database.alarmDao().clearGroupForAlarms(group.id)
            alarmGroupDao.deleteGroup(group.toEntity())
        }
    }
}
