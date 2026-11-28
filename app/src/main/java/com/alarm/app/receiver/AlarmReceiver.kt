package com.alarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alarm.app.core.constants.AlarmConstants
import com.alarm.app.core.util.WakeLockManager
import com.alarm.app.service.AlarmService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * [BroadcastReceiver] triggered by [android.app.AlarmManager] when an alarm fires.
 * Acquires a partial wake lock and delegates ringing to foreground [AlarmService].
 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_ID, -1)
        if (alarmId == -1) return

        val pendingResult = goAsync()
        WakeLockManager.acquire(context)

        scope.launch {
            try {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                }
                context.startForegroundService(serviceIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
