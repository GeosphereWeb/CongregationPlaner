package de.geosphere.congregationplaner.talk.presentation.reference

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_error_invalid_event
import congregationplaner.shared.generated.resources.catalog_error_invalid_talk
import congregationplaner.shared.generated.resources.catalog_error_missing_number
import congregationplaner.shared.generated.resources.catalog_error_not_allowed
import congregationplaner.shared.generated.resources.catalog_error_number_taken
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import org.jetbrains.compose.resources.StringResource

/** The translated text of a talk list or week event error; other failures keep their message or get [fallback]. */
internal fun Throwable.catalogMessage(fallback: StringResource): UiText =
    (this as? TalkReferenceException)?.uiText() ?: messageOr(fallback)

internal fun TalkReferenceException.uiText(): UiText = when (this) {
    is TalkReferenceException.NotAllowed -> UiText(Res.string.catalog_error_not_allowed)
    is TalkReferenceException.InvalidTalk -> UiText(
        Res.string.catalog_error_invalid_talk,
        listOf(Talk.MAX_NUMBER, TalkSlot.MAX_TALK_TITLE_LENGTH, Talk.MAX_VERSIONS),
    )
    is TalkReferenceException.MissingNumber -> UiText(Res.string.catalog_error_missing_number)
    is TalkReferenceException.NumberTaken -> UiText(Res.string.catalog_error_number_taken, listOf(number))
    is TalkReferenceException.InvalidWeekEvent ->
        UiText(Res.string.catalog_error_invalid_event, listOf(TalkSlot.MAX_WEEK_EVENT_NAME_LENGTH))
}
