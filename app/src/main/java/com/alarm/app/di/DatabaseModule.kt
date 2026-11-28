package com.alarm.app.di

import android.content.Context
import androidx.room.Room
import com.alarm.app.data.db.AlarmDao
import com.alarm.app.data.db.AlarmDatabase
import com.alarm.app.data.db.AlarmGroupDao
import com.alarm.app.data.db.QrCodeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger-Hilt module responsible for providing Room database and Data Access Object (DAO) instances.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAlarmDatabase(
        @ApplicationContext context: Context
    ): AlarmDatabase {
        return Room.databaseBuilder(
            context,
            AlarmDatabase::class.java,
            "alarm.db"
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    @Singleton
    fun provideAlarmDao(database: AlarmDatabase): AlarmDao {
        return database.alarmDao()
    }

    @Provides
    @Singleton
    fun provideAlarmGroupDao(database: AlarmDatabase): AlarmGroupDao {
        return database.alarmGroupDao()
    }

    @Provides
    @Singleton
    fun provideQrCodeDao(database: AlarmDatabase): QrCodeDao {
        return database.qrCodeDao()
    }
}
