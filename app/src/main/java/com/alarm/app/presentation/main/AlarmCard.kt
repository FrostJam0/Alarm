package com.alarm.app.presentation.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.presentation.components.formatAlarmTime
import com.alarm.app.presentation.theme.DimSlate
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import com.alarm.app.presentation.theme.MutedSlate
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * Minimalist dark alarm card with tabular time display, assigned QR indicator,
 * drag handle for custom ordering, and granular per-alarm quick menu.
 */
@Composable
fun AlarmCard(
    alarm: Alarm,
    qrName: String?,
    use24HourFormat: Boolean,
    groups: List<AlarmGroup>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToGroup: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalAppVisualConfig.current
    val animDuration = if (visualConfig.isEnhancedAnimations) 220 else 60
    var showMenu by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            alarm.isEnabled -> HairlineBorderActive
            else -> HairlineBorder
        },
        animationSpec = tween(animDuration),
        label = "AlarmBorder"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isDragging || alarm.isEnabled) ObsidianSurfaceElevated else ObsidianSurface,
        animationSpec = tween(animDuration),
        label = "AlarmContainer"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (alarm.isEnabled) 1f else 0.58f,
        animationSpec = tween(animDuration),
        label = "AlarmAlpha"
    )

    var timeRemainingText by remember { mutableStateOf("") }
    LaunchedEffect(alarm.hour, alarm.minute, alarm.isEnabled) {
        if (!alarm.isEnabled) {
            timeRemainingText = "Off"
            return@LaunchedEffect
        }
        while (true) {
            val now = Calendar.getInstance()
            var diffHour = alarm.hour - now.get(Calendar.HOUR_OF_DAY)
            var diffMin = alarm.minute - now.get(Calendar.MINUTE)

            if (diffMin < 0) {
                diffMin += 60
                diffHour -= 1
            }
            if (diffHour < 0) {
                diffHour += 24
            }

            timeRemainingText = if (diffHour == 0 && diffMin == 0) {
                "Ringing now or in 24h"
            } else {
                val hStr = if (diffHour > 0) "${diffHour}h" else ""
                val mStr = if (diffMin > 0) "${diffMin}m" else ""
                val joiner = if (hStr.isNotEmpty() && mStr.isNotEmpty()) " " else ""
                "In $hStr$joiner$mStr"
            }

            val secondsToNextMinute = 60 - now.get(Calendar.SECOND)
            delay(secondsToNextMinute * 1000L)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isDragging) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = if (isDragging) 8.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(start = 8.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = dragHandleModifier
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Drag to reorder",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else DimSlate,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha)
            ) {
                Text(
                    text = formatAlarmTime(alarm.hour, alarm.minute, use24HourFormat),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = alarm.label.ifBlank { "Alarm" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                    Text(
                        text = timeRemainingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (alarm.qrCodeId == -1) {
                    Text(
                        text = "No QR code assigned",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                } else {
                    Text(
                        text = "QR: ${qrName ?: "Assigned"}",
                        color = MutedSlate,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    enabled = alarm.qrCodeId != -1
                )

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Alarm options",
                            tint = MutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                showMenu = false
                                onClick()
                            }
                        )
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text("Move up") },
                                onClick = {
                                    showMenu = false
                                    onMoveUp()
                                }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text("Move down") },
                                onClick = {
                                    showMenu = false
                                    onMoveDown()
                                }
                            )
                        }
                        if (groups.isNotEmpty() || alarm.groupId != null) {
                            HorizontalDivider(color = HairlineBorder)
                            if (alarm.groupId != null) {
                                DropdownMenuItem(
                                    text = { Text("Move to Ungrouped") },
                                    onClick = {
                                        showMenu = false
                                        onMoveToGroup(null)
                                    }
                                )
                            }
                            groups.filter { it.id != alarm.groupId }.forEach { targetGroup ->
                                DropdownMenuItem(
                                    text = { Text("Move to ${targetGroup.name}") },
                                    onClick = {
                                        showMenu = false
                                        onMoveToGroup(targetGroup.id)
                                    }
                                )
                            }
                        }
                        HorizontalDivider(color = HairlineBorder)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
