package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Was ein Formular über seine Änderungen meldet: [isDirty] = nicht gespeichert, [onSave] speichert. */
data class FormChanges(val isDirty: Boolean, val canSave: Boolean, val onSave: () -> Unit)

/** Ein angemeldetes Formular; die Aufrufstelle setzt [changes] bei jeder Komposition neu. */
class FormEntry internal constructor() {
    var changes: FormChanges by mutableStateOf(FormChanges(isDirty = false, canSave = false, onSave = {}))
}

/** Ein Verlassen, das wegen ungespeicherter Änderungen in [form] auf die Antwort wartet. */
class PendingLeave internal constructor(val form: FormEntry, internal val leave: () -> Unit)

/**
 * Wacht über alle angemeldeten Formulare: Wer ein Formular mit ungespeicherten Änderungen verlassen will, wird erst
 * gefragt ([pending]). Speichern speichert und bleibt; Verwerfen verlässt; Weiter bearbeiten bleibt.
 */
class UnsavedChangesState {
    private val forms = mutableStateListOf<FormEntry>()

    var pending: PendingLeave? by mutableStateOf(null)
        private set

    fun register(): FormEntry = FormEntry().also(forms::add)

    fun unregister(form: FormEntry) {
        forms.remove(form)
        if (pending?.form == form) pending = null
    }

    /** Verlässt alles, was gerade offen ist (Bereich wechseln, Eintrag wechseln, Detail schließen). */
    fun leave(leave: () -> Unit) = ask(forms.lastOrNull { it.changes.isDirty }, leave)

    /** Verlässt nur [form] (eine Seite schließen); andere Formulare darunter bleiben offen. */
    fun leave(form: FormEntry, leave: () -> Unit) = ask(form.takeIf { it.changes.isDirty }, leave)

    fun keepEditing() {
        pending = null
    }

    fun discard() {
        val leaving = pending ?: return
        pending = null
        leaving.leave()
    }

    fun save() {
        val leaving = pending ?: return
        pending = null
        leaving.form.changes.onSave()
    }

    private fun ask(dirty: FormEntry?, leave: () -> Unit) {
        if (dirty == null) leave() else pending = PendingLeave(dirty, leave)
    }
}
