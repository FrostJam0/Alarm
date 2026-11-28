package com.alarm.app.presentation.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.repository.AlarmRepository
import com.alarm.app.domain.repository.SettingsRepository
import com.alarm.app.domain.usecase.alarm.CreateAlarmGroupUseCase
import com.alarm.app.domain.usecase.alarm.CreateAlarmUseCase
import com.alarm.app.domain.usecase.alarm.GetAllAlarmGroupsUseCase
import com.alarm.app.domain.usecase.alarm.UpdateAlarmUseCase
import com.alarm.app.domain.usecase.qr.GetQrCodeByIdUseCase
import com.alarm.app.scheduler.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing the creation and modification of alarms, including group assignment
 * and sort order allocation.
 */
@HiltViewModel
class AlarmCreateViewModel @Inject constructor(
    private val createAlarmUseCase: CreateAlarmUseCase,
    private val updateAlarmUseCase: UpdateAlarmUseCase,
    private val getQrCodeByIdUseCase: GetQrCodeByIdUseCase,
    private val getAllAlarmGroupsUseCase: GetAllAlarmGroupsUseCase,
    private val createAlarmGroupUseCase: CreateAlarmGroupUseCase,
    private val alarmRepository: AlarmRepository,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    val groups: StateFlow<List<AlarmGroup>> = getAllAlarmGroupsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    suspend fun getQrCodeName(id: Int): String? {
        return getQrCodeByIdUseCase(id)?.name
    }

    fun createGroupAndSelect(name: String, onCreated: (Int) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = createAlarmGroupUseCase(name).toInt()
            onCreated(newId)
        }
    }

    fun saveAlarm(alarm: Alarm) {
        viewModelScope.launch {
            if (alarm.id == 0) {
                val nextOrder = alarmRepository.getNextSortOrder()
                val alarmWithOrder = alarm.copy(sortOrder = nextOrder)
                val id = createAlarmUseCase(alarmWithOrder)
                alarmScheduler.schedule(alarmWithOrder.copy(id = id.toInt()))
            } else {
                updateAlarmUseCase(alarm)
                alarmScheduler.schedule(alarm)
            }
        }
    }
}
