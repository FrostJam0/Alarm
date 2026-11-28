package com.alarm.app.presentation.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.alarm.app.domain.model.QrCode
import com.alarm.app.presentation.qrlibrary.QrLibraryViewModel
import com.alarm.app.presentation.theme.ObsidianSurface

/**
 * Dialog allowing the user to pick a registered QR code for an alarm.
 */
@Composable
fun QrPickerSheet(
    onDismiss: () -> Unit,
    onQrSelected: (QrCode) -> Unit,
    viewModel: QrLibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Select QR Code", style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (uiState.qrCodes.isEmpty()) {
                Text(
                    text = "No QR codes found. Please go to the QR Library to register one.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn {
                    items(uiState.qrCodes, key = { it.qrCode.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQrSelected(item.qrCode) }
                                .padding(16.dp)
                        ) {
                            Text(
                                text = item.qrCode.name,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
