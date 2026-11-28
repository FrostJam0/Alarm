package com.alarm.app.presentation.create

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.alarm.app.domain.model.Alarm
import com.alarm.app.domain.model.QrCode
import com.alarm.app.presentation.components.formatAlarmTime
import com.alarm.app.presentation.components.keyboard.AppKeyboardDialog
import com.alarm.app.presentation.components.keyboard.AppOverlayBottomSheet
import com.alarm.app.presentation.components.keyboard.AppTextField
import com.alarm.app.presentation.components.keyboard.LocalAppKeyboardController
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated

/**
 * Minimalist dark bottom sheet for creating or editing an alarm,
 * including time, label, group assignment, QR code, and ringtone selection.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmCreateBottomSheet(
    existingAlarm: Alarm?,
    onDismiss: () -> Unit,
    viewModel: AlarmCreateViewModel = hiltViewModel()
) {
    val groups by viewModel.groups.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var hour by remember { mutableIntStateOf(existingAlarm?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(existingAlarm?.minute ?: 0) }
    var label by remember { mutableStateOf(existingAlarm?.label ?: "") }
    val repeatDays = existingAlarm?.repeatDays ?: 0
    var selectedGroupId by remember { mutableStateOf(existingAlarm?.groupId) }

    var selectedQrCode by remember { mutableStateOf<QrCode?>(null) }
    val existingQrId = existingAlarm?.qrCodeId ?: -1
    val existingQrValue = existingAlarm?.qrCodeValue ?: ""
    var existingQrName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingQrId) {
        if (existingQrId != -1) {
            existingQrName = viewModel.getQrCodeName(existingQrId)
        }
    }

    var showQrPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }

    val timePickerState = rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = settings.use24HourFormat
    )

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalAppKeyboardController.current
    var ringtoneUri by remember { mutableStateOf(existingAlarm?.ringtoneUri) }
    var ringtoneTitle by remember { mutableStateOf("Default") }

    LaunchedEffect(ringtoneUri) {
        val currentUri = ringtoneUri
        if (currentUri != null) {
            ringtoneTitle = try {
                RingtoneManager.getRingtone(context, Uri.parse(currentUri)).getTitle(context)
            } catch (_: Exception) {
                "Default"
            }
        } else {
            ringtoneTitle = "Default"
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.let { data ->
                IntentCompat.getParcelableExtra(
                    data,
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java
                )
            }
            ringtoneUri = uri?.toString()
        }
    }

    AppOverlayBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            Text(
                text = if (existingAlarm == null) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showTimePicker = true
                },
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatAlarmTime(hour, minute, settings.use24HourFormat),
                        style = MaterialTheme.typography.displayMedium
                    )
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Group",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedGroupId == null,
                    onClick = { selectedGroupId = null },
                    label = { Text("Ungrouped") },
                    colors = sheetChipColors()
                )
                groups.forEach { group ->
                    FilterChip(
                        selected = selectedGroupId == group.id,
                        onClick = { selectedGroupId = group.id },
                        label = { Text(group.name) },
                        colors = sheetChipColors()
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        newGroupName = ""
                        showNewGroupDialog = true
                    },
                    label = { Text("+ New") },
                    colors = sheetChipColors()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            SheetOptionRow(
                label = "Dismiss with",
                value = selectedQrCode?.name
                    ?: existingQrName
                    ?: if (existingQrId != -1) "Loading..." else "Select QR code",
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showQrPicker = true
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            SheetOptionRow(
                label = "Ringtone",
                value = ringtoneTitle,
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        if (ringtoneUri != null) {
                            putExtra(
                                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                Uri.parse(ringtoneUri)
                            )
                        }
                    }
                    ringtonePickerLauncher.launch(intent)
                }
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    val finalQrId = selectedQrCode?.id ?: existingQrId
                    val finalQrValue = selectedQrCode?.value ?: existingQrValue
                    if (finalQrId != -1) {
                        val alarm = Alarm(
                            id = existingAlarm?.id ?: 0,
                            hour = hour,
                            minute = minute,
                            label = label,
                            isEnabled = true,
                            repeatDays = repeatDays,
                            qrCodeId = finalQrId,
                            qrCodeValue = finalQrValue,
                            ringtoneUri = ringtoneUri,
                            groupId = selectedGroupId,
                            sortOrder = existingAlarm?.sortOrder ?: 0,
                            createdAt = existingAlarm?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        viewModel.saveAlarm(alarm)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedQrCode != null || existingQrId != -1
            ) {
                Text("Save Alarm")
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showQrPicker) {
        QrPickerSheet(
            onDismiss = { showQrPicker = false },
            onQrSelected = { qr ->
                selectedQrCode = qr
                showQrPicker = false
            }
        )
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = ObsidianSurface,
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        hour = timePickerState.hour
                        minute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    if (showNewGroupDialog) {
        AppKeyboardDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text("New Group", style = MaterialTheme.typography.headlineSmall) },
            text = {
                AppTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newGroupName.isNotBlank()) {
                            viewModel.createGroupAndSelect(newGroupName) { newId ->
                                selectedGroupId = newId
                            }
                            showNewGroupDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SheetOptionRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun sheetChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = ObsidianSurfaceElevated,
    labelColor = MaterialTheme.colorScheme.onSurface
)
