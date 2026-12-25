package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot

/** Takes over the event including the default "talk cancelled"; `null` removes the event. */
internal fun TalkSlot.withWeekEvent(event: EventType?): TalkSlot = if (event == null) {
    copy(weekEventId = null, weekEventName = null)
} else {
    copy(weekEventId = event.id, weekEventName = event.name, talkCancelled = event.cancelsTalk)
}

/**
 * Number and title of the talk on the slot day as a snapshot; `null` removes it, a talk not available on that day
 * changes nothing.
 */
internal fun TalkSlot.withTalk(talk: Talk?): TalkSlot = if (talk != null &&
    !talk.isAvailableOn(date)
) {
    this
} else {
    copy(talkNumber = talk?.number, talkTitle = talk?.titleOn(date))
}

/** A freely entered talk that is not in the list: only the title, without number. */
internal fun TalkSlot.withFreeTalk(title: String): TalkSlot = copy(talkNumber = null, talkTitle = title)

/** A freely entered speaker who is in no list: only the name, without ID and congregation. */
internal fun TalkSlot.withFreeSpeaker(name: String): TalkSlot = copy(
    speakerMemberId = null,
    speakerLastName = name,
    speakerFirstName = "",
    externalSpeakerId = null,
    speakerCongregation = null,
)

/** A member as speaker; `null` if they are already chairman. */
internal fun TalkSlot.withSpeaker(speaker: Speaker?): TalkSlot? = when {
    speaker != null && speaker.memberId == chairmanMemberId -> null
    else -> copy(
        speakerMemberId = speaker?.memberId,
        speakerLastName = speaker?.lastName,
        speakerFirstName = speaker?.firstName,
        externalSpeakerId = null,
        speakerCongregation = null,
    )
}

/** An external speaker including their congregation; replaces a member as speaker. */
internal fun TalkSlot.withExternalSpeaker(speaker: ExternalSpeaker?): TalkSlot = copy(
    speakerMemberId = null,
    speakerLastName = speaker?.lastName,
    speakerFirstName = speaker?.firstName,
    externalSpeakerId = speaker?.id,
    speakerCongregation = speaker?.congregationName,
)

/** A member as chairman; `null` if they are already speaker. */
internal fun TalkSlot.withChairman(chairman: Chairman?): TalkSlot? = when {
    chairman != null && chairman.memberId == speakerMemberId -> null
    else -> copy(
        chairmanMemberId = chairman?.memberId,
        chairmanLastName = chairman?.lastName,
        chairmanFirstName = chairman?.firstName,
    )
}
