package com.alarm.app.domain.model

/**
 * Visual preset for the Liquid Glass surfaces on the ringing screen.
 */
enum class GlassStyle(val label: String) {
    PURE_MONOCHROME("Pure Monochrome"),
    FROSTED_ICE("Frosted Ice"),
    OBSIDIAN_SMOKE("Obsidian Smoke")
}

/**
 * Controls animation richness across the app.
 */
enum class AnimationFeel(val label: String) {
    ENHANCED("Enhanced"),
    MINIMAL("Minimal")
}

/**
 * User-configurable application, guard, and visual settings.
 */
data class AppSettings(
    val emergencyTapCount: Int = 40,
    val qrHoldDurationMs: Long = 7200L,
    val backupGuardEnabled: Boolean = true,
    val backupGuardWindowMinutes: Int = 15,
    val oledTrueBlack: Boolean = true,
    val use24HourFormat: Boolean = true,
    val animationFeel: AnimationFeel = AnimationFeel.ENHANCED,
    val glassStyle: GlassStyle = GlassStyle.PURE_MONOCHROME,
    val glassBlurDp: Float = 20f,
    val glassOpacity: Float = 0.14f,
    val glassBorderGlow: Float = 0.35f,
    val showRingingClock: Boolean = true
) {
    companion object {
        const val MIN_EMERGENCY_TAPS = 5
        const val MAX_EMERGENCY_TAPS = 200
        const val MIN_QR_HOLD_MS = 2000L
        const val MAX_QR_HOLD_MS = 15000L
        const val MIN_BACKUP_WINDOW_MIN = 1
        const val MAX_BACKUP_WINDOW_MIN = 120
    }
}
