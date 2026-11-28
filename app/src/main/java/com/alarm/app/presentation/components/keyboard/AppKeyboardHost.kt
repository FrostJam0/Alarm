package com.alarm.app.presentation.components.keyboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import com.alarm.app.presentation.theme.ObsidianSurface

/**
 * Two-layer host for main screens:
 * Layer 1 renders [content] at full size without layout squishing.
 * Layer 2 floats [MinimalQwertyKeyboard] as an independent overlay at the bottom edge.
 */
@Composable
fun AppKeyboardHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val controller = rememberAppKeyboardController()
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var measuredKeyboardHeight by remember { mutableStateOf(0.dp) }
    val activeHeight = if (controller.isVisible) measuredKeyboardHeight else 0.dp

    BackHandler(enabled = controller.isVisible) {
        focusManager.clearFocus()
        controller.hide()
    }

    CompositionLocalProvider(
        LocalAppKeyboardController provides controller,
        LocalAppKeyboardHeightDp provides activeHeight
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            content()

            MinimalQwertyKeyboard(
                controller = controller,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(10f)
                    .onSizeChanged { size ->
                        measuredKeyboardHeight = with(density) { size.height.toDp() }
                    }
            )
        }
    }
}

/**
 * Two-layer host for ModalBottomSheets:
 * Keeps the sheet height stable while floating [MinimalQwertyKeyboard] over the bottom edge.
 */
@Composable
fun AppSheetKeyboardHost(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val controller = rememberAppKeyboardController()
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var measuredKeyboardHeight by remember { mutableStateOf(0.dp) }
    val activeHeight = if (controller.isVisible) measuredKeyboardHeight else 0.dp

    BackHandler(enabled = controller.isVisible) {
        focusManager.clearFocus()
        controller.hide()
    }

    CompositionLocalProvider(
        LocalAppKeyboardController provides controller,
        LocalAppKeyboardHeightDp provides activeHeight
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = if (controller.isVisible) 420.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                content = {
                    content()
                    if (activeHeight > 0.dp) {
                        Spacer(modifier = Modifier.height(activeHeight))
                    }
                }
            )

            MinimalQwertyKeyboard(
                controller = controller,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(10f)
                    .onSizeChanged { size ->
                        measuredKeyboardHeight = with(density) { size.height.toDp() }
                    }
            )
        }
    }
}

/**
 * Full-width dark dialog wrapper using a two-layer overlay:
 * Respects system bars & display cutouts via [decorFitsSystemWindows] = true so the bottom row
 * is never clipped, while floating [MinimalQwertyKeyboard] independently in Layer 2.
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
    val visualConfig = LocalAppVisualConfig.current
    val density = LocalDensity.current
    var measuredKeyboardHeight by remember { mutableStateOf(0.dp) }
    val targetBottomClearance = if (controller.isVisible) {
        measuredKeyboardHeight.coerceAtLeast(220.dp)
    } else {
        0.dp
    }
    val animatedBottomClearance by animateDpAsState(
        targetValue = targetBottomClearance,
        animationSpec = tween(if (visualConfig.isEnhancedAnimations) 180 else 60),
        label = "DialogKeyboardClearance"
    )

    Dialog(
        onDismissRequest = {
            controller.hide()
            onDismissRequest()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        CompositionLocalProvider(LocalAppKeyboardController provides controller) {
            BackHandler(enabled = controller.isVisible) {
                controller.hide()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                controller.hide()
                                onDismissRequest()
                            }
                        )
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp,
                            bottom = 16.dp + animatedBottomClearance
                        ),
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

                MinimalQwertyKeyboard(
                    controller = controller,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(10f)
                        .onSizeChanged { size ->
                            measuredKeyboardHeight = with(density) { size.height.toDp() }
                        }
                )
            }
        }
    }
}
