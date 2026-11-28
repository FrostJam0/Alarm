package com.alarm.app.domain.usecase.alarm

import java.util.Calendar
import javax.inject.Inject

/**
 * Use case for calculating the next exact timestamp when an alarm should trigger.
 *
 * Preserves one-time daily manual trigger semantics while allowing deterministic
 * reference timestamps for backup-window evaluation.
 */
class GetNextTriggerTimeUseCase @Inject constructor() {

    operator fun invoke(
        hour: Int,
        minute: Int,
        repeatDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Always act as a one-time alarm
        if (!next.after(now)) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }
}
