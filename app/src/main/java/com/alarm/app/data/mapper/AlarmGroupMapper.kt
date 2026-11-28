package com.alarm.app.data.mapper

import com.alarm.app.data.db.AlarmGroupEntity
import com.alarm.app.domain.model.AlarmGroup

fun AlarmGroupEntity.toDomain(): AlarmGroup = AlarmGroup(
    id = id,
    name = name,
    sortOrder = sortOrder,
    isCollapsed = isCollapsed,
    createdAt = createdAt
)

fun AlarmGroup.toEntity(): AlarmGroupEntity = AlarmGroupEntity(
    id = id,
    name = name,
    sortOrder = sortOrder,
    isCollapsed = isCollapsed,
    createdAt = createdAt
)
