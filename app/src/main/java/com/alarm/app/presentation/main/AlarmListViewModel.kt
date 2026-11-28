package com.alarm.app.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.repository.AlarmRepository
import com.alarm.app.domain.repository.SettingsRepository
import com.alarm.app.domain.usecase.alarm.CreateAlarmGroupUseCase
import com.alarm.app.domain.usecase.alarm.DeleteAlarmGroupUseCase
import com.alarm.app.domain.usecase.alarm.DeleteAlarmUseCase
import com.alarm.app.domain.usecase.alarm.GetAllAlarmGroupsUseCase
import com.alarm.app.domain.usecase.alarm.GetAllAlarmsUseCase
import com.alarm.app.domain.usecase.alarm.ReorderAlarmsUseCase
import com.alarm.app.domain.usecase.alarm.RenameAlarmGroupUseCase
import com.alarm.app.domain.usecase.alarm.ToggleAlarmGroupCollapsedUseCase
import com.alarm.app.domain.usecase.alarm.ToggleAlarmUseCase
import com.alarm.app.domain.usecase.guard.CheckBackupAlarmGuardUseCase
import com.alarm.app.domain.usecase.guard.ReflectiveSentenceLibrary
import com.alarm.app.domain.usecase.qr.GetAllQrCodesUseCase
import com.alarm.app.scheduler.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Represents a group section (named or ungrouped) in the alarm list.
 */
data class AlarmGroupSection(
    val group: AlarmGroup?,
    val alarms: List<Alarm>
)

sealed interface GuardedAction {
    data class ToggleAlarmOff(val alarm: Alarm) : GuardedAction
    data class DeleteAlarm(val alarm: Alarm) : GuardedAction
    data class ToggleGroupOff(val group: AlarmGroup, val enabledAlarms: List<Alarm>) : GuardedAction
}

data class PendingGuardChallenge(
    val action: GuardedAction,
    val sentence: String,
    val gapMinutes: Int?,
    val referenceLabel: String?
)

data class AlarmListUiState(
    val sections: List<AlarmGroupSection> = emptyList(),
    val groups: List<AlarmGroup> = emptyList(),
    val qrNamesById: Map<Int, String> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val pendingChallenge: PendingGuardChallenge? = null,
    val isLoading: Boolean = true
)

/**
 * ViewModel for the main screen displaying grouped, custom-ordered alarms,
 * granular per-alarm and per-group controls, and the metacognitive backup alarm guard.
 */
@HiltViewModel
class AlarmListViewModel @Inject constructor(
    private val getAllAlarmsUseCase: GetAllAlarmsUseCase,
    private val getAllAlarmGroupsUseCase: GetAllAlarmGroupsUseCase,
    private val getAllQrCodesUseCase: GetAllQrCodesUseCase,
    private val toggleAlarmUseCase: ToggleAlarmUseCase,
    private val deleteAlarmUseCase: DeleteAlarmUseCase,
    private val createAlarmGroupUseCase: CreateAlarmGroupUseCase,
    private val renameAlarmGroupUseCase: RenameAlarmGroupUseCase,
    private val deleteAlarmGroupUseCase: DeleteAlarmGroupUseCase,
    private val toggleAlarmGroupCollapsedUseCase: ToggleAlarmGroupCollapsedUseCase,
    private val reorderAlarmsUseCase: ReorderAlarmsUseCase,
    private val checkBackupAlarmGuardUseCase: CheckBackupAlarmGuardUseCase,
    private val alarmRepository: AlarmRepository,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmListUiState())
    val uiState: StateFlow<AlarmListUiState> = _uiState.asStateFlow()

    private val _pendingChallenge = MutableStateFlow<PendingGuardChallenge?>(null)
    private var latestAlarms: List<Alarm> = emptyList()

    init {
        viewModelScope.launch {
            combine(
                getAllAlarmsUseCase(),
                getAllAlarmGroupsUseCase(),
                getAllQrCodesUseCase(),
                settingsRepository.observeSettings(),
                _pendingChallenge
            ) { alarms, groups, qrCodes, settings, challenge ->
                latestAlarms = alarms
                val qrNames = qrCodes.associate { it.id to it.name }
                val orderedAlarms = alarms.sortedWith(compareBy({ it.sortOrder }, { it.id }))
                val sections = buildSections(groups, orderedAlarms)

                AlarmListUiState(
                    sections = sections,
                    groups = groups,
                    qrNamesById = qrNames,
                    settings = settings,
                    pendingChallenge = challenge,
                    isLoading = false
                )
            }.collectLatest { state ->
                _uiState.value = state
            }
        }
    }

    private fun buildSections(
        groups: List<AlarmGroup>,
        orderedAlarms: List<Alarm>
    ): List<AlarmGroupSection> {
        val groupIds = groups.map { it.id }.toSet()
        val namedSections = groups.map { group ->
            AlarmGroupSection(
                group = group,
                alarms = orderedAlarms.filter { it.groupId == group.id }
            )
        }
        val ungroupedAlarms = orderedAlarms.filter { it.groupId == null || it.groupId !in groupIds }
        return if (ungroupedAlarms.isNotEmpty() || namedSections.isEmpty()) {
            namedSections + AlarmGroupSection(group = null, alarms = ungroupedAlarms)
        } else {
            namedSections
        }
    }

    fun requestToggleAlarm(alarm: Alarm, isEnabled: Boolean) {
        viewModelScope.launch {
            if (isEnabled) {
                toggleAlarmUseCase(alarm.id, true)
                alarmScheduler.schedule(alarm.copy(isEnabled = true))
                return@launch
            }

            val lastTriggeredAt = settingsRepository.getLastTriggeredAlarmScheduledAt()
            val decision = checkBackupAlarmGuardUseCase(
                targetAlarm = alarm,
                allAlarms = latestAlarms,
                settings = _uiState.value.settings,
                lastTriggeredAlarmScheduledAtMs = lastTriggeredAt
            )

            if (decision.requiresChallenge) {
                _pendingChallenge.value = PendingGuardChallenge(
                    action = GuardedAction.ToggleAlarmOff(alarm),
                    sentence = ReflectiveSentenceLibrary.randomSentence(),
                    gapMinutes = decision.gapMinutes,
                    referenceLabel = decision.referenceLabel
                )
            } else {
                executeToggleOff(alarm)
            }
        }
    }

    fun requestDeleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            if (!alarm.isEnabled) {
                executeDelete(alarm)
                return@launch
            }

            val lastTriggeredAt = settingsRepository.getLastTriggeredAlarmScheduledAt()
            val decision = checkBackupAlarmGuardUseCase(
                targetAlarm = alarm,
                allAlarms = latestAlarms,
                settings = _uiState.value.settings,
                lastTriggeredAlarmScheduledAtMs = lastTriggeredAt
            )

            if (decision.requiresChallenge) {
                _pendingChallenge.value = PendingGuardChallenge(
                    action = GuardedAction.DeleteAlarm(alarm),
                    sentence = ReflectiveSentenceLibrary.randomSentence(),
                    gapMinutes = decision.gapMinutes,
                    referenceLabel = decision.referenceLabel
                )
            } else {
                executeDelete(alarm)
            }
        }
    }

    fun requestToggleGroup(group: AlarmGroup, enable: Boolean) {
        viewModelScope.launch {
            val groupAlarms = latestAlarms.filter { it.groupId == group.id }
            if (enable) {
                val eligible = groupAlarms.filter { it.qrCodeId != -1 && !it.isEnabled }
                if (eligible.isNotEmpty()) {
                    alarmRepository.setAlarmsEnabled(
                        ids = eligible.map { it.id },
                        isEnabled = true,
                        updatedAt = System.currentTimeMillis()
                    )
                    eligible.forEach { alarm ->
                        alarmScheduler.schedule(alarm.copy(isEnabled = true))
                    }
                }
                return@launch
            }

            val enabledInGroup = groupAlarms.filter { it.isEnabled }
            if (enabledInGroup.isEmpty()) return@launch

            val lastTriggeredAt = settingsRepository.getLastTriggeredAlarmScheduledAt()
            val decision = checkBackupAlarmGuardUseCase.invokeForBatch(
                targetAlarms = enabledInGroup,
                allAlarms = latestAlarms,
                settings = _uiState.value.settings,
                lastTriggeredAlarmScheduledAtMs = lastTriggeredAt
            )

            if (decision.requiresChallenge) {
                _pendingChallenge.value = PendingGuardChallenge(
                    action = GuardedAction.ToggleGroupOff(group, enabledInGroup),
                    sentence = ReflectiveSentenceLibrary.randomSentence(),
                    gapMinutes = decision.gapMinutes,
                    referenceLabel = decision.referenceLabel
                )
            } else {
                executeToggleGroupOff(enabledInGroup)
            }
        }
    }

    fun confirmGuardChallenge(typedSentence: String): Boolean {
        val challenge = _pendingChallenge.value ?: return false
        if (typedSentence != challenge.sentence) {
            return false
        }
        viewModelScope.launch {
            when (val action = challenge.action) {
                is GuardedAction.ToggleAlarmOff -> executeToggleOff(action.alarm)
                is GuardedAction.DeleteAlarm -> executeDelete(action.alarm)
                is GuardedAction.ToggleGroupOff -> executeToggleGroupOff(action.enabledAlarms)
            }
            _pendingChallenge.value = null
        }
        return true
    }

    fun dismissGuardChallenge() {
        _pendingChallenge.value = null
    }

    fun createGroup(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            createAlarmGroupUseCase(name)
        }
    }

    fun renameGroup(groupId: Int, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            renameAlarmGroupUseCase(groupId, newName)
        }
    }

    fun deleteGroup(group: AlarmGroup) {
        viewModelScope.launch {
            deleteAlarmGroupUseCase(group)
        }
    }

    fun toggleGroupCollapsed(group: AlarmGroup) {
        viewModelScope.launch {
            toggleAlarmGroupCollapsedUseCase(group.id, !group.isCollapsed)
        }
    }

    fun moveAlarmToGroup(alarm: Alarm, targetGroupId: Int?) {
        viewModelScope.launch {
            val targetSectionAlarms = latestAlarms
                .filter { it.groupId == targetGroupId && it.id != alarm.id }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            val updatedOrder = targetSectionAlarms.map { it.id } + alarm.id
            reorderAlarmsUseCase(updatedOrder, targetGroupId)
        }
    }

    fun reorderAlarmsInSection(groupId: Int?, orderedAlarmIds: List<Int>) {
        viewModelScope.launch {
            reorderAlarmsUseCase(orderedAlarmIds, groupId)
        }
    }

    fun moveAlarmByStep(section: AlarmGroupSection, alarm: Alarm, delta: Int) {
        val list = section.alarms.toMutableList()
        val index = list.indexOfFirst { it.id == alarm.id }
        val targetIndex = index + delta
        if (index == -1 || targetIndex !in list.indices) return
        val item = list.removeAt(index)
        list.add(targetIndex, item)
        reorderAlarmsInSection(section.group?.id, list.map { it.id })
    }

    private suspend fun executeToggleOff(alarm: Alarm) {
        toggleAlarmUseCase(alarm.id, false)
        alarmScheduler.cancel(alarm.id)
    }

    private suspend fun executeDelete(alarm: Alarm) {
        alarmScheduler.cancel(alarm.id)
        deleteAlarmUseCase(alarm)
    }

    private suspend fun executeToggleGroupOff(alarms: List<Alarm>) {
        if (alarms.isEmpty()) return
        alarmRepository.setAlarmsEnabled(
            ids = alarms.map { it.id },
            isEnabled = false,
            updatedAt = System.currentTimeMillis()
        )
        alarms.forEach { alarmScheduler.cancel(it.id) }
    }
}
