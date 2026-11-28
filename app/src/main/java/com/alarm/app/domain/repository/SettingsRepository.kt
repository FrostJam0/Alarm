package com.alarm.app.domain.repository

import com.alarm.app.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for observing and updating application settings and guard state.
 */
interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>

    suspend fun getSettings(): AppSettings

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)

    suspend fun getLastTriggeredAlarmScheduledAt(): Long?

    suspend fun setLastTriggeredAlarmScheduledAt(epochMillis: Long?)
}
