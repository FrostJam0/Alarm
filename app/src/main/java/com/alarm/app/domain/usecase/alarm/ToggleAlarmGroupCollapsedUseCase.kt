package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.repository.AlarmGroupRepository
import javax.inject.Inject

class ToggleAlarmGroupCollapsedUseCase @Inject constructor(
    private val alarmGroupRepository: AlarmGroupRepository
) {
    suspend operator fun invoke(groupId: Int, isCollapsed: Boolean) {
        alarmGroupRepository.setCollapsed(groupId, isCollapsed)
    }
}
