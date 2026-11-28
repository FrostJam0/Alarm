package com.alarm.app.presentation.components.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Coordinates the currently focused [AppTextField] with the independent Layer-3
 * [MinimalQwertyKeyboard] overlay inside [MainActivity]'s window.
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
    private var onMoveCursorCallback: ((Int) -> Unit)? = null
    private var onClearCallback: (() -> Unit)? = null
    private var onDoneCallback: (() -> Unit)? = null

    fun attach(
        ownerId: Any,
        numericOnly: Boolean,
        onInsert: (String) -> Unit,
        onBackspace: () -> Unit,
        onMoveCursor: (Int) -> Unit,
        onClear: () -> Unit,
        onDone: () -> Unit
    ) {
        activeOwnerId = ownerId
        isNumericOnly = numericOnly
        onInsertCallback = onInsert
        onBackspaceCallback = onBackspace
        onMoveCursorCallback = onMoveCursor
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

    fun moveCursor(delta: Int) {
        onMoveCursorCallback?.invoke(delta)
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
        onMoveCursorCallback = null
        onClearCallback = null
        onDoneCallback = null
    }
}

@Stable
class AppOverlayEntry(
    val id: Any,
    val contentState: State<@Composable () -> Unit>
)

/**
 * Holds active Layer-2 modal overlays (bottom sheets and dialogs) rendered inside the
 * main edge-to-edge window so Layer-3 [MinimalQwertyKeyboard] floats above all of them.
 */
@Stable
class AppOverlayHostState {
    val entries = mutableStateListOf<AppOverlayEntry>()

    fun addEntry(entry: AppOverlayEntry) {
        if (entries.none { it.id === entry.id }) {
            entries.add(entry)
        }
    }

    fun removeEntry(id: Any) {
        entries.removeAll { it.id === id }
    }
}

val LocalAppKeyboardController = staticCompositionLocalOf<AppKeyboardController?> { null }
val LocalAppOverlayHostState = staticCompositionLocalOf<AppOverlayHostState?> { null }

/**
 * Exposes the current overlaid keyboard height so scrollable lists can provide bottom scroll clearance.
 */
val LocalAppKeyboardHeightDp = compositionLocalOf { 0.dp }

@Composable
fun rememberAppKeyboardController(): AppKeyboardController = remember { AppKeyboardController() }
