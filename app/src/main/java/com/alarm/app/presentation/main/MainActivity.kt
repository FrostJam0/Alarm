package com.alarm.app.presentation.main

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.repository.SettingsRepository
import com.alarm.app.presentation.components.keyboard.AppKeyboardHost
import com.alarm.app.presentation.navigation.AppNavGraph
import com.alarm.app.presentation.theme.AlarmTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The main activity of the application.
 * Observes [SettingsRepository] at the root so OLED black mode and animation preferences
 * update live across the entire navigation hierarchy.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            val settings by settingsRepository.observeSettings()
                .collectAsState(initial = AppSettings())

            AlarmTheme(
                oledTrueBlack = settings.oledTrueBlack,
                animationFeel = settings.animationFeel
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppKeyboardHost(modifier = Modifier.fillMaxSize()) {
                        AppNavGraph()
                    }
                }
            }
        }
    }
}
