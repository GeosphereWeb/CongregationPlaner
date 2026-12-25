package de.geosphere.congregationplaner.talk.domain.model

/** `true` if a talk or a speaker is scheduled on the slot, i.e. something that can be rescheduled. */
val TalkSlot.hasAssignment: Boolean get() = hasTalk || hasSpeaker

/**
 * Moves the assignment of [from] (talk, speaker, confirmation, open request) to [to] and gives [from] the previous
 * assignment of [to]; if [to] is free, [from] becomes free. Event, time, "talk cancelled", chairman and note stay on
 * the day. Returns the new slots in the order ([from], [to]).
 */
fun reassignTalk(from: TalkSlot, to: TalkSlot): Pair<TalkSlot, TalkSlot> =
    from.withAssignmentOf(to) to to.withAssignmentOf(from)

private fun TalkSlot.withAssignmentOf(other: TalkSlot): TalkSlot = copy(
    talkNumber = other.talkNumber,
    talkTitle = other.talkTitle,
    speakerMemberId = other.speakerMemberId,
    speakerLastName = other.speakerLastName,
    speakerFirstName = other.speakerFirstName,
    externalSpeakerId = other.externalSpeakerId,
    speakerCongregation = other.speakerCongregation,
    confirmed = other.confirmed,
    requestId = other.requestId,
)
