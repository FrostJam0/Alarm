package com.alarm.app.domain.usecase.alarm

import com.alarm.app.domain.repository.AlarmRepository
import javax.inject.Inject

class ReorderAlarmsUseCase @Inject constructor(
    private val alarmRepository: AlarmRepository
) {
    suspend operator fun invoke(orderedAlarmIds: List<Int>, groupId: Int?) {
        alarmRepository.updateAlarmOrders(
            orderedIds = orderedAlarmIds,
            groupId = groupId,
            updatedAt = System.currentTimeMillis()
        )
    }
}
