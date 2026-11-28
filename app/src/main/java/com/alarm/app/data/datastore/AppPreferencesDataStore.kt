package com.alarm.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alarm.app.domain.model.AnimationFeel
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.model.GlassStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

/**
 * DataStore wrapper for managing application-wide preferences, visual customization,
 * ringing state, and backup alarm guard metadata.
 */
@Singleton
class AppPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        val KEY_BATTERY_OPT_PROMPTED = booleanPreferencesKey("battery_opt_prompted")
        val KEY_CURRENTLY_RINGING_ALARM_ID = intPreferencesKey("currently_ringing_alarm_id")
        val KEY_LAST_TRIGGERED_ALARM_SCHEDULED_AT = longPreferencesKey("last_triggered_alarm_scheduled_at")

        val KEY_EMERGENCY_TAP_COUNT = intPreferencesKey("emergency_tap_count")
        val KEY_QR_HOLD_DURATION_MS = longPreferencesKey("qr_hold_duration_ms")
        val KEY_BACKUP_GUARD_ENABLED = booleanPreferencesKey("backup_guard_enabled")
        val KEY_BACKUP_GUARD_WINDOW_MINUTES = intPreferencesKey("backup_guard_window_minutes")

        val KEY_OLED_TRUE_BLACK = booleanPreferencesKey("oled_true_black")
        val KEY_USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val KEY_ANIMATION_FEEL = stringPreferencesKey("animation_feel")
        val KEY_GLASS_STYLE = stringPreferencesKey("glass_style")
        val KEY_GLASS_BLUR_DP = floatPreferencesKey("glass_blur_dp")
        val KEY_GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val KEY_GLASS_BORDER_GLOW = floatPreferencesKey("glass_border_glow")
        val KEY_SHOW_RINGING_CLOCK = booleanPreferencesKey("show_ringing_clock")
    }

    val batteryOptPrompted: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BATTERY_OPT_PROMPTED] ?: false
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        prefs.toAppSettings()
    }

    suspend fun getSettings(): AppSettings = dataStore.data.first().toAppSettings()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toAppSettings())
            prefs[KEY_EMERGENCY_TAP_COUNT] = updated.emergencyTapCount.coerceIn(
                AppSettings.MIN_EMERGENCY_TAPS,
                AppSettings.MAX_EMERGENCY_TAPS
            )
            prefs[KEY_QR_HOLD_DURATION_MS] = updated.qrHoldDurationMs.coerceIn(
                AppSettings.MIN_QR_HOLD_MS,
                AppSettings.MAX_QR_HOLD_MS
            )
            prefs[KEY_BACKUP_GUARD_ENABLED] = updated.backupGuardEnabled
            prefs[KEY_BACKUP_GUARD_WINDOW_MINUTES] = updated.backupGuardWindowMinutes.coerceIn(
                AppSettings.MIN_BACKUP_WINDOW_MIN,
                AppSettings.MAX_BACKUP_WINDOW_MIN
            )
            prefs[KEY_OLED_TRUE_BLACK] = updated.oledTrueBlack
            prefs[KEY_USE_24_HOUR_FORMAT] = updated.use24HourFormat
            prefs[KEY_ANIMATION_FEEL] = updated.animationFeel.name
            prefs[KEY_GLASS_STYLE] = updated.glassStyle.name
            prefs[KEY_GLASS_BLUR_DP] = updated.glassBlurDp.coerceIn(0f, 40f)
            prefs[KEY_GLASS_OPACITY] = updated.glassOpacity.coerceIn(0.04f, 0.40f)
            prefs[KEY_GLASS_BORDER_GLOW] = updated.glassBorderGlow.coerceIn(0.08f, 0.80f)
            prefs[KEY_SHOW_RINGING_CLOCK] = updated.showRingingClock
        }
    }

    suspend fun setBatteryOptPrompted(prompted: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BATTERY_OPT_PROMPTED] = prompted
        }
    }

    suspend fun getCurrentlyRingingAlarmId(): Int? {
        return dataStore.data.first()[KEY_CURRENTLY_RINGING_ALARM_ID]
    }

    suspend fun setCurrentlyRingingAlarmId(id: Int?) {
        dataStore.edit { prefs ->
            if (id == null) {
                prefs.remove(KEY_CURRENTLY_RINGING_ALARM_ID)
            } else {
                prefs[KEY_CURRENTLY_RINGING_ALARM_ID] = id
            }
        }
    }

    suspend fun getLastTriggeredAlarmScheduledAt(): Long? {
        return dataStore.data.first()[KEY_LAST_TRIGGERED_ALARM_SCHEDULED_AT]
    }

    suspend fun setLastTriggeredAlarmScheduledAt(epochMillis: Long?) {
        dataStore.edit { prefs ->
            if (epochMillis == null) {
                prefs.remove(KEY_LAST_TRIGGERED_ALARM_SCHEDULED_AT)
            } else {
                prefs[KEY_LAST_TRIGGERED_ALARM_SCHEDULED_AT] = epochMillis
            }
        }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings()
        val animFeel = this[KEY_ANIMATION_FEEL]?.let { name ->
            AnimationFeel.entries.firstOrNull { it.name == name }
        } ?: defaults.animationFeel

        val glassStyle = this[KEY_GLASS_STYLE]?.let { name ->
            GlassStyle.entries.firstOrNull { it.name == name }
        } ?: defaults.glassStyle

        return AppSettings(
            emergencyTapCount = (this[KEY_EMERGENCY_TAP_COUNT] ?: defaults.emergencyTapCount)
                .coerceIn(AppSettings.MIN_EMERGENCY_TAPS, AppSettings.MAX_EMERGENCY_TAPS),
            qrHoldDurationMs = (this[KEY_QR_HOLD_DURATION_MS] ?: defaults.qrHoldDurationMs)
                .coerceIn(AppSettings.MIN_QR_HOLD_MS, AppSettings.MAX_QR_HOLD_MS),
            backupGuardEnabled = this[KEY_BACKUP_GUARD_ENABLED] ?: defaults.backupGuardEnabled,
            backupGuardWindowMinutes = (this[KEY_BACKUP_GUARD_WINDOW_MINUTES] ?: defaults.backupGuardWindowMinutes)
                .coerceIn(AppSettings.MIN_BACKUP_WINDOW_MIN, AppSettings.MAX_BACKUP_WINDOW_MIN),
            oledTrueBlack = this[KEY_OLED_TRUE_BLACK] ?: defaults.oledTrueBlack,
            use24HourFormat = this[KEY_USE_24_HOUR_FORMAT] ?: defaults.use24HourFormat,
            animationFeel = animFeel,
            glassStyle = glassStyle,
            glassBlurDp = (this[KEY_GLASS_BLUR_DP] ?: defaults.glassBlurDp).coerceIn(0f, 40f),
            glassOpacity = (this[KEY_GLASS_OPACITY] ?: defaults.glassOpacity).coerceIn(0.04f, 0.40f),
            glassBorderGlow = (this[KEY_GLASS_BORDER_GLOW] ?: defaults.glassBorderGlow).coerceIn(0.08f, 0.80f),
            showRingingClock = this[KEY_SHOW_RINGING_CLOCK] ?: defaults.showRingingClock
        )
    }
}
