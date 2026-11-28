package com.alarm.app.di

import com.alarm.app.data.repository.AlarmGroupRepositoryImpl
import com.alarm.app.data.repository.AlarmRepositoryImpl
import com.alarm.app.data.repository.QrCodeRepositoryImpl
import com.alarm.app.data.repository.SettingsRepositoryImpl
import com.alarm.app.domain.repository.AlarmGroupRepository
import com.alarm.app.domain.repository.AlarmRepository
import com.alarm.app.domain.repository.QrCodeRepository
import com.alarm.app.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger-Hilt module responsible for binding repository interfaces to their concrete implementations.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAlarmRepository(
        impl: AlarmRepositoryImpl
    ): AlarmRepository

    @Binds
    @Singleton
    abstract fun bindAlarmGroupRepository(
        impl: AlarmGroupRepositoryImpl
    ): AlarmGroupRepository

    @Binds
    @Singleton
    abstract fun bindQrCodeRepository(
        impl: QrCodeRepositoryImpl
    ): QrCodeRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: SettingsRepositoryImpl
    ): SettingsRepository
}
