package com.alarm.app.presentation.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.AlarmGroup
import com.alarm.app.presentation.components.keyboard.AppKeyboardDialog
import com.alarm.app.presentation.components.keyboard.AppTextField
import com.alarm.app.presentation.create.AlarmCreateBottomSheet
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.RestraintErrorContainer

/**
 * Main screen displaying grouped, custom-ordered alarms with drag-handle reordering,
 * collapsible group sections, swipe-to-delete, and the metacognitive backup guard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: AlarmListViewModel = hiltViewModel(),
    onNavigateToQrLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    var showCreateSheet by remember { mutableStateOf(false) }
    var alarmToEdit by remember { mutableStateOf<Alarm?>(null) }
    var allPermissionsGranted by remember { mutableStateOf(false) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var groupToRename by remember { mutableStateOf<AlarmGroup?>(null) }
    var groupNameInput by remember { mutableStateOf("") }

    // Local transient ordering during active drag-and-drop per section key
    var draggingAlarmId by remember { mutableStateOf<Int?>(null) }
    var draggingSectionKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val dragOrders = remember { mutableStateMapOf<String, List<Alarm>>() }
    val itemHeightsPx = remember { mutableStateMapOf<Int, Int>() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Alarm",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            groupToRename = null
                            groupNameInput = ""
                            showCreateGroupDialog = true
                        }
                    ) {
                        Text("+ Group")
                    }
                    IconButton(onClick = onNavigateToQrLibrary) {
                        Icon(Icons.Default.List, contentDescription = "QR Library")
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            if (allPermissionsGranted) {
                FloatingActionButton(
                    onClick = {
                        alarmToEdit = null
                        showCreateSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Alarm")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PermissionsBanner(
                onAllPermissionsChanged = { allPermissionsGranted = it }
            )

            val showSectionHeaders = uiState.groups.isNotEmpty()
            val totalAlarms = uiState.sections.sumOf { it.alarms.size }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (totalAlarms == 0 && uiState.groups.isEmpty() && !uiState.isLoading) {
                    item(key = "empty_state") {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No alarms yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap + to schedule a QR-locked alarm or create a group to organize your wakeups.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                uiState.sections.forEach { section ->
                    val sectionKey = section.group?.id?.toString() ?: "ungrouped"
                    val isCollapsed = section.group?.isCollapsed == true
                    val activeList = if (draggingSectionKey == sectionKey) {
                        dragOrders[sectionKey] ?: section.alarms
                    } else {
                        section.alarms
                    }

                    if (showSectionHeaders) {
                        item(key = "header_$sectionKey") {
                            AlarmGroupHeader(
                                group = section.group,
                                alarms = section.alarms,
                                onToggleCollapsed = {
                                    section.group?.let(viewModel::toggleGroupCollapsed)
                                },
                                onToggleGroupEnabled = { enable ->
                                    section.group?.let { viewModel.requestToggleGroup(it, enable) }
                                },
                                onRenameGroup = {
                                    section.group?.let { group ->
                                        groupToRename = group
                                        groupNameInput = group.name
                                        showCreateGroupDialog = true
                                    }
                                },
                                onDeleteGroup = {
                                    section.group?.let(viewModel::deleteGroup)
                                }
                            )
                        }
                    }

                    if (!isCollapsed) {
                        if (activeList.isEmpty() && section.group != null) {
                            item(key = "empty_group_$sectionKey") {
                                Text(
                                    text = "No alarms in this group",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
                                )
                            }
                        }

                        itemsIndexed(
                            items = activeList,
                            key = { _, alarm -> alarm.id }
                        ) { index, alarm ->
                            val isThisDragging = draggingAlarmId == alarm.id
                            val currentOffset = if (isThisDragging) dragOffsetY else 0f

                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart ||
                                        value == SwipeToDismissBoxValue.StartToEnd
                                    ) {
                                        viewModel.requestDeleteAlarm(alarm)
                                    }
                                    // Always snap back cleanly; Room Flow animates removal if approved
                                    false
                                }
                            )

                            val dragHandleModifier = Modifier.pointerInput(alarm.id, sectionKey) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingAlarmId = alarm.id
                                        draggingSectionKey = sectionKey
                                        dragOffsetY = 0f
                                        dragOrders[sectionKey] = section.alarms
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val working = (dragOrders[sectionKey] ?: section.alarms).toMutableList()
                                        val currentIndex = working.indexOfFirst { it.id == alarm.id }
                                        if (currentIndex == -1) return@detectDragGestures

                                        dragOffsetY += dragAmount.y
                                        val currentHeight = (itemHeightsPx[alarm.id] ?: 160).toFloat()
                                        val threshold = currentHeight * 0.55f

                                        if (dragOffsetY > threshold && currentIndex < working.lastIndex) {
                                            val moved = working.removeAt(currentIndex)
                                            working.add(currentIndex + 1, moved)
                                            dragOrders[sectionKey] = working
                                            dragOffsetY -= currentHeight
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else if (dragOffsetY < -threshold && currentIndex > 0) {
                                            val moved = working.removeAt(currentIndex)
                                            working.add(currentIndex - 1, moved)
                                            dragOrders[sectionKey] = working
                                            dragOffsetY += currentHeight
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDragEnd = {
                                        val finalOrder = dragOrders.remove(sectionKey)
                                        draggingAlarmId = null
                                        draggingSectionKey = null
                                        dragOffsetY = 0f
                                        if (finalOrder != null) {
                                            viewModel.reorderAlarmsInSection(
                                                groupId = section.group?.id,
                                                orderedAlarmIds = finalOrder.map { it.id }
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        dragOrders.remove(sectionKey)
                                        draggingAlarmId = null
                                        draggingSectionKey = null
                                        dragOffsetY = 0f
                                    }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .then(
                                        if (isThisDragging) {
                                            Modifier.zIndex(1f)
                                        } else {
                                            Modifier.animateItem()
                                        }
                                    )
                                    .graphicsLayer {
                                        translationY = currentOffset
                                        if (isThisDragging) {
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                        }
                                    }
                                    .onSizeChanged { size ->
                                        itemHeightsPx[alarm.id] = size.height
                                    }
                            ) {
                                SwipeToDismissBox(
                                    state = dismissState,
                                    gesturesEnabled = draggingAlarmId == null,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(RestraintErrorContainer)
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                ) {
                                    AlarmCard(
                                        alarm = alarm,
                                        qrName = uiState.qrNamesById[alarm.qrCodeId],
                                        use24HourFormat = uiState.settings.use24HourFormat,
                                        groups = uiState.groups,
                                        canMoveUp = index > 0,
                                        canMoveDown = index < activeList.lastIndex,
                                        isDragging = isThisDragging,
                                        dragHandleModifier = dragHandleModifier,
                                        onToggle = { isEnabled ->
                                            viewModel.requestToggleAlarm(alarm, isEnabled)
                                        },
                                        onClick = {
                                            alarmToEdit = alarm
                                            showCreateSheet = true
                                        },
                                        onDelete = { viewModel.requestDeleteAlarm(alarm) },
                                        onMoveUp = { viewModel.moveAlarmByStep(section, alarm, -1) },
                                        onMoveDown = { viewModel.moveAlarmByStep(section, alarm, 1) },
                                        onMoveToGroup = { targetGroupId ->
                                            viewModel.moveAlarmToGroup(alarm, targetGroupId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showCreateSheet) {
        AlarmCreateBottomSheet(
            existingAlarm = alarmToEdit,
            onDismiss = { showCreateSheet = false }
        )
    }

    uiState.pendingChallenge?.let { challenge ->
        MetacognitiveGuardDialog(
            challenge = challenge,
            onConfirm = viewModel::confirmGuardChallenge,
            onDismiss = viewModel::dismissGuardChallenge
        )
    }

    if (showCreateGroupDialog) {
        val editingGroup = groupToRename
        AppKeyboardDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = {
                Text(
                    text = if (editingGroup == null) "New Alarm Group" else "Rename Group",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                AppTextField(
                    value = groupNameInput,
                    onValueChange = { groupNameInput = it },
                    label = { Text("Group name (e.g. Morning)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (groupNameInput.isNotBlank()) {
                            if (editingGroup == null) {
                                viewModel.createGroup(groupNameInput)
                            } else {
                                viewModel.renameGroup(editingGroup.id, groupNameInput)
                            }
                            showCreateGroupDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
