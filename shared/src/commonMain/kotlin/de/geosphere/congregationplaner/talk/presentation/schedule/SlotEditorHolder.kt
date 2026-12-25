package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate

/** Opens, changes and closes the editor of a slot. */
class SlotEditorHolder(private val session: TalkScheduleSession, private val today: LocalDate) {
    private val store get() = session.store

    /** A new slot, in the current year from today, otherwise from 1 January of the selected year. */
    fun newSlot() {
        if (store.value.isSaving || session.allowedUser() == null) return
        val year = store.value.year
        val date = today.takeIf { it.year == year } ?: LocalDate(year, 1, 1)
        val slot = TalkSlot(date = date, time = CongregationMetadata().weekendMeetingTime)
        store.update { it.copy(editor = TalkSlotEditorState(slot), errorMessage = null) }
    }

    fun edit(slot: TalkSlot) {
        if (store.value.isSaving || session.allowedUser(confirmOnly = true) == null) return
        store.update { it.copy(editor = TalkSlotEditorState(slot, slot), errorMessage = null) }
    }

    /**
     * While saving the editor stays unchanged, otherwise the result would overwrite the inputs. Without a speaker there
     * is
     * no request any more; the "requested" switch then goes off.
     */
    fun update(slot: TalkSlot) = store.update {
        val updated = slot.withLimitedNote().let { s -> if (s.hasSpeaker) s else s.withRequested(false, null) }
        if (it.isSaving) it else it.copy(editor = it.editor?.copy(slot = updated))
    }

    fun cancel() {
        if (!store.value.isSaving) store.update { it.copy(editor = null, errorMessage = null) }
    }

    /** Discards changes but keeps the selected slot open; a new, unsaved one is closed. */
    fun discard() {
        if (store.value.isSaving) return
        store.update { state ->
            val editor = state.editor?.takeUnless { it.isNew }?.let { it.copy(slot = it.original ?: it.slot) }
            state.copy(editor = editor, errorMessage = null)
        }
    }

    /** "Requested" switch: only with a speaker and a talk that is not cancelled; switches "informed" off. */
    fun setRequested(requested: Boolean) = store.update { state ->
        val editor = state.editor?.takeUnless { state.isSaving } ?: return@update state
        if (requested && !editor.slot.canBeRequested) {
            state
        } else {
            state.copy(editor = editor.copy(slot = editor.slot.withRequested(requested, editor.original)))
        }
    }

    /** In the editor the helper changes only "informed"; for the planner this goes via [update]. */
    fun setSpeakerInformed(confirmed: Boolean) = store.update { state ->
        val editor = state.editor
        if (state.isSaving || editor == null || !editor.slot.canBeInformed) {
            state
        } else {
            state.copy(editor = editor.copy(slot = editor.slot.copy(confirmed = confirmed)))
        }
    }
}
