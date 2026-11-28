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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alarm.app.domain.model.AnimationFeel
import com.alarm.app.domain.repository.SettingsRepository
import com.alarm.app.presentation.components.keyboard.AppKeyboardHost
import com.alarm.app.presentation.navigation.AppNavGraph
import com.alarm.app.presentation.theme.AlarmTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The main activity of the application.
 * Observes only theme-level settings ([oledTrueBlack], [animationFeel]) at the root
 * so unrelated preference changes never trigger root recompositions.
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
            val themeConfigFlow = remember(settingsRepository) {
                settingsRepository.observeSettings()
                    .map { it.oledTrueBlack to it.animationFeel }
                    .distinctUntilChanged()
            }
            val themeConfig by themeConfigFlow.collectAsState(
                initial = true to AnimationFeel.ENHANCED
            )

            AlarmTheme(
                oledTrueBlack = themeConfig.first,
                animationFeel = themeConfig.second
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
