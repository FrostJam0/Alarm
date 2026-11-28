package com.alarm.app.presentation.components.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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

/**
 * Lightweight, autocorrect-free OLED dark QWERTY keyboard rendered inline inside the app.
 */
@Composable
fun MinimalQwertyKeyboard(
    controller: AppKeyboardController,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalAppVisualConfig.current
    val animDuration = if (visualConfig.isEnhancedAnimations) 180 else 60

    var shiftMode by remember { mutableStateOf(ShiftMode.OFF) }
    var layer by remember { mutableStateOf(KeyboardLayer.LETTERS) }

    AnimatedVisibility(
        visible = controller.isVisible,
        enter = expandVertically(tween(animDuration)) + fadeIn(tween(animDuration)),
        exit = shrinkVertically(tween(animDuration)) + fadeOut(tween(animDuration)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TrueBlack)
                .navigationBarsPadding()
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
                    onBackspace = { controller.backspace() },
                    onDone = { controller.done() }
                )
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
    onBackspace: () -> Unit,
    onDone: () -> Unit
) {
    val isUpper = shiftMode != ShiftMode.OFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Compact digits
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NUMBER_ROW.forEach { digit ->
                KeyCap(
                    label = digit,
                    modifier = Modifier.weight(1f),
                    heightDp = 36,
                    onClick = { onChar(digit) }
                )
            }
        }

        if (layer == KeyboardLayer.LETTERS) {
            // Row 2: Q..P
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

            // Row 3: A..L (centered with slight horizontal padding)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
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

            // Row 4: Shift + Z..M + Backspace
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

            // Row 5: ?123 , ' Space . ? Done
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
                KeyCap(
                    label = "space",
                    fontSizeSp = 12,
                    modifier = Modifier.weight(3.5f),
                    onClick = { onChar(" ") }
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
            // Symbols Row 2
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

            // Symbols Row 3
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

            // Symbols Row 4 + Backspace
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

            // Symbols Row 5: ABC , Space . Done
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
                KeyCap(
                    label = "space",
                    fontSizeSp = 12,
                    modifier = Modifier.weight(4.4f),
                    onClick = { onChar(" ") }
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
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                        heightDp = 44,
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
                heightDp = 44,
                fontSizeSp = 13,
                modifier = Modifier.weight(1f),
                onClick = onClear
            )
            KeyCap(
                label = "0",
                heightDp = 44,
                fontSizeSp = 18,
                modifier = Modifier.weight(1f),
                onClick = { onDigit("0") }
            )
            BackspaceKeyCap(
                heightDp = 44,
                modifier = Modifier.weight(1f),
                onBackspace = onBackspace
            )
            KeyCap(
                label = "Done",
                isAction = true,
                isHighlighted = true,
                heightDp = 44,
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
    heightDp: Int = 42,
    fontSizeSp: Int = 16,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(60),
        label = "KeyScale"
    )

    val bgColor = when {
        pressed -> CrispWhite.copy(alpha = 0.22f)
        isHighlighted -> CrispWhite
        isAction -> ObsidianSurface
        else -> ObsidianSurfaceElevated
    }
    val textColor = when {
        isHighlighted && !pressed -> TrueBlack
        else -> CrispWhite
    }

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (pressed) HairlineBorderActive else HairlineBorder),
        modifier = modifier
            .height(heightDp.dp)
            .scale(scale)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = textColor,
                fontSize = fontSizeSp.sp,
                fontWeight = if (isAction) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1
            )
        }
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
    val label = when (shiftMode) {
        ShiftMode.OFF -> "⇧"
        ShiftMode.ONE_SHOT -> "⇧"
        ShiftMode.CAPS_LOCK -> "⇪"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) HairlineBorderActive else HairlineBorder
        ),
        modifier = modifier
            .height(42.dp)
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
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BackspaceKeyCap(
    modifier: Modifier = Modifier,
    heightDp: Int = 42,
    onBackspace: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestBackspace by rememberUpdatedState(onBackspace)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        color = if (pressed) CrispWhite.copy(alpha = 0.22f) else ObsidianSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (pressed) HairlineBorderActive else HairlineBorder),
        modifier = modifier
            .height(heightDp.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestBackspace()
                        val repeatJob = scope.launch {
                            delay(360L)
                            while (true) {
                                latestBackspace()
                                delay(48L)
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
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "⌫",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
