package com.alarm.app.domain.usecase.guard

import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.usecase.alarm.GetNextTriggerTimeUseCase
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Result of evaluating whether disabling or deleting an alarm requires
 * completing a metacognitive sentence challenge.
 */
data class BackupGuardDecision(
    val requiresChallenge: Boolean,
    val gapMinutes: Int? = null,
    val referenceLabel: String? = null
)

/**
 * Evaluates whether turning off or deleting an enabled alarm falls within the user's
 * configured protection window after a preceding enabled alarm or a recently triggered alarm.
 */
class CheckBackupAlarmGuardUseCase @Inject constructor(
    private val getNextTriggerTimeUseCase: GetNextTriggerTimeUseCase
) {

    operator fun invoke(
        targetAlarm: Alarm,
        allAlarms: List<Alarm>,
        settings: AppSettings,
        lastTriggeredAlarmScheduledAtMs: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): BackupGuardDecision {
        return invokeForBatch(
            targetAlarms = listOf(targetAlarm),
            allAlarms = allAlarms,
            settings = settings,
            lastTriggeredAlarmScheduledAtMs = lastTriggeredAlarmScheduledAtMs,
            nowMillis = nowMillis
        )
    }

    fun invokeForBatch(
        targetAlarms: List<Alarm>,
        allAlarms: List<Alarm>,
        settings: AppSettings,
        lastTriggeredAlarmScheduledAtMs: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): BackupGuardDecision {
        if (!settings.backupGuardEnabled || settings.backupGuardWindowMinutes <= 0) {
            return BackupGuardDecision(requiresChallenge = false)
        }

        val enabledTargets = targetAlarms.filter { it.isEnabled }
        if (enabledTargets.isEmpty()) {
            return BackupGuardDecision(requiresChallenge = false)
        }

        val windowMs = TimeUnit.MINUTES.toMillis(settings.backupGuardWindowMinutes.toLong())
        val enabledAlarms = allAlarms.filter { it.isEnabled }
        val otherTriggerTimes = enabledAlarms.associate { alarm ->
            alarm.id to getNextTriggerTimeUseCase(alarm.hour, alarm.minute, alarm.repeatDays, nowMillis)
        }

        var smallestGapMs: Long? = null
        var bestReason: String? = null

        for (target in enabledTargets) {
            val targetNextMs = otherTriggerTimes[target.id]
                ?: getNextTriggerTimeUseCase(target.hour, target.minute, target.repeatDays, nowMillis)

            // 1. Check against any other currently enabled alarm that precedes this target.
            for (other in enabledAlarms) {
                if (other.id == target.id) continue
                val otherNextMs = otherTriggerTimes[other.id] ?: continue
                val gapMs = targetNextMs - otherNextMs
                if (gapMs in 0L..windowMs) {
                    if (smallestGapMs == null || gapMs < smallestGapMs) {
                        smallestGapMs = gapMs
                        bestReason = other.label.ifBlank {
                            String.format("%02d:%02d", other.hour, other.minute)
                        }
                    }
                }
            }

            // 2. Check against the most recently rung/dismissed alarm (handles one-time alarms
            //    that auto-disabled upon ringing).
            if (lastTriggeredAlarmScheduledAtMs != null) {
                val gapFromRecentMs = targetNextMs - lastTriggeredAlarmScheduledAtMs
                if (gapFromRecentMs in 0L..windowMs) {
                    if (smallestGapMs == null || gapFromRecentMs < smallestGapMs) {
                        smallestGapMs = gapFromRecentMs
                        bestReason = "recently rung alarm"
                    }
                }
            }
        }

        return if (smallestGapMs != null) {
            val gapMinutes = TimeUnit.MILLISECONDS.toMinutes(smallestGapMs).toInt()
            BackupGuardDecision(
                requiresChallenge = true,
                gapMinutes = gapMinutes,
                referenceLabel = bestReason
            )
        } else {
            BackupGuardDecision(requiresChallenge = false)
        }
    }
}
