package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController

/**
 * Clears the focus, and with it the on-screen keyboard, on a tap nothing else handles and on vertical scrolling by
 * touch. The mouse wheel and sideways scrolling inside a long single-line text keep the focus.
 */
@Composable
internal fun Modifier.clearFocusOnTapOrScroll(): Modifier {
    val focusManager = LocalFocusManager.current
    val scroll = remember(focusManager) { TouchScrollConnection(focusManager) }
    return nestedScroll(scroll)
        .pointerInput(scroll) {
            awaitPointerEventScope {
                while (true) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    scroll.isTouched = changes.any { it.pressed && it.type != PointerType.Mouse }
                }
            }
        }
        .pointerInput(focusManager) {
            awaitEachGesture {
                awaitFirstDown()
                if (waitForUpOrCancellation() != null) focusManager.clearFocus()
            }
        }
}

/** The scroll source alone is not enough: the wheel and scrolling a field into view also count as user input. */
private class TouchScrollConnection(private val focusManager: FocusManager) : NestedScrollConnection {
    var isTouched = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (isTouched && source == NestedScrollSource.UserInput && available.y != 0f) focusManager.clearFocus()
        return Offset.Zero
    }
}

/** Text fields hide the keyboard on "Done" but keep the focus; inside [content] hiding also clears the focus. */
@Composable
internal fun ClearFocusOnKeyboardHide(content: @Composable () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val clearing = remember(keyboard, focusManager) {
        object : SoftwareKeyboardController {
            override fun show() {
                keyboard?.show()
            }

            override fun hide() {
                keyboard?.hide()
                focusManager.clearFocus()
            }
        }
    }
    CompositionLocalProvider(LocalSoftwareKeyboardController provides clearing, content = content)
}
