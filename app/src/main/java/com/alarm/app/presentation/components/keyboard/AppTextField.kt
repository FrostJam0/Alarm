package com.alarm.app.presentation.components.keyboard

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.awaitCancellation

/**
 * OutlinedTextField wired to [LocalAppKeyboardController] that intercepts and blocks
 * the Android system IME so autocorrect and system suggestions never appear.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    numericOnly: Boolean = false
) {
    val keyboardController = LocalAppKeyboardController.current
    val systemKeyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val ownerId = remember { Any() }

    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    val tfvState = remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }

    LaunchedEffect(value) {
        if (value != tfvState.value.text) {
            val cursor = tfvState.value.selection.end.coerceIn(0, value.length)
            tfvState.value = TextFieldValue(text = value, selection = TextRange(cursor))
        }
    }

    fun attachToAppKeyboard() {
        systemKeyboard?.hide()
        keyboardController?.attach(
            ownerId = ownerId,
            numericOnly = numericOnly,
            onInsert = { chars ->
                val current = tfvState.value
                val start = current.selection.min.coerceIn(0, current.text.length)
                val end = current.selection.max.coerceIn(0, current.text.length)
                val nextText = current.text.substring(0, start) + chars + current.text.substring(end)
                val nextCursor = start + chars.length
                tfvState.value = TextFieldValue(
                    text = nextText,
                    selection = TextRange(nextCursor)
                )
                latestOnValueChange(nextText)
            },
            onBackspace = {
                val current = tfvState.value
                val start = current.selection.min.coerceIn(0, current.text.length)
                val end = current.selection.max.coerceIn(0, current.text.length)
                if (start != end) {
                    val nextText = current.text.removeRange(start, end)
                    tfvState.value = TextFieldValue(
                        text = nextText,
                        selection = TextRange(start)
                    )
                    latestOnValueChange(nextText)
                } else if (start > 0) {
                    val nextText = current.text.removeRange(start - 1, start)
                    tfvState.value = TextFieldValue(
                        text = nextText,
                        selection = TextRange(start - 1)
                    )
                    latestOnValueChange(nextText)
                }
            },
            onMoveCursor = { delta ->
                val current = tfvState.value
                val target = (current.selection.end + delta).coerceIn(0, current.text.length)
                tfvState.value = current.copy(selection = TextRange(target))
            },
            onClear = {
                tfvState.value = TextFieldValue(text = "", selection = TextRange(0))
                latestOnValueChange("")
            },
            onDone = {
                focusManager.clearFocus()
            }
        )
    }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                attachToAppKeyboard()
            }
        }
    }

    DisposableEffect(ownerId) {
        onDispose {
            keyboardController?.detachIfOwner(ownerId)
        }
    }

    InterceptPlatformTextInput(
        interceptor = { _, _ -> awaitCancellation() }
    ) {
        OutlinedTextField(
            value = tfvState.value,
            onValueChange = { updated ->
                tfvState.value = updated
                if (updated.text != latestValue) {
                    latestOnValueChange(updated.text)
                }
            },
            label = label,
            supportingText = supportingText,
            isError = isError,
            singleLine = singleLine,
            interactionSource = interactionSource,
            modifier = modifier.onFocusChanged { state ->
                if (state.isFocused) {
                    attachToAppKeyboard()
                }
            }
        )
    }
}
