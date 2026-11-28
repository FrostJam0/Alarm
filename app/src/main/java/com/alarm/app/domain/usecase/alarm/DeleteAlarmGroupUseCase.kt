package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.domain.repository.AlarmGroupRepository
import javax.inject.Inject

class DeleteAlarmGroupUseCase @Inject constructor(
    private val alarmGroupRepository: AlarmGroupRepository
) {
    suspend operator fun invoke(group: AlarmGroup) {
        alarmGroupRepository.deleteGroup(group)
    }
}
