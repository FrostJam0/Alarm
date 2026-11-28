package com.alarm.app.data.repository

import com.alarm.app.data.datastore.AppPreferencesDataStore
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * [SettingsRepository] backed by [AppPreferencesDataStore].
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: AppPreferencesDataStore
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = dataStore.settingsFlow

    override suspend fun getSettings(): AppSettings = dataStore.getSettings()

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.updateSettings(transform)
    }

    override suspend fun getLastTriggeredAlarmScheduledAt(): Long? =
        dataStore.getLastTriggeredAlarmScheduledAt()

    override suspend fun setLastTriggeredAlarmScheduledAt(epochMillis: Long?) {
        dataStore.setLastTriggeredAlarmScheduledAt(epochMillis)
    }
}
