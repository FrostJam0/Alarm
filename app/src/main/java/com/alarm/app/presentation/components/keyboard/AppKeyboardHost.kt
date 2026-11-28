package com.alarm.app.presentation.components.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.ObsidianSurface

/**
 * Wraps screen or sheet content with a docked [MinimalQwertyKeyboard] controlled by
 * [LocalAppKeyboardController].
 */
@Composable
fun AppKeyboardHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val controller = rememberAppKeyboardController()

    CompositionLocalProvider(LocalAppKeyboardController provides controller) {
        Column(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                content()
            }
            MinimalQwertyKeyboard(controller = controller)
        }
    }
}

/**
 * Lightweight host for ModalBottomSheets where the sheet grows dynamically with its content
 * and docks the keyboard directly underneath inside the same dialog window.
 */
@Composable
fun AppSheetKeyboardHost(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val controller = rememberAppKeyboardController()

    CompositionLocalProvider(LocalAppKeyboardController provides controller) {
        Column(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                content = content
            )
            MinimalQwertyKeyboard(controller = controller)
        }
    }
}

/**
 * Full-width dark dialog wrapper that renders its modal card above a docked
 * [MinimalQwertyKeyboard] in the same window so the keyboard is never obscured.
 */
@Composable
fun AppKeyboardDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null
) {
    val controller = rememberAppKeyboardController()

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalAppKeyboardController provides controller) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                controller.hide()
                                onDismissRequest()
                            }
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, HairlineBorderActive),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { /* Consume tap inside card */ }
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            title()
                            Spacer(modifier = Modifier.height(12.dp))
                            text()
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dismissButton?.invoke()
                                confirmButton()
                            }
                        }
                    }
                }

                MinimalQwertyKeyboard(controller = controller)
            }
        }
    }
}
