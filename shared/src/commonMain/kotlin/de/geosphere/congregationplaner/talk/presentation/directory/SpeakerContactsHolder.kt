package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactsPermissionDenied
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerToPhoneContactsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Übernimmt den geöffneten, gespeicherten Redner ins Telefonbuch des Handys (CP-211). */
class SpeakerContactsHolder(
    private val store: UiStateStore<ExternalDirectoryUiState>,
    private val scope: CoroutineScope,
    private val saveToContacts: SaveSpeakerToPhoneContactsUseCase,
) {
    /** Ein zweiter Aufruf, solange der erste läuft, wird ignoriert, damit kein Kontakt doppelt entsteht. */
    fun saveToContacts() {
        val state = store.value
        if (state.isSavingContact || !state.canSaveToContacts) return
        val speaker = (state.editor as? ExternalDirectoryEditor.Speaker)?.original ?: return
        val congregation = state.directory.congregations.firstOrNull { it.id == speaker.congregationId }?.name
        store.update { it.copy(isSavingContact = true, contactsMessage = null) }
        scope.launch {
            val message = saveToContacts(speaker, congregation).fold(
                onSuccess = { if (it == PhoneContactSaved.CREATED) "Kontakt angelegt" else "Kontakt aktualisiert" },
                onFailure = {
                    if (it is PhoneContactsPermissionDenied) {
                        "Ohne die Berechtigung „Kontakte“ kann die App keine Kontakte anlegen."
                    } else {
                        "Kontakt konnte nicht gespeichert werden."
                    }
                },
            )
            // Wurde inzwischen ein anderer Eintrag geöffnet, gehört die Meldung nicht dorthin.
            store.update { current ->
                val sameSpeaker = (current.editor as? ExternalDirectoryEditor.Speaker)?.original?.id == speaker.id
                if (sameSpeaker) current.copy(isSavingContact = false, contactsMessage = message) else current
            }
        }
    }

    fun dismissMessage() = store.update { it.copy(contactsMessage = null) }
}
