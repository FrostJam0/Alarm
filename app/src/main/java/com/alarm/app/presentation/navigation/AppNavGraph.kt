package com.alarm.app.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alarm.app.presentation.main.MainScreen
import com.alarm.app.presentation.qrlibrary.QrLibraryScreen
import com.alarm.app.presentation.settings.SettingsScreen
import com.alarm.app.presentation.theme.LocalAppVisualConfig

/**
 * Sets up the navigation host with smooth minimalist transitions.
 */
@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val visualConfig = LocalAppVisualConfig.current
    val animDuration = if (visualConfig.isEnhancedAnimations) 260 else 100

    NavHost(
        navController = navController,
        startDestination = AppDestinations.MAIN,
        enterTransition = {
            slideInHorizontally(tween(animDuration)) { it / 6 } + fadeIn(tween(animDuration))
        },
        exitTransition = {
            slideOutHorizontally(tween(animDuration)) { -it / 10 } + fadeOut(tween(animDuration))
        },
        popEnterTransition = {
            slideInHorizontally(tween(animDuration)) { -it / 6 } + fadeIn(tween(animDuration))
        },
        popExitTransition = {
            slideOutHorizontally(tween(animDuration)) { it / 6 } + fadeOut(tween(animDuration))
        }
    ) {
        composable(AppDestinations.MAIN) {
            MainScreen(
                onNavigateToQrLibrary = { navController.navigate(AppDestinations.QR_LIBRARY) },
                onNavigateToSettings = { navController.navigate(AppDestinations.SETTINGS) }
            )
        }
        composable(AppDestinations.QR_LIBRARY) {
            QrLibraryScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(AppDestinations.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
