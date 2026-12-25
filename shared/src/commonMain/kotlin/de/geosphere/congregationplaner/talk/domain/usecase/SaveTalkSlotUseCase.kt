package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Saves a slot in the user's congregation. The key is the date, one slot per day. The weekday is deliberately not
 * checked because the meeting day can move at short notice.
 */
@Inject
class SaveTalkSlotUseCase(
    private val repository: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, slot: TalkSlot): Result<TalkSlot> {
        val congregation = user.congregation
        if (congregation == null || !policy.canPlanTalks(user)) {
            return Result.failure(TalkScheduleException.NotAllowed())
        }
        return slot.checked().fold({ repository.saveSlot(congregation, it) }, { Result.failure(it) })
    }
}

/** The slot without surrounding blanks if it is valid; otherwise the domain error. */
internal fun TalkSlot.checked(): Result<TalkSlot> {
    val cleaned = trimmed()
    return cleaned.validationError()?.let { Result.failure(it) } ?: Result.success(cleaned)
}

private fun TalkSlot.trimmed(): TalkSlot = copy(
    weekEventName = weekEventName?.trim(),
    talkTitle = talkTitle?.trim(),
    speakerLastName = speakerLastName?.trim(),
    speakerFirstName = speakerFirstName?.trim(),
    chairmanLastName = chairmanLastName?.trim(),
    chairmanFirstName = chairmanFirstName?.trim(),
    speakerCongregation = speakerCongregation?.trim(),
    note = note?.trim()?.ifEmpty { null },
)

private fun TalkSlot.validationError(): TalkScheduleException? = when {
    !hasValidWeekEvent() -> TalkScheduleException.InvalidWeekEvent()
    !hasValidTalk() -> TalkScheduleException.InvalidTalk()
    !hasValidSpeaker() -> TalkScheduleException.InvalidSpeaker()
    (note?.length ?: 0) > TalkSlot.MAX_NOTE_LENGTH -> TalkScheduleException.InvalidNote()
    !hasValidMember(chairmanMemberId, chairmanLastName, chairmanFirstName) -> TalkScheduleException.InvalidChairman()
    speakerMemberId != null && speakerMemberId == chairmanMemberId -> TalkScheduleException.SpeakerIsChairman()
    else -> null
}

private fun TalkSlot.hasValidWeekEvent(): Boolean = if (weekEventId == null) {
    weekEventName == null
} else {
    weekEventId.isNotBlank() &&
        !weekEventName.isNullOrEmpty() &&
        weekEventName.length <= TalkSlot.MAX_WEEK_EVENT_NAME_LENGTH
}

// Without a number the title is a freely entered talk; it may also be missing.
private fun TalkSlot.hasValidTalk(): Boolean = when {
    talkNumber == null -> talkTitle == null || talkTitle.isValidTalkTitle()
    else -> talkNumber >= 1 && talkTitle != null && talkTitle.isValidTalkTitle()
}

private fun String.isValidTalkTitle(): Boolean = isNotEmpty() && length <= TalkSlot.MAX_TALK_TITLE_LENGTH

// A member, an external speaker with congregation or a freely entered name, never several.
private fun TalkSlot.hasValidSpeaker(): Boolean = when {
    speakerMemberId != null && externalSpeakerId != null -> false
    externalSpeakerId != null ->
        hasValidMember(externalSpeakerId, speakerLastName, speakerFirstName) &&
            !speakerCongregation.isNullOrEmpty() &&
            speakerCongregation.length <= TalkSlot.MAX_PERSON_NAME_LENGTH
    speakerMemberId != null ->
        speakerCongregation == null && hasValidMember(speakerMemberId, speakerLastName, speakerFirstName)
    else -> speakerCongregation == null && hasValidFreeName(speakerLastName, speakerFirstName)
}

// A freely entered speaker: name set (first name may be empty) or both empty.
private fun hasValidFreeName(lastName: String?, firstName: String?): Boolean = if (lastName == null) {
    firstName == null
} else {
    lastName.isNotEmpty() &&
        firstName != null &&
        maxOf(lastName.length, firstName.length) <= TalkSlot.MAX_PERSON_NAME_LENGTH
}

// Member ID, family name and first name belong together (all set or all empty).
private fun hasValidMember(memberId: String?, lastName: String?, firstName: String?): Boolean = if (memberId == null) {
    lastName == null && firstName == null
} else {
    memberId.isNotBlank() &&
        !lastName.isNullOrEmpty() &&
        firstName != null &&
        maxOf(lastName.length, firstName.length) <= TalkSlot.MAX_PERSON_NAME_LENGTH
}
