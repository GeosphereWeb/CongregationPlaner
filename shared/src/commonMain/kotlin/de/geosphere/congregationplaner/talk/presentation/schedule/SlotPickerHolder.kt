package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** Takes over what is chosen from lists in the editor: event, talk, speaker and chairman. */
class SlotPickerHolder(private val session: TalkScheduleSession, private val editor: SlotEditorHolder) {
    fun selectWeekEvent(event: EventType?) = pick { it.withWeekEvent(event) }

    fun selectTalk(talk: Talk?) = pick { it.withTalk(talk) }

    fun selectFreeSpeaker(name: String) = pick { it.withFreeSpeaker(name) }

    fun selectSpeaker(speaker: Speaker?) = pick { it.withSpeaker(speaker) }

    fun selectExternalSpeaker(speaker: ExternalSpeaker?) = pick { it.withExternalSpeaker(speaker) }

    fun selectChairman(chairman: Chairman?) = pick { it.withChairman(chairman) }

    // `null` means: a member would be speaker and chairman on one day; the dialogs do not even offer that.
    private fun pick(change: (TalkSlot) -> TalkSlot?) {
        val slot = session.store.value.editor?.slot ?: return
        val changed = change(slot)
        if (changed == null) {
            session.store.update { it.copy(errorMessage = TalkScheduleException.SpeakerIsChairman().uiText()) }
        } else {
            editor.update(changed)
        }
    }
}
