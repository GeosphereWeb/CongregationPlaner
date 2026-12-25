package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Page from the right or bar from the bottom. */
enum class OverlayKind { PAGE, BAR }

/** An open overlay. Content and callbacks are set by the call site at every composition. */
class OverlayEntry internal constructor(val id: Long, val kind: OverlayKind) {
    var content: @Composable () -> Unit by mutableStateOf({})
    var onDismiss: () -> Unit by mutableStateOf({})

    /** `false` while something is running (e.g. saving); then nothing closes. */
    var enabled: Boolean by mutableStateOf(true)

    /** `false` as soon as the overlay slides out; it is removed after the animation. */
    var visible: Boolean by mutableStateOf(true)

    /** While sliding out the overlay accepts no more input (no second "delete"). */
    val acceptsInput: Boolean get() = visible
}

/** The open overlays in the order of opening; the last one is on top. */
class OverlayHostState {
    private val mutableEntries = mutableStateListOf<OverlayEntry>()
    private var nextId = 0L

    val entries: List<OverlayEntry> get() = mutableEntries

    fun open(kind: OverlayKind): OverlayEntry = OverlayEntry(nextId++, kind).also(mutableEntries::add)

    fun close(id: Long) {
        find(id)?.visible = false
    }

    fun remove(id: Long) {
        mutableEntries.removeAll { it.id == id }
    }

    /** Back for [id]: closes if allowed. `true` means back is consumed (even when locked). */
    fun back(id: Long): Boolean {
        val entry = find(id) ?: return false
        if (entry.enabled && entry.acceptsInput) entry.onDismiss()
        return true
    }

    private fun find(id: Long): OverlayEntry? = mutableEntries.firstOrNull { it.id == id }
}
