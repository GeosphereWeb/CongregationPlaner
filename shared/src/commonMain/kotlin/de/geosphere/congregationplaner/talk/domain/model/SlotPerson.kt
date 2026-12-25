package de.geosphere.congregationplaner.talk.domain.model

/** Whom a slot names so far: an external speaker or a member (as speaker or chairman). */
sealed interface SlotPerson {
    data class External(val id: String) : SlotPerson

    data class Member(val id: String) : SlotPerson
}

/**
 * The slot in which [to] takes the place of [from]: as speaker (an external speaker thereby becomes a member) and, for
 * a member, also as chairman. If the slot does not name [from], it stays unchanged.
 */
fun TalkSlot.withPersonReplaced(from: SlotPerson, to: MemberRef): TalkSlot {
    val isSpeaker = when (from) {
        is SlotPerson.External -> externalSpeakerId == from.id
        is SlotPerson.Member -> speakerMemberId == from.id
    }
    val isChairman = from is SlotPerson.Member && chairmanMemberId == from.id
    var slot = this
    if (isSpeaker) {
        slot = slot.copy(
            speakerMemberId = to.memberId,
            speakerLastName = to.lastName,
            speakerFirstName = to.firstName,
            externalSpeakerId = null,
            speakerCongregation = null,
        )
    }
    if (isChairman) {
        slot =
            slot.copy(chairmanMemberId = to.memberId, chairmanLastName = to.lastName, chairmanFirstName = to.firstName)
    }
    return slot
}
