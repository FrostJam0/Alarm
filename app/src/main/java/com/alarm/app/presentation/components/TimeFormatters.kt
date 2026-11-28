package com.alarm.app.presentation.components

import java.util.Locale

/**
 * Formats hour/minute into either 24-hour ("07:05") or 12-hour ("7:05 AM") string.
 */
fun formatAlarmTime(hour: Int, minute: Int, use24Hour: Boolean): String {
    return if (use24Hour) {
        String.format(Locale.US, "%02d:%02d", hour, minute)
    } else {
        val period = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        String.format(Locale.US, "%d:%02d %s", displayHour, minute, period)
    }
}
