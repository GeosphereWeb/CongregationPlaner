package de.geosphere.congregationplaner.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A registered form; the call site sets [isDirty] (unsaved) at every composition. */
class FormEntry internal constructor() {
    var isDirty: Boolean by mutableStateOf(false)
}

/** A leave waiting for the answer because of unsaved changes in [form]. */
class PendingLeave internal constructor(val form: FormEntry, internal val leave: () -> Unit)

/**
 * Watches over all registered forms: whoever wants to leave a form with unsaved changes is asked first ([pending]).
 * Discard leaves; keep editing stays, saving then happens in the form.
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

    /** Leaves everything currently open (switch area, switch entry, close detail). */
    fun leave(leave: () -> Unit) = ask(forms.lastOrNull { it.isDirty }, leave)

    /** Leaves only [form] (close a page); other forms below stay open. */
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
