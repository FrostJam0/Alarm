package com.alarm.app.presentation.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated

/**
 * Collapsible section header for an alarm group (or Ungrouped section when groups exist).
 */
@Composable
fun AlarmGroupHeader(
    group: AlarmGroup?,
    alarms: List<Alarm>,
    onToggleCollapsed: () -> Unit,
    onToggleGroupEnabled: (Boolean) -> Unit,
    onRenameGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalAppVisualConfig.current
    val enabledCount = alarms.count { it.isEnabled }
    val hasValidAlarm = alarms.any { it.qrCodeId != -1 }
    val chevronRotation by animateFloatAsState(
        targetValue = if (group?.isCollapsed == true) -90f else 0f,
        animationSpec = tween(if (visualConfig.isEnhancedAnimations) 220 else 80),
        label = "GroupChevron"
    )
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (group != null) {
                    Modifier.clickable(onClick = onToggleCollapsed)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (group != null) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (group.isCollapsed) "Expand" else "Collapse",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Text(
                text = group?.name ?: "Ungrouped",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Text(
                    text = "$enabledCount/${alarms.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        if (group != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = enabledCount > 0,
                    onCheckedChange = onToggleGroupEnabled,
                    enabled = hasValidAlarm
                )
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Group options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename group") },
                            onClick = {
                                showMenu = false
                                onRenameGroup()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete group",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showMenu = false
                                onDeleteGroup()
                            }
                        )
                    }
                }
            }
        }
    }
}
