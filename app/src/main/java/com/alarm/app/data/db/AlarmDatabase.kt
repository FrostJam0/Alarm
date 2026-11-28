package com.alarm.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room Database class representing the main database for the Alarm application.
 * Manages DAOs for alarms, alarm groups, and QR codes entities.
 */
@Database(
    entities = [AlarmEntity::class, AlarmGroupEntity::class, QrCodeEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun alarmGroupDao(): AlarmGroupDao
    abstract fun qrCodeDao(): QrCodeDao
}
