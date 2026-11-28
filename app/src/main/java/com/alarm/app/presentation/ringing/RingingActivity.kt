package com.alarm.app.presentation.ringing

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.alarm.app.core.constants.AlarmConstants
import com.alarm.app.data.datastore.AppPreferencesDataStore
import com.alarm.app.presentation.theme.AlarmTheme
import com.alarm.app.presentation.theme.TrueBlack
import com.alarm.app.service.AlarmService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Full-screen activity presented when an alarm is actively ringing, or when
 * launched in non-destructive preview mode from Settings.
 */
@AndroidEntryPoint
class RingingActivity : ComponentActivity() {

    private val viewModel: RingingViewModel by viewModels()

    @Inject
    lateinit var dataStore: AppPreferencesDataStore

    private var isDismissing = false
    private var alarmId: Int = -1
    private var isPreview: Boolean = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        isPreview = intent?.getBooleanExtra(AlarmConstants.EXTRA_IS_PREVIEW, false) ?: false
        alarmId = intent?.getIntExtra(AlarmConstants.EXTRA_ALARM_ID, -1) ?: -1

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        if (!isPreview) {
            applyLockScreenFlags()
        }

        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(!isPreview) {
                override fun handleOnBackPressed() {
                    // Block back button during an active alarm
                }
            }
        )

        setContent {
            val settings by viewModel.settings.collectAsState()

            AlarmTheme(
                oledTrueBlack = settings.oledTrueBlack,
                animationFeel = settings.animationFeel
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TrueBlack
                ) {
                    RingingScreen(
                        viewModel = viewModel,
                        onDismiss = { stopAlarmAndFinish() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreview = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_PREVIEW, false)
        if (!isPreview) {
            applyLockScreenFlags()
        }
    }

    private fun applyLockScreenFlags() {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    private fun stopAlarmAndFinish() {
        isDismissing = true
        if (isPreview) {
            finish()
            return
        }

        stopService(Intent(this, AlarmService::class.java))
        lifecycleScope.launch {
            ActiveAlarmState.reset()
            dataStore.setCurrentlyRingingAlarmId(null)
            finish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!isPreview && !hasFocus && !isDismissing) {
            handler.postDelayed({ bringBackIfNeeded() }, 200)
        }
    }

    private fun bringBackIfNeeded() {
        if (isPreview || isDismissing || hasWindowFocus()) return

        val serviceIntent = Intent(this, AlarmService::class.java).apply {
            action = AlarmConstants.ACTION_BRING_TO_FRONT
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
        }
        startService(serviceIntent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (!isPreview && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (!isPreview && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
