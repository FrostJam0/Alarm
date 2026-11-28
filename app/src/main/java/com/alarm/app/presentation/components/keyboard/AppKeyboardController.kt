package com.alarm.app.presentation.components.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Coordinates the currently focused [AppTextField] with the docked [MinimalQwertyKeyboard].
 * Replaces the Android system keyboard inside the app so autocorrect and suggestions never run.
 */
@Stable
class AppKeyboardController {

    var isVisible by mutableStateOf(false)
        private set

    var isNumericOnly by mutableStateOf(false)
        private set

    private var activeOwnerId: Any? = null
    private var onInsertCallback: ((String) -> Unit)? = null
    private var onBackspaceCallback: (() -> Unit)? = null
    private var onClearCallback: (() -> Unit)? = null
    private var onDoneCallback: (() -> Unit)? = null

    fun attach(
        ownerId: Any,
        numericOnly: Boolean,
        onInsert: (String) -> Unit,
        onBackspace: () -> Unit,
        onClear: () -> Unit,
        onDone: () -> Unit
    ) {
        activeOwnerId = ownerId
        isNumericOnly = numericOnly
        onInsertCallback = onInsert
        onBackspaceCallback = onBackspace
        onClearCallback = onClear
        onDoneCallback = onDone
        isVisible = true
    }

    fun detachIfOwner(ownerId: Any) {
        if (activeOwnerId === ownerId) {
            hide()
        }
    }

    fun insertText(text: String) {
        onInsertCallback?.invoke(text)
    }

    fun backspace() {
        onBackspaceCallback?.invoke()
    }

    fun clear() {
        onClearCallback?.invoke()
    }

    fun done() {
        onDoneCallback?.invoke()
        hide()
    }

    fun hide() {
        isVisible = false
        activeOwnerId = null
        onInsertCallback = null
        onBackspaceCallback = null
        onClearCallback = null
        onDoneCallback = null
    }
}

val LocalAppKeyboardController = staticCompositionLocalOf<AppKeyboardController?> { null }

@Composable
fun rememberAppKeyboardController(): AppKeyboardController = remember { AppKeyboardController() }
