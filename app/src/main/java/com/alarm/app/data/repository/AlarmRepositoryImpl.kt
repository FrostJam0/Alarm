package com.alarm.app.data.repository

import androidx.room.withTransaction
import com.alarm.app.data.db.AlarmDao
import com.alarm.app.data.db.AlarmDatabase
import com.alarm.app.data.mapper.toDomain
import com.alarm.app.data.mapper.toEntity
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.repository.AlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Implementation of the [AlarmRepository] interface.
 * Coordinates data operations for alarms between the data source (DAO) and the domain layer.
 */
class AlarmRepositoryImpl @Inject constructor(
    private val database: AlarmDatabase,
    private val alarmDao: AlarmDao
) : AlarmRepository {

    override fun getAllAlarms(): Flow<List<Alarm>> {
        return alarmDao.getAllAlarms().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAlarmById(id: Int): Alarm? {
        return alarmDao.getAlarmById(id)?.toDomain()
    }

    override suspend fun getEnabledAlarms(): List<Alarm> {
        return alarmDao.getEnabledAlarms().map { it.toDomain() }
    }

    override suspend fun createAlarm(alarm: Alarm): Long {
        return alarmDao.insertAlarm(alarm.toEntity())
    }

    override suspend fun updateAlarm(alarm: Alarm) {
        alarmDao.updateAlarm(alarm.toEntity())
    }

    override suspend fun deleteAlarm(alarm: Alarm) {
        alarmDao.deleteAlarm(alarm.toEntity())
    }

    override suspend fun setAlarmEnabled(id: Int, isEnabled: Boolean, updatedAt: Long) {
        alarmDao.setEnabled(id, isEnabled, updatedAt)
    }

    override suspend fun setAlarmsEnabled(ids: List<Int>, isEnabled: Boolean, updatedAt: Long) {
        if (ids.isEmpty()) return
        alarmDao.setEnabledBatch(ids, isEnabled, updatedAt)
    }

    override suspend fun getNextSortOrder(): Int {
        return alarmDao.getNextSortOrder()
    }

    override suspend fun updateAlarmOrders(orderedIds: List<Int>, groupId: Int?, updatedAt: Long) {
        if (orderedIds.isEmpty()) return
        database.withTransaction {
            orderedIds.forEachIndexed { index, alarmId ->
                alarmDao.updateOrderAndGroup(
                    id = alarmId,
                    sortOrder = index,
                    groupId = groupId,
                    updatedAt = updatedAt
                )
            }
        }
    }

    override suspend fun moveAlarmToGroup(
        alarmId: Int,
        groupId: Int?,
        sortOrder: Int,
        updatedAt: Long
    ) {
        alarmDao.updateOrderAndGroup(
            id = alarmId,
            sortOrder = sortOrder,
            groupId = groupId,
            updatedAt = updatedAt
        )
    }
}
