package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_contact_created
import congregationplaner.shared.generated.resources.directory_contact_denied
import congregationplaner.shared.generated.resources.directory_contact_failed
import congregationplaner.shared.generated.resources.directory_contact_updated
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactsPermissionDenied
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerToPhoneContactsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Copies the opened, saved speaker into the phone book of the phone (CP-211). */
class SpeakerContactsHolder(
    private val store: UiStateStore<ExternalDirectoryUiState>,
    private val scope: CoroutineScope,
    private val saveToContacts: SaveSpeakerToPhoneContactsUseCase,
) {
    /** A second call while the first is running is ignored so that no contact is created twice. */
    fun saveToContacts() {
        val state = store.value
        if (state.isSavingContact || !state.canSaveToContacts) return
        val speaker = (state.editor as? ExternalDirectoryEditor.Speaker)?.original ?: return
        val congregation = state.directory.congregations.firstOrNull { it.id == speaker.congregationId }?.name
        store.update { it.copy(isSavingContact = true, contactsMessage = null) }
        scope.launch {
            val message = saveToContacts(speaker, congregation).fold(
                onSuccess = {
                    UiText(
                        if (it == PhoneContactSaved.CREATED) {
                            Res.string.directory_contact_created
                        } else {
                            Res.string.directory_contact_updated
                        },
                    )
                },
                onFailure = {
                    if (it is PhoneContactsPermissionDenied) {
                        UiText(Res.string.directory_contact_denied)
                    } else {
                        UiText(Res.string.directory_contact_failed)
                    }
                },
            )
            // If another entry was opened in the meantime, the message does not belong there.
            store.update { current ->
                val sameSpeaker = (current.editor as? ExternalDirectoryEditor.Speaker)?.original?.id == speaker.id
                if (sameSpeaker) current.copy(isSavingContact = false, contactsMessage = message) else current
            }
        }
    }

    fun dismissMessage() = store.update { it.copy(contactsMessage = null) }
}
