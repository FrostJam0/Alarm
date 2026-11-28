package com.alarm.app.domain.model

/**
 * Represents a user-created collapsible group for organizing alarms.
 */
data class AlarmGroup(
    val id: Int,
    val name: String,
    val sortOrder: Int,
    val isCollapsed: Boolean,
    val createdAt: Long
)
