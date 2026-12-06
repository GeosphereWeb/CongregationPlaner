package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Seite von rechts oder Leiste von unten. */
enum class OverlayKind { PAGE, BAR }

/** Ein offenes Overlay. Inhalt und Callbacks setzt die Aufrufstelle bei jeder Komposition neu. */
class OverlayEntry internal constructor(val id: Long, val kind: OverlayKind) {
    var content: @Composable () -> Unit by mutableStateOf({})
    var onDismiss: () -> Unit by mutableStateOf({})

    /** `false`, solange etwas läuft (z. B. Speichern); dann schließt nichts. */
    var enabled: Boolean by mutableStateOf(true)

    /** `false`, sobald das Overlay hinausfährt; nach der Animation wird es entfernt. */
    var visible: Boolean by mutableStateOf(true)

    /** Während des Hinausfahrens nimmt das Overlay keine Eingaben mehr an (kein zweites „Löschen“). */
    val acceptsInput: Boolean get() = visible
}

/** Die offenen Overlays in der Reihenfolge des Öffnens; das letzte liegt oben. */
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

    /** Zurück für [id]: schließt, wenn erlaubt. `true` heißt, Zurück ist verbraucht (auch wenn gesperrt). */
    fun back(id: Long): Boolean {
        val entry = find(id) ?: return false
        if (entry.enabled && entry.acceptsInput) entry.onDismiss()
        return true
    }

    private fun find(id: Long): OverlayEntry? = mutableEntries.firstOrNull { it.id == id }
}
