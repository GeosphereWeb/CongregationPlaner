package de.geosphere.congregationplaner.event.presentation

import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import kotlinx.datetime.LocalDate

/** The event being edited; [original] is `null` while a new one is being created. */
data class SpecialEventEditorState(val event: SpecialEvent, val original: SpecialEvent? = null) {
    val isNew: Boolean get() = original == null
    val isDirty: Boolean get() = isNew || event != original

    /** A start after the end moves the end along, so a one-day event stays one day. */
    fun withStart(date: LocalDate): SpecialEventEditorState =
        copy(event = event.copy(startDate = date, endDate = maxOf(date, event.endDate)))

    /** An end before the start moves the start along. */
    fun withEnd(date: LocalDate): SpecialEventEditorState =
        copy(event = event.copy(startDate = minOf(date, event.startDate), endDate = date))

    /** Sets the event type; an empty title takes its name. `null` removes the type, the title stays. */
    fun withType(type: EventType?): SpecialEventEditorState = copy(
        event = event.copy(
            eventTypeId = type?.id,
            title = if (type != null && event.title.isBlank()) type.name else event.title,
        ),
    )

    /** "All" excludes the other groups; whoever selects a group deselects "all". */
    fun toggled(group: EventAudience): SpecialEventEditorState {
        val audience = when {
            group == EventAudience.ALL -> setOf(EventAudience.ALL)
            group in event.audience -> event.audience - group
            else -> event.audience - EventAudience.ALL + group
        }
        return copy(event = event.copy(audience = audience))
    }
}

data class SpecialEventUiState(
    val events: List<SpecialEvent> = emptyList(),
    /** The event types of the congregation for selection and for the icons (ADR-0036). */
    val eventTypes: List<EventType> = emptyList(),
    val isLoading: Boolean = true,
    val canManage: Boolean = false,
    val editor: SpecialEventEditorState? = null,
    override val errorMessage: UiText? = null,
    override val isSaving: Boolean = false,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null
}

/** "Mo, 11.06.2027" for one day, otherwise "Fr, 11.06.2027 – So, 13.06.2027". */
fun SpecialEvent.dateRangeText(): String =
    if (isSingleDay) startDate.toDisplayText() else "${startDate.toDisplayText()} – ${endDate.toDisplayText()}"

/** The groups in fixed order, e.g. "Brüder, Schwestern". */
internal fun SpecialEvent.audienceTexts(): List<UiText> = audience.sortedBy { it.ordinal }.map { UiText(it.labelRes) }

/** Follows changes from outside as long as nothing is changed in the editor and nothing is being saved (CP-218). */
internal fun SpecialEventEditorState.following(events: List<SpecialEvent>, isSaving: Boolean): SpecialEventEditorState =
    followLatest(original, events.find { it.id == original?.id }, isDirty || isSaving)
        ?.let { SpecialEventEditorState(it, it) } ?: this
