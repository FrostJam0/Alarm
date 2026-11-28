package com.alarm.app.presentation.qrlibrary

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.alarm.app.presentation.components.keyboard.AppKeyboardDialog
import com.alarm.app.presentation.components.keyboard.AppTextField
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated

/**
 * Minimalist dark screen for managing the user's library of scanned and generated QR codes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrLibraryScreen(
    viewModel: QrLibraryViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showScanner by remember { mutableStateOf(false) }
    var selectedQrCode by remember { mutableStateOf<QrCodeItemUiState?>(null) }

    var showNameDialog by remember { mutableStateOf(false) }
    var pendingScannedValue by remember { mutableStateOf<String?>(null) }
    var newQrName by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "QR Code Library",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            Column {
                FloatingActionButton(
                    onClick = {
                        isGenerating = true
                        newQrName = ""
                        showNameDialog = true
                    },
                    containerColor = ObsidianSurfaceElevated,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text("Gen")
                }
                Spacer(modifier = Modifier.height(14.dp))
                FloatingActionButton(
                    onClick = { showScanner = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Scan to Register")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(uiState.qrCodes, key = { it.qrCode.id }) { item ->
                QrLibraryCard(item = item, onClick = { selectedQrCode = item })
            }
            if (uiState.qrCodes.isEmpty() && !uiState.isLoading) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No QR codes registered. Scan an existing code or generate a printable one to begin.",
                            modifier = Modifier.padding(24.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showScanner) {
        QrScannerSheet(
            onDismiss = { showScanner = false },
            onQrScanned = { value ->
                showScanner = false
                pendingScannedValue = value
                isGenerating = false
                newQrName = ""
                showNameDialog = true
            }
        )
    }

    selectedQrCode?.let { item ->
        QrDetailSheet(
            item = item,
            onDismiss = { selectedQrCode = null },
            onRename = { id, name -> viewModel.renameQrCode(id, name) },
            onDelete = { viewModel.deleteQrCode(item.qrCode) }
        )
    }

    if (showNameDialog) {
        AppKeyboardDialog(
            onDismissRequest = { showNameDialog = false },
            title = {
                Text(
                    text = if (isGenerating) "Name new QR Code" else "Name scanned QR Code",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                AppTextField(
                    value = newQrName,
                    onValueChange = { newQrName = it },
                    label = { Text("Location (e.g. Bathroom)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newQrName.isNotBlank()) {
                            if (isGenerating) {
                                viewModel.generateAndRegisterQrCode(newQrName) { success, msg ->
                                    if (!success) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                pendingScannedValue?.let { value ->
                                    viewModel.registerScannedQrCode(newQrName, value) { success, msg ->
                                        if (!success) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            showNameDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
