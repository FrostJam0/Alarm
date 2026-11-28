package com.alarm.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.alarm.app.domain.model.AnimationFeel

/**
 * Exposes global visual preferences (OLED black mode and animation feel) to composables.
 */
data class AppVisualConfig(
    val oledTrueBlack: Boolean = true,
    val animationFeel: AnimationFeel = AnimationFeel.ENHANCED
) {
    val isEnhancedAnimations: Boolean
        get() = animationFeel == AnimationFeel.ENHANCED
}

val LocalAppVisualConfig = staticCompositionLocalOf { AppVisualConfig() }

private fun buildDarkColorScheme(oledTrueBlack: Boolean) = darkColorScheme(
    primary = CrispWhite,
    onPrimary = TrueBlack,
    primaryContainer = ObsidianSurfaceVariant,
    onPrimaryContainer = CrispWhite,
    secondary = SoftSilver,
    onSecondary = TrueBlack,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = SoftSilver,
    tertiary = MutedSlate,
    onTertiary = TrueBlack,
    tertiaryContainer = ObsidianSurfaceElevated,
    onTertiaryContainer = CrispWhite,
    error = RestraintError,
    onError = TrueBlack,
    errorContainer = RestraintErrorContainer,
    onErrorContainer = RestraintOnErrorContainer,
    background = if (oledTrueBlack) TrueBlack else ObsidianBackground,
    onBackground = CrispWhite,
    surface = if (oledTrueBlack) TrueBlack else ObsidianBackground,
    onSurface = CrispWhite,
    surfaceContainerLowest = TrueBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceVariant,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = HairlineBorderActive,
    outlineVariant = HairlineBorder
)

/**
 * Minimalist OLED dark theme used consistently across MainActivity and RingingActivity.
 */
@Composable
fun AlarmTheme(
    oledTrueBlack: Boolean = true,
    animationFeel: AnimationFeel = AnimationFeel.ENHANCED,
    content: @Composable () -> Unit
) {
    val colorScheme = buildDarkColorScheme(oledTrueBlack)
    val visualConfig = AppVisualConfig(
        oledTrueBlack = oledTrueBlack,
        animationFeel = animationFeel
    )

    CompositionLocalProvider(LocalAppVisualConfig provides visualConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
