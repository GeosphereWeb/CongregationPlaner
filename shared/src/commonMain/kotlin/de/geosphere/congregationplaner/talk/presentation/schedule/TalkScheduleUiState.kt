package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.talk.domain.model.hasAssignment
import de.geosphere.congregationplaner.talk.domain.model.planningUsageOf
import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.model.absentOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * The slot being edited; [original] is `null` while a new slot is being created. [usage] tells the picker dialogs when
 * speakers and talks were last scheduled and which the cut-off date blocks.
 */
data class TalkSlotEditorState(
    val slot: TalkSlot,
    val original: TalkSlot? = null,
    val usage: PlanningUsage = PlanningUsage(),
    /** How the talk fits the talk list (derived by the ViewModel via the use case). */
    val talkCheck: SlotTalkCheck = SlotTalkCheck(),
    /** The request set aside for the chosen speaker (derived like [talkCheck]). */
    val deferred: SpeakerRequest? = null,
    /** Saving deletes [deferred]: the speaker is booked directly. */
    val deletesDeferred: Boolean = false,
) {
    val isNew: Boolean get() = original == null
    val isDirty: Boolean get() = slot != original
}

/** A slot is being rescheduled: [source] is the slot whose talk moves; [swapTarget] waits for "swap?". */
data class ReassignState(val source: TalkSlot, val swapTarget: TalkSlot? = null)

data class TalkScheduleUiState(
    val year: Int,
    /** The day the list jumps to (from the home page); otherwise it jumps to the next slot. */
    val focusDate: LocalDate? = null,
    val slots: List<TalkSlot> = emptyList(),
    /** Selected states; empty shows the whole year. Kept when the year changes. */
    val statusFilter: Set<SlotStatus> = emptySet(),
    val eventTypes: List<EventType> = emptyList(),
    val talks: List<Talk> = emptyList(),
    val speakers: List<Speaker> = emptyList(),
    val chairmen: List<Chairman> = emptyList(),
    val externalSpeakers: List<ExternalSpeaker> = emptyList(),
    /** The slots from the cut-off date across all years (only for planners), basis of the suggestions. */
    val planningSlots: List<TalkSlot> = emptyList(),
    /** The requests set aside, loaded when the editor opens (CP-303). */
    val deferredRequests: List<SpeakerRequest> = emptyList(),
    /** The cut-off dates of the planning assistant of the congregation. */
    val planningSettings: TalkPlanningSettings = TalkPlanningSettings(),
    /** While rescheduling to another day is running, the list waits for the target day. */
    val reassign: ReassignState? = null,
    /** The user's WhatsApp templates (the first is the default) and their name for the placeholders. */
    val messageTemplates: List<MessageTemplate> = DEFAULT_MESSAGE_TEMPLATES,
    val messageSender: MessageSender = MessageSender(),
    /** The filled WhatsApp templates per slot ID (derived by the ViewModel via the use case). */
    val whatsAppMessages: Map<String, List<WhatsAppMessage>> = emptyMap(),
    /** The own congregation for the calendar entry of the WhatsApp messages; `null` until loaded. */
    val congregation: CongregationMetadata? = null,
    val isLoading: Boolean = true,
    val canView: Boolean = false,
    val canPlan: Boolean = false,
    /** Without this permission the speakers cannot be loaded. */
    val canViewMembers: Boolean = false,
    /** Absences of the members (CP-304); absent people cannot be put on such a day. */
    val absences: List<Absence> = emptyList(),
    val editor: TalkSlotEditorState? = null,
    /** Question before saving if it would delete an open request (ADR-0039); `null` = none. */
    val requestWarning: UiText? = null,
    /** `true` while the confirmation for "create year" is open. */
    val confirmCreateYear: Boolean = false,
    /** The time selected in the "change time" dialog; `null` while the dialog is closed. */
    val yearTimeDialog: LocalTime? = null,
    val infoMessage: UiText? = null,
    val errorMessage: UiText? = null,
    val isSaving: Boolean = false,
) {
    /** The members who are absent on [date]. */
    fun absentOn(date: LocalDate): Set<String> = absences.absentOn(date)

    val hasDetail: Boolean get() = editor != null

    /** A saved, unchanged slot with talk or speaker can be rescheduled to another day. */
    val canStartReassign: Boolean
        get() = canPlan &&
            !isSaving &&
            reassign == null &&
            editor?.takeUnless { it.isDirty }?.original?.hasAssignment == true

    /** The editor including the usage of speakers and talks; the edited slot itself blocks nothing. */
    val editorView: TalkSlotEditorState?
        get() = editor?.copy(usage = planningUsageOf(planningSlots, planningSettings, editor.original?.date))
}

/**
 * State for the list/detail navigation of the week plan: on narrow screens the editor opens as a bottom sheet above the
 * list ([SlotEditorSheet]), so there is never navigation to the detail. Saving still closes it.
 */
internal val TalkScheduleUiState.navigationState: ListDetailState
    get() = object : ListDetailState {
        override val hasDetail: Boolean = false
        override val isSaving: Boolean = this@navigationState.isSaving

        override val errorMessage: Any? = this@navigationState.errorMessage
    }

/**
 * Takes over new slots from the database. An open editor without own changes shows the new state of its slot (e.g. a
 * note someone else changed); with own changes or while saving it stays, so that no input is lost.
 */
internal fun TalkScheduleUiState.withSlots(slots: List<TalkSlot>): TalkScheduleUiState {
    val refreshed = editor?.takeUnless { it.isDirty || isSaving }?.original
        ?.let { open -> slots.firstOrNull { it.date == open.date } }
        ?.let { latest -> editor.copy(slot = latest, original = latest) }
    return copy(slots = slots, isLoading = false, editor = refreshed ?: editor)
}
