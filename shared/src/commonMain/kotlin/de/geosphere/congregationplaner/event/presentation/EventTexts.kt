package de.geosphere.congregationplaner.event.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.audience_all
import congregationplaner.shared.generated.resources.audience_brothers
import congregationplaner.shared.generated.resources.audience_elders
import congregationplaner.shared.generated.resources.audience_ministerial_servants
import congregationplaner.shared.generated.resources.audience_sisters
import congregationplaner.shared.generated.resources.event_error_audience
import congregationplaner.shared.generated.resources.event_error_dates
import congregationplaner.shared.generated.resources.event_error_icon
import congregationplaner.shared.generated.resources.event_error_title
import congregationplaner.shared.generated.resources.event_error_type_name
import congregationplaner.shared.generated.resources.event_no_permission
import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.EventTypeException
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.event.domain.model.SpecialEventException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import org.jetbrains.compose.resources.StringResource

internal val EventAudience.labelRes: StringResource
    get() = when (this) {
        EventAudience.ALL -> Res.string.audience_all
        EventAudience.BROTHERS -> Res.string.audience_brothers
        EventAudience.SISTERS -> Res.string.audience_sisters
        EventAudience.ELDERS -> Res.string.audience_elders
        EventAudience.MINISTERIAL_SERVANTS -> Res.string.audience_ministerial_servants
    }

/** The translated text of an event error; other failures keep their message or get [fallback]. */
internal fun Throwable.eventMessage(fallback: StringResource): UiText = when (this) {
    is EventTypeException -> uiText()
    is SpecialEventException -> uiText()
    else -> messageOr(fallback)
}

private fun EventTypeException.uiText(): UiText = when (this) {
    is EventTypeException.NotAllowed -> UiText(Res.string.event_no_permission)
    is EventTypeException.InvalidName -> UiText(Res.string.event_error_type_name, listOf(EventType.MAX_NAME_LENGTH))
    is EventTypeException.InvalidIcon -> UiText(Res.string.event_error_icon)
}

private fun SpecialEventException.uiText(): UiText = when (this) {
    is SpecialEventException.NotAllowed -> UiText(Res.string.event_no_permission)
    is SpecialEventException.InvalidTitle ->
        UiText(Res.string.event_error_title, listOf(SpecialEvent.MAX_TITLE_LENGTH))
    is SpecialEventException.InvalidDates -> UiText(Res.string.event_error_dates)
    is SpecialEventException.MissingAudience -> UiText(Res.string.event_error_audience)
}
