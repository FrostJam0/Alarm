package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.repository.AlarmGroupRepository
import javax.inject.Inject

class RenameAlarmGroupUseCase @Inject constructor(
    private val alarmGroupRepository: AlarmGroupRepository
) {
    suspend operator fun invoke(id: Int, name: String) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Group name cannot be empty" }
        alarmGroupRepository.renameGroup(id, trimmed)
    }
}
