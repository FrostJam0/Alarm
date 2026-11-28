package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.repository.AlarmGroupRepository
import javax.inject.Inject

class CreateAlarmGroupUseCase @Inject constructor(
    private val alarmGroupRepository: AlarmGroupRepository
) {
    suspend operator fun invoke(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Group name cannot be empty" }
        return alarmGroupRepository.createGroup(trimmed)
    }
}
