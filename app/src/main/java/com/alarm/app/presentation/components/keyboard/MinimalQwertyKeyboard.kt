package com.alarm.app.presentation.components.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarm.app.presentation.theme.CrispWhite
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated
import com.alarm.app.presentation.theme.TrueBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ShiftMode {
    OFF,
    ONE_SHOT,
    CAPS_LOCK
}

private enum class KeyboardLayer {
    LETTERS,
    SYMBOLS
}

private val NUMBER_ROW = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val QWERTY_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val QWERTY_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val QWERTY_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val SYMBOLS_ROW_1 = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
private val SYMBOLS_ROW_2 = listOf("*", "\"", "'", ":", ";", "!", "?", "_", "=", "\\")
private val SYMBOLS_ROW_3 = listOf("~", "^", "[", "]", "{", "}", "<", ">", "|")

private val KEY_SHAPE = RoundedCornerShape(8.dp)

/**
 * Lightweight, autocorrect-free OLED dark QWERTY keyboard rendered as an independent
 * Layer-3 overlay with safe-area padding for notched/gesture-bar screens and spacebar
 * cursor scrubbing.
 */
@Composable
fun MinimalQwertyKeyboard(
    controller: AppKeyboardController,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalAppVisualConfig.current
    val animDuration = if (visualConfig.isEnhancedAnimations) 170 else 60

    var shiftMode by remember { mutableStateOf(ShiftMode.OFF) }
    var layer by remember { mutableStateOf(KeyboardLayer.LETTERS) }

    LaunchedEffect(controller.isVisible) {
        if (!controller.isVisible) {
            shiftMode = ShiftMode.OFF
            layer = KeyboardLayer.LETTERS
        }
    }

    AnimatedVisibility(
        visible = controller.isVisible,
        enter = slideInVertically(tween(animDuration)) { it } + fadeIn(tween(animDuration)),
        exit = slideOutVertically(tween(animDuration)) { it } + fadeOut(tween(animDuration)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { /* Consume taps on keyboard background */ }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.70f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TrueBlack.copy(alpha = 0.98f))
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                HorizontalDivider(color = HairlineBorderActive)

                if (controller.isNumericOnly) {
                    NumericKeypad(
                        onDigit = { digit -> controller.insertText(digit) },
                        onBackspace = { controller.backspace() },
                        onClear = { controller.clear() },
                        onDone = { controller.done() }
                    )
                } else {
                    FullQwertyPad(
                        shiftMode = shiftMode,
                        layer = layer,
                        onChar = { raw ->
                            val isUpper = shiftMode != ShiftMode.OFF
                            val output = if (isUpper) raw.uppercase() else raw
                            controller.insertText(output)
                            if (shiftMode == ShiftMode.ONE_SHOT && raw.any { it.isLetter() }) {
                                shiftMode = ShiftMode.OFF
                            }
                        },
                        onToggleShift = {
                            shiftMode = when (shiftMode) {
                                ShiftMode.OFF -> ShiftMode.ONE_SHOT
                                ShiftMode.ONE_SHOT -> ShiftMode.OFF
                                ShiftMode.CAPS_LOCK -> ShiftMode.OFF
                            }
                        },
                        onLockCaps = {
                            shiftMode = if (shiftMode == ShiftMode.CAPS_LOCK) {
                                ShiftMode.OFF
                            } else {
                                ShiftMode.CAPS_LOCK
                            }
                        },
                        onToggleLayer = {
                            layer = if (layer == KeyboardLayer.LETTERS) {
                                KeyboardLayer.SYMBOLS
                            } else {
                                KeyboardLayer.LETTERS
                            }
                        },
                        onMoveCursor = { delta -> controller.moveCursor(delta) },
                        onBackspace = { controller.backspace() },
                        onDone = { controller.done() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullQwertyPad(
    shiftMode: ShiftMode,
    layer: KeyboardLayer,
    onChar: (String) -> Unit,
    onToggleShift: () -> Unit,
    onLockCaps: () -> Unit,
    onToggleLayer: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onBackspace: () -> Unit,
    onDone: () -> Unit
) {
    val isUpper = shiftMode != ShiftMode.OFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NUMBER_ROW.forEach { digit ->
                KeyCap(
                    label = digit,
                    modifier = Modifier.weight(1f),
                    heightDp = 34,
                    onClick = { onChar(digit) }
                )
            }
        }

        if (layer == KeyboardLayer.LETTERS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QWERTY_ROW_1.forEach { ch ->
                    val label = if (isUpper) ch.uppercase() else ch
                    KeyCap(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(ch) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QWERTY_ROW_2.forEach { ch ->
                    val label = if (isUpper) ch.uppercase() else ch
                    KeyCap(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(ch) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ShiftKeyCap(
                    shiftMode = shiftMode,
                    modifier = Modifier.weight(1.45f),
                    onTap = onToggleShift,
                    onDoubleOrLongPress = onLockCaps
                )
                QWERTY_ROW_3.forEach { ch ->
                    val label = if (isUpper) ch.uppercase() else ch
                    KeyCap(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(ch) }
                    )
                }
                BackspaceKeyCap(
                    modifier = Modifier.weight(1.45f),
                    onBackspace = onBackspace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeyCap(
                    label = "?123",
                    isAction = true,
                    fontSizeSp = 12,
                    modifier = Modifier.weight(1.4f),
                    onClick = onToggleLayer
                )
                KeyCap(
                    label = ",",
                    isAction = true,
                    modifier = Modifier.weight(0.85f),
                    onClick = { onChar(",") }
                )
                KeyCap(
                    label = "'",
                    isAction = true,
                    modifier = Modifier.weight(0.85f),
                    onClick = { onChar("'") }
                )
                SpaceKeyCap(
                    modifier = Modifier.weight(3.5f),
                    onSpace = { onChar(" ") },
                    onMoveCursor = onMoveCursor
                )
                KeyCap(
                    label = ".",
                    isAction = true,
                    modifier = Modifier.weight(0.85f),
                    onClick = { onChar(".") }
                )
                KeyCap(
                    label = "?",
                    isAction = true,
                    modifier = Modifier.weight(0.85f),
                    onClick = { onChar("?") }
                )
                KeyCap(
                    label = "Done",
                    isAction = true,
                    isHighlighted = true,
                    fontSizeSp = 12,
                    modifier = Modifier.weight(1.5f),
                    onClick = onDone
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SYMBOLS_ROW_1.forEach { sym ->
                    KeyCap(
                        label = sym,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(sym) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SYMBOLS_ROW_2.forEach { sym ->
                    KeyCap(
                        label = sym,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(sym) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SYMBOLS_ROW_3.forEach { sym ->
                    KeyCap(
                        label = sym,
                        modifier = Modifier.weight(1f),
                        onClick = { onChar(sym) }
                    )
                }
                BackspaceKeyCap(
                    modifier = Modifier.weight(1.5f),
                    onBackspace = onBackspace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KeyCap(
                    label = "ABC",
                    isAction = true,
                    fontSizeSp = 12,
                    modifier = Modifier.weight(1.6f),
                    onClick = onToggleLayer
                )
                KeyCap(
                    label = ",",
                    isAction = true,
                    modifier = Modifier.weight(1f),
                    onClick = { onChar(",") }
                )
                SpaceKeyCap(
                    modifier = Modifier.weight(4.4f),
                    onSpace = { onChar(" ") },
                    onMoveCursor = onMoveCursor
                )
                KeyCap(
                    label = ".",
                    isAction = true,
                    modifier = Modifier.weight(1f),
                    onClick = { onChar(".") }
                )
                KeyCap(
                    label = "Done",
                    isAction = true,
                    isHighlighted = true,
                    fontSizeSp = 12,
                    modifier = Modifier.weight(1.7f),
                    onClick = onDone
                )
            }
        }
    }
}

@Composable
private fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        ).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { digit ->
                    KeyCap(
                        label = digit,
                        heightDp = 42,
                        fontSizeSp = 18,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigit(digit) }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeyCap(
                label = "Clear",
                isAction = true,
                heightDp = 42,
                fontSizeSp = 13,
                modifier = Modifier.weight(1f),
                onClick = onClear
            )
            KeyCap(
                label = "0",
                heightDp = 42,
                fontSizeSp = 18,
                modifier = Modifier.weight(1f),
                onClick = { onDigit("0") }
            )
            BackspaceKeyCap(
                heightDp = 42,
                modifier = Modifier.weight(1f),
                onBackspace = onBackspace
            )
            KeyCap(
                label = "Done",
                isAction = true,
                isHighlighted = true,
                heightDp = 42,
                fontSizeSp = 13,
                modifier = Modifier.weight(1f),
                onClick = onDone
            )
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    modifier: Modifier = Modifier,
    isAction: Boolean = false,
    isHighlighted: Boolean = false,
    heightDp: Int = 40,
    fontSizeSp: Int = 16,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val bgColor = when {
        pressed -> CrispWhite.copy(alpha = 0.24f)
        isHighlighted -> CrispWhite
        isAction -> ObsidianSurface
        else -> ObsidianSurfaceElevated
    }
    val textColor = if (isHighlighted && !pressed) TrueBlack else CrispWhite

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(KEY_SHAPE)
            .background(bgColor)
            .border(1.dp, if (pressed) HairlineBorderActive else HairlineBorder, KEY_SHAPE)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSizeSp.sp,
            fontWeight = if (isAction) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun SpaceKeyCap(
    modifier: Modifier = Modifier,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val stepPx = with(density) { 18.dp.toPx() }
    val latestOnSpace by rememberUpdatedState(onSpace)
    val latestOnMoveCursor by rememberUpdatedState(onMoveCursor)
    var pressed by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(KEY_SHAPE)
            .background(if (pressed) CrispWhite.copy(alpha = 0.24f) else ObsidianSurfaceElevated)
            .border(1.dp, if (pressed) HairlineBorderActive else HairlineBorder, KEY_SHAPE)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                        }
                    },
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnSpace()
                    }
                )
            }
            .pointerInput(stepPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        pressed = true
                    },
                    onDragEnd = { pressed = false },
                    onDragCancel = { pressed = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount
                        while (dragAccum >= stepPx) {
                            dragAccum -= stepPx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnMoveCursor(1)
                        }
                        while (dragAccum <= -stepPx) {
                            dragAccum += stepPx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnMoveCursor(-1)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "space",
            color = CrispWhite.copy(alpha = 0.72f),
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ShiftKeyCap(
    shiftMode: ShiftMode,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onDoubleOrLongPress: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnLock by rememberUpdatedState(onDoubleOrLongPress)
    val isActive = shiftMode != ShiftMode.OFF
    val bgColor = when (shiftMode) {
        ShiftMode.CAPS_LOCK -> CrispWhite
        ShiftMode.ONE_SHOT -> ObsidianSurfaceElevated
        ShiftMode.OFF -> ObsidianSurface
    }
    val textColor = if (shiftMode == ShiftMode.CAPS_LOCK) TrueBlack else CrispWhite
    val label = if (shiftMode == ShiftMode.CAPS_LOCK) "⇪" else "⇧"

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(KEY_SHAPE)
            .background(bgColor)
            .border(1.dp, if (isActive) HairlineBorderActive else HairlineBorder, KEY_SHAPE)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnTap()
                    },
                    onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnLock()
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnLock()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BackspaceKeyCap(
    modifier: Modifier = Modifier,
    heightDp: Int = 40,
    onBackspace: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestBackspace by rememberUpdatedState(onBackspace)
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(KEY_SHAPE)
            .background(if (pressed) CrispWhite.copy(alpha = 0.24f) else ObsidianSurface)
            .border(1.dp, if (pressed) HairlineBorderActive else HairlineBorder, KEY_SHAPE)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestBackspace()
                        val repeatJob = scope.launch {
                            delay(350L)
                            while (true) {
                                latestBackspace()
                                delay(45L)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            repeatJob.cancel()
                            pressed = false
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⌫",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
