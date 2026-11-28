package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.domain.repository.AlarmGroupRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAllAlarmGroupsUseCase @Inject constructor(
    private val alarmGroupRepository: AlarmGroupRepository
) {
    operator fun invoke(): Flow<List<AlarmGroup>> = alarmGroupRepository.getAllGroups()
}
