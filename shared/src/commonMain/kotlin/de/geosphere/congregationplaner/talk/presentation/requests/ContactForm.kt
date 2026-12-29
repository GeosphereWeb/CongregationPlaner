package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import kotlinx.datetime.LocalDate

/** Inputs of the contact page; [opened] is the state when it was opened. */
data class ContactForm(
    val kind: ContactKind,
    val date: LocalDate,
    val result: ContactResult? = null,
    val remindOn: LocalDate? = null,
    val note: String = "",
    val opened: ContactForm? = null,
) {
    /** Saving needs a result, because CONTACTED depends on it. */
    val canSave: Boolean get() = result != null

    val isDirty: Boolean get() = opened != null && copy(opened = null) != opened

    companion object {
        /**
         * New form with the kind from the contact menu and [today] as date; [remindOn] is a reminder that saving must
         * keep.
         */
        fun opened(kind: ContactKind, today: LocalDate, remindOn: LocalDate? = null): ContactForm {
            val start = ContactForm(kind, today, remindOn = remindOn)
            return start.copy(opened = start)
        }
    }
}

/** Inputs and callbacks of the contact page, bundled to keep the signature short. */
internal data class ContactPageState(
    val subtitle: String?,
    val history: List<ContactAttempt>,
    val form: ContactForm,
    val isSaving: Boolean,
    val error: String?,
)
