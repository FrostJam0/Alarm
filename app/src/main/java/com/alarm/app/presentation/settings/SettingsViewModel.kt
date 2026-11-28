package com.alarm.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarm.app.domain.model.AnimationFeel
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.model.GlassStyle
import com.alarm.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing user-configurable parameters, guard settings, and Liquid Glass visuals.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    fun setEmergencyTapCount(count: Int) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    emergencyTapCount = count.coerceIn(
                        AppSettings.MIN_EMERGENCY_TAPS,
                        AppSettings.MAX_EMERGENCY_TAPS
                    )
                )
            }
        }
    }

    fun setQrHoldDurationMs(durationMs: Long) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    qrHoldDurationMs = durationMs.coerceIn(
                        AppSettings.MIN_QR_HOLD_MS,
                        AppSettings.MAX_QR_HOLD_MS
                    )
                )
            }
        }
    }

    fun setBackupGuardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(backupGuardEnabled = enabled) }
        }
    }

    fun setBackupGuardWindowMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    backupGuardWindowMinutes = minutes.coerceIn(
                        AppSettings.MIN_BACKUP_WINDOW_MIN,
                        AppSettings.MAX_BACKUP_WINDOW_MIN
                    )
                )
            }
        }
    }

    fun setOledTrueBlack(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(oledTrueBlack = enabled) }
        }
    }

    fun setUse24HourFormat(use24Hour: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(use24HourFormat = use24Hour) }
        }
    }

    fun setAnimationFeel(feel: AnimationFeel) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(animationFeel = feel) }
        }
    }

    fun setGlassStyle(style: GlassStyle) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(glassStyle = style) }
        }
    }

    fun setGlassBlurDp(blurDp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(glassBlurDp = blurDp.coerceIn(0f, 40f)) }
        }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(glassOpacity = opacity.coerceIn(0.04f, 0.40f)) }
        }
    }

    fun setGlassBorderGlow(glow: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(glassBorderGlow = glow.coerceIn(0.08f, 0.80f)) }
        }
    }

    fun setShowRingingClock(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(showRingingClock = show) }
        }
    }

    fun resetVisualDefaults() {
        val defaults = AppSettings()
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    oledTrueBlack = defaults.oledTrueBlack,
                    animationFeel = defaults.animationFeel,
                    glassStyle = defaults.glassStyle,
                    glassBlurDp = defaults.glassBlurDp,
                    glassOpacity = defaults.glassOpacity,
                    glassBorderGlow = defaults.glassBorderGlow,
                    showRingingClock = defaults.showRingingClock
                )
            }
        }
    }
}
