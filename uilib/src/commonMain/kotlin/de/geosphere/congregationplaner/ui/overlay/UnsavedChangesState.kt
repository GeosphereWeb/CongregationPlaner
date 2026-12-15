package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Ein angemeldetes Formular; die Aufrufstelle setzt [isDirty] (nicht gespeichert) bei jeder Komposition neu. */
class FormEntry internal constructor() {
    var isDirty: Boolean by mutableStateOf(false)
}

/** Ein Verlassen, das wegen ungespeicherter Änderungen in [form] auf die Antwort wartet. */
class PendingLeave internal constructor(val form: FormEntry, internal val leave: () -> Unit)

/**
 * Wacht über alle angemeldeten Formulare: Wer ein Formular mit ungespeicherten Änderungen verlassen will, wird erst
 * gefragt ([pending]). Verwerfen verlässt; Weiter bearbeiten bleibt, gespeichert wird dann im Formular.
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
    fun leave(leave: () -> Unit) = ask(forms.lastOrNull { it.isDirty }, leave)

    /** Verlässt nur [form] (eine Seite schließen); andere Formulare darunter bleiben offen. */
    fun leave(form: FormEntry, leave: () -> Unit) = ask(form.takeIf { it.isDirty }, leave)

    fun keepEditing() {
        pending = null
    }

    fun discard() {
        val leaving = pending ?: return
        pending = null
        leaving.leave()
    }

    private fun ask(dirty: FormEntry?, leave: () -> Unit) {
        if (dirty == null) leave() else pending = PendingLeave(dirty, leave)
    }
}
