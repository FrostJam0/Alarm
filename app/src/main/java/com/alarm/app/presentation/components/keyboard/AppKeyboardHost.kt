package com.alarm.app.presentation.components.keyboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.alarm.app.presentation.theme.DimSlate
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import com.alarm.app.presentation.theme.ObsidianSurface
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Unified 3-layer host inside [MainActivity]'s edge-to-edge window:
 * - Layer 1: App screens
 * - Layer 2: In-window bottom sheets & dialogs ([AppOverlayHostState])
 * - Layer 3: Independent [MinimalQwertyKeyboard] floating above everything
 */
@Composable
fun AppKeyboardHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val controller = rememberAppKeyboardController()
    val overlayHostState = remember { AppOverlayHostState() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var measuredKeyboardHeight by remember { mutableStateOf(0.dp) }
    val activeHeight = if (controller.isVisible) measuredKeyboardHeight else 0.dp

    CompositionLocalProviderCompat(
        controller = controller,
        overlayHostState = overlayHostState,
        activeHeight = activeHeight
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            // Layer 1: Screens
            content()

            // Layer 2: In-window dialogs & bottom sheets (preserves push order for nested modals)
            if (overlayHostState.entries.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(50f)
                ) {
                    overlayHostState.entries.forEach { entry ->
                        androidx.compose.runtime.key(entry.id) {
                            entry.contentState.value()
                        }
                    }
                }
            }

            // Layer 3: Independent keyboard overlay (composed last so BackHandler runs first)
            BackHandler(enabled = controller.isVisible) {
                focusManager.clearFocus()
                controller.hide()
            }

            MinimalQwertyKeyboard(
                controller = controller,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(100f)
                    .onSizeChanged { size ->
                        measuredKeyboardHeight = with(density) { size.height.toDp() }
                    }
            )
        }
    }
}

@Composable
private fun CompositionLocalProviderCompat(
    controller: AppKeyboardController,
    overlayHostState: AppOverlayHostState,
    activeHeight: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalAppKeyboardController provides controller,
        LocalAppOverlayHostState provides overlayHostState,
        LocalAppKeyboardHeightDp provides activeHeight,
        content = content
    )
}

/**
 * Projects [content] into Layer 2 of [AppKeyboardHost] while this composable is in composition.
 */
@Composable
fun AppOverlayLayer(content: @Composable () -> Unit) {
    val overlayHostState = LocalAppOverlayHostState.current
    val entryId = remember { Any() }
    val latestContent = rememberUpdatedState(content)

    DisposableEffect(overlayHostState, entryId) {
        val entry = AppOverlayEntry(entryId, latestContent)
        overlayHostState?.addEntry(entry)
        onDispose {
            overlayHostState?.removeEntry(entryId)
        }
    }
}

/**
 * In-window dialog rendered in Layer 2 so the Layer-3 keyboard floats cleanly on top
 * inside [MainActivity]'s edge-to-edge window with zero Dialog inset clipping.
 */
@Composable
fun AppKeyboardDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null
) {
    val keyboardController = LocalAppKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun dismissAll() {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismissRequest()
    }

    AppOverlayLayer {
        BackHandler(enabled = true) {
            dismissAll()
        }

        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        val visualConfig = LocalAppVisualConfig.current
        val animDuration = if (visualConfig.isEnhancedAnimations) 160 else 60

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissAll() }
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(animDuration))
            ) {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, HairlineBorderActive),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            // Consume taps inside dialog card without stealing text field taps
                            detectTapGestures { }
                        }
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
        }
    }
}

/**
 * In-window bottom sheet rendered in Layer 2 so the Layer-3 keyboard floats directly
 * over the sheet without jumping or spawning a separate Dialog window.
 */
@Composable
fun AppOverlayBottomSheet(
    onDismissRequest: () -> Unit,
    minHeightDp: Int = 0,
    content: @Composable ColumnScope.() -> Unit
) {
    val keyboardController = LocalAppKeyboardController.current
    val focusManager = LocalFocusManager.current
    val visualConfig = LocalAppVisualConfig.current
    val animDuration = if (visualConfig.isEnhancedAnimations) 210 else 70

    fun dismissSheet() {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismissRequest()
    }

    AppOverlayLayer {
        BackHandler(enabled = true) {
            dismissSheet()
        }

        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        val scope = rememberCoroutineScope()
        val dragOffsetPx = remember { Animatable(0f) }
        val density = LocalDensity.current
        val dismissThresholdPx = with(density) { 100.dp.toPx() }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val maxSheetHeight = maxHeight * 0.88f

            // Scrim
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(animDuration)),
                exit = fadeOut(tween(animDuration))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.64f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { dismissSheet() }
                        )
                )
            }

            // Sheet surface anchored at bottom
            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(tween(animDuration)) { it } + fadeIn(tween(animDuration)),
                exit = slideOutVertically(tween(animDuration)) { it } + fadeOut(tween(animDuration)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeightDp.dp, max = maxSheetHeight)
                        .offset { IntOffset(0, dragOffsetPx.value.roundToInt()) }
                        .pointerInput(Unit) {
                            detectTapGestures { /* Consume taps inside sheet */ }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        // Drag handle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { _, dragAmount ->
                                            val next = (dragOffsetPx.value + dragAmount).coerceAtLeast(0f)
                                            scope.launch { dragOffsetPx.snapTo(next) }
                                        },
                                        onDragEnd = {
                                            if (dragOffsetPx.value > dismissThresholdPx) {
                                                dismissSheet()
                                            } else {
                                                scope.launch {
                                                    dragOffsetPx.animateTo(0f, tween(160))
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                dragOffsetPx.animateTo(0f, tween(160))
                                            }
                                        }
                                    )
                                }
                                .padding(top = 12.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(DimSlate)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            content = content
                        )
                    }
                }
            }
        }
    }
}
