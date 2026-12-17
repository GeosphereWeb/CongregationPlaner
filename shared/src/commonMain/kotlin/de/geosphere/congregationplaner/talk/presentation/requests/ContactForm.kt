package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import kotlinx.datetime.LocalDate

/** Eingaben der Seite „Kontakt eintragen“; [opened] ist der Stand beim Öffnen. */
data class ContactForm(
    val kind: ContactKind,
    val date: LocalDate,
    val result: ContactResult? = null,
    val remindOn: LocalDate? = null,
    val note: String = "",
    val opened: ContactForm? = null,
) {
    /** Gespeichert wird erst mit einem Ergebnis, denn davon hängt „Kontaktiert“ ab. */
    val canSave: Boolean get() = result != null

    val isDirty: Boolean get() = opened != null && copy(opened = null) != opened

    companion object {
        /** Neues Formular mit der Art aus dem Kontaktmenü und [today] als Datum. */
        fun opened(kind: ContactKind, today: LocalDate): ContactForm {
            val start = ContactForm(kind, today)
            return start.copy(opened = start)
        }
    }
}
